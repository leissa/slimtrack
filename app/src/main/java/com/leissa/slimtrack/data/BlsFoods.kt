package com.leissa.slimtrack.data

import android.content.res.AssetManager
import com.leissa.slimtrack.util.foldForMatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Offline German food table from the Bundeslebensmittelschlüssel (BLS) 4.0.
 * All values are per 100 g of edible portion.
 *
 * Data: Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0.
 * CC BY 4.0, DOI 10.25826/Data20251217-134202-0, https://blsdb.de
 *
 * The asset is generated from the official workbook with tools/extract_bls.py.
 */
class BlsFoods(private val assets: AssetManager) {

    @Volatile
    private var cached: FoodIndex? = null

    /** Finds foods by their German name, or by an English one that [translateQuery] knows. */
    suspend fun search(query: String, limit: Int = 20): List<Food> = withContext(Dispatchers.IO) {
        index().search(query, limit)
    }

    private fun index(): FoodIndex = cached ?: synchronized(this) {
        cached ?: load().also { cached = it }
    }

    private fun load(): FoodIndex =
        assets.open(FILE).bufferedReader().useLines { lines ->
            FoodIndex(lines.mapNotNull(::parseBlsLine).toList())
        }

    private companion object {
        const val FILE = "bls_foods.tsv"
    }
}

/** Reads one "name, kcal, protein, fat, carbs" line of the bundled table. */
internal fun parseBlsLine(line: String): Food? {
    val parts = line.split('\t')
    if (parts.size != 5) return null
    val name = parts[0].trim()
    val calories = parts[1].toDoubleOrNull()?.roundToInt() ?: return null
    if (name.isEmpty() || calories < 0) return null

    return Food(
        name = name,
        servingLabel = "100 g",
        calories = calories,
        proteinGrams = parts[2].toDoubleOrNull() ?: 0.0,
        carbsGrams = parts[4].toDoubleOrNull() ?: 0.0,
        fatGrams = parts[3].toDoubleOrNull() ?: 0.0,
        isCustom = true,
    )
}

/** In-memory search over foods with German names. */
internal class FoodIndex(foods: List<Food>) {

    private class Entry(val food: Food, val searchName: String, val words: String)

    private val entries = foods.map { food ->
        val searchName = foldForMatching(food.name)
        Entry(food, searchName, searchableWords(searchName))
    }

    fun search(query: String, limit: Int): List<Food> {
        val needle = foldForMatching(query)
        if (needle.isEmpty()) return emptyList()
        val tokens = needle.split(' ')
        val variants = translateQuery(query)

        return entries
            .mapNotNull { entry ->
                // An English word inside a German one is a coincidence: "tea" in "Filetsteak".
                val typedMatches = tokens.all { token ->
                    if (variants.isEmpty()) token in entry.searchName else " $token" in entry.words
                }
                val typedRank = if (typedMatches) rank(entry.searchName, needle, tokens.first()) else null
                val translatedRank = variants.filter { it.matches(entry.words) }
                    .minOfOrNull { it.rank(entry.searchName, entry.words) }
                listOfNotNull(typedRank, translatedRank).minOrNull()?.let { entry to it }
            }
            .sortedWith(compareBy({ (_, rank) -> rank }, { (entry, _) -> entry.searchName.length }))
            .take(limit)
            .map { (entry, _) -> entry.food }
    }

    /** Terms that start a name or a word in it rank above plain substring matches. */
    private fun rank(name: String, needle: String, firstToken: String): Int {
        return when {
            name == needle -> 0
            // "Pizza Margherita" before "Pizzateig" when searching for "pizza".
            name.startsWith("$needle ") -> 1
            name.startsWith(needle) -> 2
            name.split(' ').any { it.startsWith(firstToken) } -> 3
            else -> 4
        }
    }
}
