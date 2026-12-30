package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.PlannedMeal
import java.io.ByteArrayOutputStream

/** Builds the Planning + missing-ingredients export in XLSX, CSV and JSON. */
object PlanningExport {

    data class Labels(
        val planningSheet: String,
        val shoppingSheet: String,
        val ingredientsHeader: String,
        val mealLabels: List<Pair<String, String>>
    )

    data class Data(
        val monthView: Boolean,
        val periodStart: Long,
        val periodEnd: Long,
        val meals: List<PlannedMeal>,
        val missingIngredients: List<String>,
        val exportedAtMillis: Long
    )

    private fun days(data: Data): List<Long> = (data.periodStart..data.periodEnd).toList()

    private fun dayLabel(day: Long): String =
        DateUtils.planningWeekdayShort(day) + " " + DateUtils.formatDayMonth(day)

    private fun mealTitles(data: Data, day: Long, mealType: String): List<String> =
        data.meals
            .filter { it.dateEpochDay == day && it.mealType == mealType }
            .map { it.title }

    private fun planningRows(data: Data, labels: Labels): List<List<String>> {
        val periodDays = days(data)
        val header = mutableListOf("")
        periodDays.forEach { day -> header.add(dayLabel(day)) }
        val rows = mutableListOf(header)
        labels.mealLabels.forEach { (mealType, label) ->
            val row = mutableListOf(label)
            periodDays.forEach { day ->
                row.add(mealTitles(data, day, mealType).joinToString(", "))
            }
            rows.add(row)
        }
        return rows
    }

    private fun shoppingRows(data: Data, labels: Labels): List<List<String>> {
        val rows = mutableListOf(listOf(labels.ingredientsHeader))
        data.missingIngredients.forEach { rows.add(listOf(it)) }
        return rows
    }

    fun xlsx(data: Data, labels: Labels): ByteArray {
        val periodDays = days(data)
        val sheets = listOf(
            XlsxWriter.Sheet(
                name = labels.planningSheet,
                rows = planningRows(data, labels),
                headerRows = setOf(0),
                headerColumns = setOf(0),
                headerRowHeight = 28.0,
                dataRowHeight = 32.0,
                columnWidths = listOf(14.0) + List(periodDays.size) { 24.0 }
            ),
            XlsxWriter.Sheet(
                name = labels.shoppingSheet,
                rows = shoppingRows(data, labels),
                headerRows = setOf(0),
                dataRowHeight = 22.0,
                columnWidths = listOf(34.0)
            )
        )
        val baos = ByteArrayOutputStream()
        XlsxWriter.write(baos, sheets)
        return baos.toByteArray()
    }

    fun csv(data: Data, labels: Labels): String {
        val rows = planningRows(data, labels) +
            listOf(emptyList()) +
            shoppingRows(data, labels)
        return rows.joinToString(separator = "\r\n", postfix = "\r\n") { ExportText.csvRow(it) }
    }

    fun csvBytes(data: Data, labels: Labels): ByteArray =
        ("\uFEFF" + csv(data, labels)).toByteArray(Charsets.UTF_8)

    fun json(data: Data, labels: Labels): String {
        val periodDays = days(data)
        return buildString {
            append("{\n")
            append("  \"exportedAt\": ")
                .append(ExportText.jsonString(ExportText.isoDateTime(data.exportedAtMillis)))
                .append(",\n")
            append("  \"view\": ").append(ExportText.jsonString(if (data.monthView) "month" else "week")).append(",\n")
            append("  \"periodStart\": ").append(ExportText.jsonString(ExportText.isoDate(data.periodStart))).append(",\n")
            append("  \"periodEnd\": ").append(ExportText.jsonString(ExportText.isoDate(data.periodEnd))).append(",\n")
            append("  \"planning\": [")
            if (periodDays.isEmpty()) {
                append("],\n")
            } else {
                append('\n')
                periodDays.forEachIndexed { index, day ->
                    append("    {\n")
                    append("      \"date\": ").append(ExportText.jsonString(ExportText.isoDate(day))).append(",\n")
                    append("      \"label\": ").append(ExportText.jsonString(dayLabel(day))).append(",\n")
                    labels.mealLabels.forEachIndexed { mealIndex, (mealType, _) ->
                        val titles = mealTitles(data, day, mealType)
                        append("      ").append(ExportText.jsonString(mealType)).append(": [")
                        append(titles.joinToString(", ") { ExportText.jsonString(it) })
                        append("]")
                        if (mealIndex < labels.mealLabels.lastIndex) append(',')
                        append('\n')
                    }
                    append("    }")
                    if (index < periodDays.lastIndex) append(',')
                    append('\n')
                }
                append("  ],\n")
            }
            append("  \"ingredients\": [")
            if (data.missingIngredients.isEmpty()) {
                append("]\n}\n")
            } else {
                append('\n')
                data.missingIngredients.forEachIndexed { index, ingredient ->
                    append("    ").append(ExportText.jsonString(ingredient))
                    if (index < data.missingIngredients.lastIndex) append(',')
                    append('\n')
                }
                append("  ]\n}\n")
            }
        }
    }

    fun jsonBytes(data: Data, labels: Labels): ByteArray =
        json(data, labels).toByteArray(Charsets.UTF_8)
}
