package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Builds portable exports of the pantry inventory.
 *
 * CSV and XLSX are meant for spreadsheets (ISO dates, dot decimals);
 * JSON keeps the full item/space data with stable English keys.
 */
object InventoryExport {

    data class CsvHeaders(
        val space: String,
        val name: String,
        val brand: String,
        val category: String,
        val quantity: String,
        val unit: String,
        val packageSize: String,
        val minQuantity: String,
        val expirationDate: String,
        val expiryAlertDays: String,
        val barcode: String,
        val notes: String
    )

    private fun buildRows(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        headers: CsvHeaders
    ): List<List<String>> {
        val spaceNames = spaces.associate { it.id to it.name }
        val rows = mutableListOf(
            listOf(
                headers.space,
                headers.name,
                headers.brand,
                headers.category,
                headers.quantity,
                headers.unit,
                headers.packageSize,
                headers.minQuantity,
                headers.expirationDate,
                headers.expiryAlertDays,
                headers.barcode,
                headers.notes
            )
        )
        items.forEach { item ->
            rows += listOf(
                spaceNames[item.spaceId].orEmpty(),
                item.name,
                item.brand.orEmpty(),
                item.category,
                ExportText.number(item.quantity),
                item.unit,
                ExportText.number(item.packageSize),
                ExportText.number(item.minQuantity),
                if (item.expirationEpochDay >= 0L) ExportText.isoDate(item.expirationEpochDay) else "",
                if (item.expiryAlertDays >= 0) item.expiryAlertDays.toString() else "",
                item.barcode.orEmpty(),
                item.notes.orEmpty()
            )
        }
        return rows
    }

    fun csv(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        headers: CsvHeaders
    ): String {
        val rows = buildRows(items, spaces, headers)
        return rows.joinToString(separator = "\r\n", postfix = "\r\n") { ExportText.csvRow(it) }
    }

    fun csvBytes(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        headers: CsvHeaders
    ): ByteArray = ("\uFEFF" + csv(items, spaces, headers)).toByteArray(Charsets.UTF_8)

    fun xlsx(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        headers: CsvHeaders,
        sheetName: String
    ): ByteArray {
        val rows = buildRows(items, spaces, headers)
        val safeName = sheetName
            .filterNot { it in "\\/?*[]:" }
            .trim()
            .take(31)
            .ifBlank { "Dispensa" }
        val sheet = XlsxWriter.Sheet(
            name = safeName,
            rows = rows,
            headerRows = setOf(0),
            headerRowHeight = 28.0,
            dataRowHeight = 24.0,
            columnWidths = listOf(
                18.0, 28.0, 18.0, 16.0, 10.0, 10.0,
                16.0, 16.0, 14.0, 16.0, 18.0, 32.0
            )
        )
        val baos = ByteArrayOutputStream()
        XlsxWriter.write(baos, listOf(sheet))
        return baos.toByteArray()
    }

    fun json(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        houseName: String?,
        exportedAtMillis: Long
    ): String {
        val spaceNames = spaces.associate { it.id to it.name }
        return buildString {
            append("{\n")
            append("  \"exportedAt\": ").append(ExportText.jsonString(ExportText.isoDateTime(exportedAtMillis))).append(",\n")
            append("  \"house\": ").append(ExportText.jsonNullable(houseName)).append(",\n")
            append("  \"spaces\": [")
            if (spaces.isEmpty()) {
                append("],\n")
            } else {
                append('\n')
                spaces.forEachIndexed { index, space ->
                    append("    {\n")
                    append("      \"id\": ").append(ExportText.jsonString(space.id)).append(",\n")
                    append("      \"name\": ").append(ExportText.jsonString(space.name)).append(",\n")
                    append("      \"description\": ").append(ExportText.jsonString(space.description)).append(",\n")
                    append("      \"iconKey\": ").append(ExportText.jsonString(space.iconKey)).append(",\n")
                    append("      \"sortOrder\": ").append(space.sortOrder).append('\n')
                    append("    }")
                    if (index < spaces.lastIndex) append(',')
                    append('\n')
                }
                append("  ],\n")
            }
            append("  \"items\": [")
            if (items.isEmpty()) {
                append("]\n}\n")
            } else {
                append('\n')
                items.forEachIndexed { index, item ->
                    append("    {\n")
                    append("      \"id\": ").append(ExportText.jsonString(item.id)).append(",\n")
                    append("      \"houseId\": ").append(ExportText.jsonString(item.houseId)).append(",\n")
                    append("      \"spaceId\": ").append(ExportText.jsonString(item.spaceId)).append(",\n")
                    append("      \"spaceName\": ").append(ExportText.jsonNullable(spaceNames[item.spaceId])).append(",\n")
                    append("      \"addedByUid\": ").append(ExportText.jsonString(item.addedByUid)).append(",\n")
                    append("      \"name\": ").append(ExportText.jsonString(item.name)).append(",\n")
                    append("      \"brand\": ").append(ExportText.jsonNullable(item.brand)).append(",\n")
                    append("      \"barcode\": ").append(ExportText.jsonNullable(item.barcode)).append(",\n")
                    append("      \"category\": ").append(ExportText.jsonString(item.category)).append(",\n")
                    append("      \"quantity\": ").append(ExportText.number(item.quantity)).append(",\n")
                    append("      \"unit\": ").append(ExportText.jsonString(item.unit)).append(",\n")
                    append("      \"packageSize\": ").append(ExportText.number(item.packageSize)).append(",\n")
                    append("      \"minQuantity\": ").append(ExportText.number(item.minQuantity)).append(",\n")
                    append("      \"expirationDate\": ")
                        .append(
                            if (item.expirationEpochDay >= 0L) {
                                ExportText.jsonString(ExportText.isoDate(item.expirationEpochDay))
                            } else {
                                "null"
                            }
                        )
                        .append(",\n")
                    append("      \"expirationEpochDay\": ").append(item.expirationEpochDay).append(",\n")
                    append("      \"expiryAlertDays\": ").append(item.expiryAlertDays).append(",\n")
                    append("      \"notes\": ").append(ExportText.jsonNullable(item.notes)).append(",\n")
                    append("      \"imageUrl\": ").append(ExportText.jsonNullable(item.imageUrl)).append(",\n")
                    append("      \"createdAt\": ")
                        .append(item.createdAt?.toDate()?.time?.let { ExportText.jsonString(ExportText.isoDateTime(it)) } ?: "null")
                        .append(",\n")
                    append("      \"updatedAt\": ")
                        .append(item.updatedAt?.toDate()?.time?.let { ExportText.jsonString(ExportText.isoDateTime(it)) } ?: "null")
                        .append('\n')
                    append("    }")
                    if (index < items.lastIndex) append(',')
                    append('\n')
                }
                append("  ]\n}\n")
            }
        }
    }

    fun jsonBytes(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        houseName: String?,
        exportedAtMillis: Long
    ): ByteArray = json(items, spaces, houseName, exportedAtMillis).toByteArray(Charsets.UTF_8)

    fun datedFileName(extension: String, nowMillis: Long): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(nowMillis))
        return "Dispensa-$date.$extension"
    }
}
