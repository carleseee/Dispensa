package com.carlese.dispensa.app.util

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Minimal .xlsx writer with no external dependencies.
 * Produces a valid OpenXML spreadsheet using inline strings.
 *
 * Header cells (rows/columns marked as headers) are bold and centered.
 * Data cells are centered, vertically centered and wrap on max two lines
 * (the row height is fixed so Excel clips at two lines).
 */
object XlsxWriter {

    data class Sheet(
        val name: String,
        val rows: List<List<String>>,
        val headerRows: Set<Int> = emptySet(),
        val headerColumns: Set<Int> = emptySet(),
        val headerRowHeight: Double = 28.0,
        val dataRowHeight: Double = 32.0,
        val columnWidths: List<Double> = emptyList()
    )

    private fun esc(value: String): String = buildString {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + n % 26))
            n = n / 26 - 1
        }
        return sb.toString()
    }

    private fun rowXml(
        rowIndex: Int,
        cells: List<String>,
        sheet: Sheet
    ): String {
        if (cells.isEmpty()) return ""
        val header = rowIndex in sheet.headerRows
        val height = if (header) sheet.headerRowHeight else sheet.dataRowHeight
        val sb = StringBuilder()
        sb.append("<row r=\"").append(rowIndex).append("\" ht=\"").append(height)
            .append("\" customHeight=\"1\">")
        cells.forEachIndexed { i, value ->
            if (value.isNotEmpty()) {
                val bold = header || i in sheet.headerColumns
                val style = if (bold) 1 else 2
                sb.append("<c r=\"").append(colLetter(i)).append(rowIndex)
                    .append("\" s=\"").append(style)
                    .append("\" t=\"inlineStr\"><is><t")
                    .append(" xml:space=\"preserve\">").append(esc(value))
                    .append("</t></is></c>")
            }
        }
        sb.append("</row>")
        return sb.toString()
    }

    private fun colsXml(sheet: Sheet): String {
        if (sheet.columnWidths.isEmpty()) return ""
        val sb = StringBuilder("<cols>")
        sheet.columnWidths.forEachIndexed { i, width ->
            sb.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                .append("\" width=\"").append(width).append("\" customWidth=\"1\"/>")
        }
        sb.append("</cols>")
        return sb.toString()
    }

    private fun sheetXml(sheet: Sheet): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        sb.append(colsXml(sheet))
        sb.append("<sheetData>")
        sheet.rows.forEachIndexed { i, cells ->
            sb.append(rowXml(i + 1, cells, sheet))
        }
        sb.append("</sheetData>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    fun write(
        out: OutputStream,
        sheets: List<Sheet>
    ) {
        ZipOutputStream(out).use { zip ->
            // [Content_Types].xml
            val contentTypes = buildString {
                append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
                append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
                append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
                sheets.forEachIndexed { i, _ ->
                    append("<Override PartName=\"/xl/worksheets/sheet${i + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
                }
                append("</Types>")
            }
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(contentTypes.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // _rels/.rels
            val rels = buildString {
                append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
                append("<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>")
                append("</Relationships>")
            }
            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(rels.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // xl/workbook.xml
            val workbook = buildString {
                append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
                append("<sheets>")
                sheets.forEachIndexed { i, sheet ->
                    append("<sheet name=\"").append(esc(sheet.name)).append("\" sheetId=\"")
                        .append(i + 1).append("\" r:id=\"rId").append(i + 1).append("\"/>")
                }
                append("</sheets>")
                append("</workbook>")
            }
            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(workbook.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // xl/_rels/workbook.xml.rels
            val workbookRels = buildString {
                append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
                sheets.forEachIndexed { i, _ ->
                    append("<Relationship Id=\"rId").append(i + 1)
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                        .append(i + 1).append(".xml\"/>")
                }
                append("<Relationship Id=\"rId").append(sheets.size + 1)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
                append("</Relationships>")
            }
            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(workbookRels.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // xl/styles.xml
            val styles = buildString {
                append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                append("<fonts count=\"2\">")
                append("<font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
                append("<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>")
                append("</fonts>")
                append("<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>")
                append("<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>")
                append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")
                append("<cellXfs count=\"3\">")
                append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>")
                append("<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyAlignment=\"1\">")
                append("<alignment horizontal=\"center\" vertical=\"center\"/></xf>")
                append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\">")
                append("<alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>")
                append("</cellXfs>")
                append("</styleSheet>")
            }
            zip.putNextEntry(ZipEntry("xl/styles.xml"))
            zip.write(styles.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // sheets
            sheets.forEachIndexed { i, sheet ->
                zip.putNextEntry(ZipEntry("xl/worksheets/sheet${i + 1}.xml"))
                zip.write(sheetXml(sheet).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }
}
