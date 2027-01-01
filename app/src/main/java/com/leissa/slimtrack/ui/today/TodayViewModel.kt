package com.leissa.slimtrack.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.leissa.slimtrack.data.AppContainer
import com.leissa.slimtrack.data.DiaryEntry
import com.leissa.slimtrack.data.Energy
import com.leissa.slimtrack.data.EntryWithFood
import com.leissa.slimtrack.data.ExerciseEntry
import com.leissa.slimtrack.data.ExerciseType
import com.leissa.slimtrack.data.Food
import com.leissa.slimtrack.data.FoodSearchOutcome
import com.leissa.slimtrack.data.FoodSearchResult
import com.leissa.slimtrack.data.FoodSource
import com.leissa.slimtrack.data.Goals
import com.leissa.slimtrack.data.Meal
import com.leissa.slimtrack.data.Profile
import com.leissa.slimtrack.util.dayLabel
import com.leissa.slimtrack.util.trackDayChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val entries: List<EntryWithFood> = emptyList(),
    val goals: Goals = Goals(),
    val foods: List<Food> = emptyList(),
    val exercises: List<ExerciseEntry> = emptyList(),
    val profile: Profile = Profile(),
    val latestWeightKg: Double? = null,
) {
    val calories: Double = entries.sumOf { it.calories }
    val protein: Double = entries.sumOf { it.protein }
    val carbs: Double = entries.sumOf { it.carbs }
    val fat: Double = entries.sumOf { it.fat }

    val burned: Double = exercises.sumOf { it.caloriesBurned }

    /** Activity raises the budget for the day rather than replacing the goal. */
    val effectiveGoal: Int = goals.calories + burned.toInt()

    val remaining: Double = effectiveGoal - calories

    val isToday: Boolean get() = date == today

    fun entriesFor(meal: Meal): List<EntryWithFood> = entries.filter { it.entry.meal == meal }

    fun caloriesFor(meal: Meal): Double = entriesFor(meal).sumOf { it.calories }
}

/** Outcome of copying a day, shown until dismissed. */
data class CopyResult(val message: String, val newEntryIds: List<Long>)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val container: AppContainer) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.trackDayChanges { refreshToday() }
    }

    /**
     * Called on resume and shortly after midnight. If the user was looking at today,
     * follow the new day; a date the user navigated to deliberately is left alone.
     */
    fun refreshToday() {
        val now = LocalDate.now()
        val previous = today.value
        if (now == previous) return
        val wasOnToday = selectedDate.value == previous
        today.value = now
        if (wasOnToday) selectedDate.value = now
    }

    private val dayEntries = selectedDate.flatMapLatest { date ->
        container.diaryDao.observeForDay(date.toEpochDay())
    }

    private val dayExercises = selectedDate.flatMapLatest { date ->
        container.exerciseDao.observeForDay(date.toEpochDay())
    }

    private val dayData = combine(selectedDate, dayEntries, dayExercises) { date, entries, exercises ->
        Triple(date, entries, exercises)
    }

    private val settings = combine(
        container.goalsDao.observe(),
        container.profileDao.observe(),
        container.weightDao.observeLatest(),
    ) { goals, profile, weight ->
        Triple(goals ?: Goals(), profile ?: Profile(), weight?.weightKg)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        dayData,
        settings,
        container.foodDao.observeAll(),
        today,
    ) { (date, entries, exercises), (goals, profile, latestWeight), foods, currentDay ->
        TodayUiState(
            date = date,
            today = currentDay,
            entries = entries,
            goals = goals,
            foods = foods,
            exercises = exercises,
            profile = profile,
            latestWeightKg = latestWeight,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    /**
     * Name of the Add Food tab used last, so reopening the sheet starts there.
     * Null until the user picks a tab for the first time.
     */
    val lastAddFoodMode: String?
        get() = container.preferences.lastAddFoodMode

    fun rememberAddFoodMode(mode: String) {
        container.preferences.lastAddFoodMode = mode
    }

    fun previousDay() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun nextDay() {
        val next = selectedDate.value.plusDays(1)
        if (!next.isAfter(today.value)) {
            selectedDate.value = next
        }
    }

    fun goToToday() {
        refreshToday()
        selectedDate.value = today.value
    }

    fun addEntry(foodId: Long, meal: Meal, quantity: Double) {
        viewModelScope.launch {
            container.diaryDao.insert(
                DiaryEntry(
                    dateEpochDay = selectedDate.value.toEpochDay(),
                    meal = meal,
                    foodId = foodId,
                    quantity = quantity,
                )
            )
        }
    }

    fun addCustomFood(
        name: String,
        servingLabel: String,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double,
        meal: Meal,
        quantity: Double,
    ) {
        viewModelScope.launch {
            val foodId = container.foodDao.insert(
                Food(
                    name = name,
                    servingLabel = servingLabel,
                    calories = calories,
                    proteinGrams = protein,
                    carbsGrams = carbs,
                    fatGrams = fat,
                    isCustom = true,
                )
            )
            container.diaryDao.insert(
                DiaryEntry(
                    dateEpochDay = selectedDate.value.toEpochDay(),
                    meal = meal,
                    foodId = foodId,
                    quantity = quantity,
                )
            )
        }
    }

    /** Removes a food from the picker without touching diary entries that use it. */
    fun removeFood(food: Food) {
        viewModelScope.launch { container.foodDao.hide(food.id) }
    }

    /** Stores a product from BLS, FDDB, Open Food Facts or a scan, then logs one serving. */
    fun addProduct(food: Food, meal: Meal, quantity: Double) {
        viewModelScope.launch {
            // Products are cached locally, so reuse an identical row instead of piling up copies.
            // Re-adding a previously removed product brings it back into "My foods".
            val existing = container.foodDao.findByNameAndCalories(food.name, food.calories)
            val foodId = if (existing != null) {
                if (existing.hidden) container.foodDao.unhide(existing.id)
                existing.id
            } else {
                container.foodDao.insert(food.copy(isCustom = true))
            }
            container.diaryDao.insert(
                DiaryEntry(
                    dateEpochDay = selectedDate.value.toEpochDay(),
                    meal = meal,
                    foodId = foodId,
                    quantity = quantity,
                )
            )
        }
    }

    private val _copyResult = MutableStateFlow<CopyResult?>(null)
    val copyResult: StateFlow<CopyResult?> = _copyResult

    /** Adds all meals of [source] to the selected day; what is logged there already stays. */
    fun copyMealsFrom(source: LocalDate) {
        val target = selectedDate.value.toEpochDay()
        viewModelScope.launch {
            val entries = container.diaryDao.forDay(source.toEpochDay())
            val ids = container.diaryDao.insertAll(entries.map { it.entry.copiedTo(target) })
            val day = source.dayLabel()
            _copyResult.value = CopyResult(
                message = when (ids.size) {
                    0 -> "No meals logged: $day"
                    1 -> "Copied 1 food: $day"
                    else -> "Copied ${ids.size} foods: $day"
                },
                newEntryIds = ids,
            )
        }
    }

    fun undoCopy(result: CopyResult) {
        viewModelScope.launch { container.diaryDao.deleteByIds(result.newEntryIds) }
    }

    /** Clears [result] unless a newer one has replaced it meanwhile. */
    fun copyResultShown(result: CopyResult) {
        _copyResult.update { if (it === result) null else it }
    }

    fun updateEntryQuantity(entryId: Long, quantity: Double) {
        if (quantity <= 0.0) return
        viewModelScope.launch { container.diaryDao.updateQuantity(entryId, quantity) }
    }

    fun deleteEntry(entry: DiaryEntry) {
        viewModelScope.launch { container.diaryDao.delete(entry) }
    }

    fun addExercise(type: ExerciseType, minutes: Int) {
        viewModelScope.launch {
            // Burn is computed once from the latest weight and stored with the entry.
            val weightKg = container.weightDao.latest()?.weightKg ?: DEFAULT_WEIGHT_KG
            container.exerciseDao.insert(
                ExerciseEntry(
                    epochDay = selectedDate.value.toEpochDay(),
                    activity = type,
                    minutes = minutes,
                    caloriesBurned = Energy.exerciseCalories(type.met, weightKg, minutes),
                )
            )
        }
    }

    fun deleteExercise(entry: ExerciseEntry) {
        viewModelScope.launch { container.exerciseDao.delete(entry) }
    }

    /**
     * Searches the offline BLS table and both online databases concurrently.
     * A failing online source must not hide the other results, so failures are
     * collected instead of thrown.
     */
    suspend fun searchFoods(query: String): FoodSearchOutcome = coroutineScope {
        val bls = async { runCatching { container.blsFoods.search(query) } }
        val off = async { runCatching { container.openFoodFacts.search(query) } }
        val fddb = async { runCatching { container.fddb.search(query) } }

        val local = bls.await().getOrDefault(emptyList())
            .map { FoodSearchResult(name = it.name, source = FoodSource.BLS, food = it) }
        val openFoodFacts = off.await()
        val fddbResult = fddb.await()

        val onlineHits = fddbResult.getOrDefault(emptyList())
        val openFoodFactsHits = openFoodFacts.getOrDefault(emptyList())
            .map { FoodSearchResult(name = it.name, source = FoodSource.OPEN_FOOD_FACTS, food = it) }

        FoodSearchOutcome(
            results = interleave(local, onlineHits, openFoodFactsHits),
            onlineUnavailable = openFoodFacts.isFailure && fddbResult.isFailure,
        )
    }

    /** Alternates sources so each one's best matches stay near the top of the list. */
    private fun interleave(vararg groups: List<FoodSearchResult>): List<FoodSearchResult> {
        val longest = groups.maxOfOrNull { it.size } ?: 0
        val merged = ArrayList<FoodSearchResult>(groups.sumOf { it.size })
        for (index in 0 until longest) {
            groups.forEach { group ->
                if (index < group.size) merged += group[index]
            }
        }
        return merged
    }

    suspend fun resolveSearchResult(result: FoodSearchResult): Food? =
        result.food ?: container.fddb.fetchProduct(result)

    /**
     * Resolves a scanned barcode to a product. Open Food Facts is tried first
     * because its data is openly licensed; FDDB then covers German private
     * labels (Lidl, Aldi, ...) that are missing from OFF.
     */
    suspend fun lookupBarcode(barcode: String): FoodSearchResult? {
        val openFoodFacts = try {
            container.openFoodFacts.fetchByBarcode(barcode)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        }
        if (openFoodFacts != null) {
            return FoodSearchResult(
                name = openFoodFacts.name,
                source = FoodSource.OPEN_FOOD_FACTS,
                food = openFoodFacts,
            )
        }

        val fddb = try {
            container.fddb.fetchByBarcode(barcode)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        } ?: return null

        return FoodSearchResult(name = fddb.name, source = FoodSource.FDDB, food = fddb)
    }

    companion object {
        private const val DEFAULT_WEIGHT_KG = 75.0

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { TodayViewModel(container) }
        }
    }
}
