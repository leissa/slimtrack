package com.leissa.slimtrack.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** What can be exported, each as a table of its own. */
enum class CsvTable(val label: String, val fileName: String) {
    DIARY("Diary", "diary"),
    WEIGHT("Weight", "weight"),
    EXERCISE("Exercise", "exercise"),
}

/** Writes tables to a file the user picked; the app itself never chooses a location. */
class CsvExporter(
    context: Context,
    private val diaryDao: DiaryDao,
    private val weightDao: WeightDao,
    private val exerciseDao: ExerciseDao,
) {
    private val resolver = context.applicationContext.contentResolver

    /** Returns the number of exported rows. */
    suspend fun export(table: CsvTable, target: Uri): Int = withContext(Dispatchers.IO) {
        val rows = when (table) {
            CsvTable.DIARY -> diaryRows(diaryDao.all())
            CsvTable.WEIGHT -> weightRows(weightDao.all())
            CsvTable.EXERCISE -> exerciseRows(exerciseDao.all())
        }
        // "t" truncates, so a shorter export leaves nothing behind in a file it replaces.
        val stream = resolver.openOutputStream(target, "wt") ?: throw IOException("Cannot open $target")
        stream.bufferedWriter().use { it.write(toCsv(rows)) }
        rows.size - 1
    }
}

internal fun diaryRows(entries: List<EntryWithFood>): List<List<Any>> =
    listOf(
        listOf("date", "meal", "food", "serving", "servings", "kcal", "protein_g", "carbs_g", "fat_g"),
    ) + entries
        .sortedWith(compareBy({ it.entry.dateEpochDay }, { it.entry.meal }, { it.entry.id }))
        .map {
            listOf(
                LocalDate.ofEpochDay(it.entry.dateEpochDay),
                it.entry.meal.label,
                it.food.name,
                it.food.servingLabel,
                it.entry.quantity,
                it.calories,
                it.protein,
                it.carbs,
                it.fat,
            )
        }

internal fun weightRows(entries: List<WeightEntry>): List<List<Any>> =
    listOf(listOf("date", "weight_kg")) +
        entries.map { listOf(LocalDate.ofEpochDay(it.epochDay), it.weightKg) }

internal fun exerciseRows(entries: List<ExerciseEntry>): List<List<Any>> =
    listOf(listOf("date", "activity", "minutes", "kcal_burned")) +
        entries.map {
            listOf(LocalDate.ofEpochDay(it.epochDay), it.activity.label, it.minutes, it.caloriesBurned)
        }

/**
 * RFC 4180 with a byte order mark, without which Excel garbles umlauts. Dates are ISO and
 * numbers use a decimal point in every locale, so the file reads the same everywhere.
 */
internal fun toCsv(rows: List<List<Any>>): String =
    rows.joinToString(separator = "", prefix = "\uFEFF") { row ->
        row.joinToString(",", postfix = "\r\n", transform = ::csvField)
    }

private fun csvField(value: Any): String = when (value) {
    is Double -> BigDecimal(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    is String -> quoted(value)
    else -> value.toString()
}

private fun quoted(text: String): String {
    // Product names come from public databases; a spreadsheet would run "=..." as a formula.
    val safe = if (text.firstOrNull() in FORMULA_STARTS) "'$text" else text
    return if (safe.any { it in "\",\r\n" }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}

private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')
