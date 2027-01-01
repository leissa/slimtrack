package com.leissa.slimtrack.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class CsvExportTest {

    private val day = LocalDate.of(2026, 3, 9).toEpochDay()

    private fun lines(rows: List<List<Any>>): List<String> =
        toCsv(rows).removePrefix("\uFEFF").split("\r\n").dropLast(1)

    private fun entry(name: String, meal: Meal = Meal.LUNCH, id: Long = 1) = EntryWithFood(
        DiaryEntry(id = id, dateEpochDay = day, meal = meal, foodId = 1, quantity = 1.5),
        Food(id = 1, name = name, servingLabel = "100 g", calories = 61, proteinGrams = 3.3, carbsGrams = 0.1),
    )

    @Test
    fun `diary rows hold the totals of the logged amount, whatever the locale`() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            assertEquals(
                listOf(
                    "date,meal,food,serving,servings,kcal,protein_g,carbs_g,fat_g",
                    "2026-03-09,Lunch,Müsli,100 g,1.5,91.5,4.95,0.15,0",
                ),
                lines(diaryRows(listOf(entry("Müsli")))),
            )
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `meals are listed in the order of the day`() {
        val rows = diaryRows(listOf(entry("B", Meal.DINNER, 1), entry("A", Meal.BREAKFAST, 2)))
        assertEquals(listOf("A", "B"), rows.drop(1).map { it[2] })
    }

    @Test
    fun `names with separators, quotes and formulas are escaped`() {
        val names = listOf("Reis, roh", "\"Bio\" Milch", "=1+1").map { listOf<Any>(it) }
        assertEquals(listOf("\"Reis, roh\"", "\"\"\"Bio\"\" Milch\"", "'=1+1"), lines(names))
    }

    @Test
    fun `weight and exercise have tables of their own`() {
        assertEquals(
            listOf("date,weight_kg", "2026-03-09,80"),
            lines(weightRows(listOf(WeightEntry(epochDay = day, weightKg = 80.0)))),
        )
        val exercise = ExerciseEntry(
            epochDay = day,
            activity = ExerciseType.CYCLING_EASY,
            minutes = 30,
            caloriesBurned = 160.25,
        )
        assertEquals("2026-03-09,\"Cycling, leisure\",30,160.25", lines(exerciseRows(listOf(exercise))).last())
    }
}
