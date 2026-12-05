package com.ark.lessonrecord.utils

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Excel 单元格，只支持导出需要的两种类型：文本和数字
 */
sealed interface XlsxCell {
    data class Text(val value: String) : XlsxCell
    data class Number(val value: Double) : XlsxCell
}

/**
 * 一张工作表
 * @param name 工作表名称（会做合法化处理：去非法字符、截断 31 字符、重名加后缀）
 * @param headers 表头文本，加粗
 * @param rows 数据行
 * @param columnWidths 各列宽度（字符数），少于列数时缺省列用默认宽度
 */
data class XlsxSheet(
    val name: String,
    val headers: List<String>,
    val rows: List<List<XlsxCell>>,
    val columnWidths: List<Int> = emptyList()
)

/**
 * 极简 xlsx（OOXML）写出器。
 *
 * 为什么手写：xlsx 本质是一个 zip 包，里面是几份固定结构的 xml。
 * Android 上没有可用的 POI/EasyExcel（依赖 java.awt），为了导几个表引入它们不划算，
 * 这里直接按规范拼最小可用的 OOXML，用 java.util.zip 打包。
 *
 * 字符串统一用 inlineStr 写在单元格里，省掉 sharedStrings 表；
 * 数字写在 <v> 里，Excel / WPS 都能正常识别并可参与计算。
 */
object XlsxWriter {

    private const val XML_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"

    /**
     * 把多张工作表写成一个 xlsx 到 [output]，调用方负责关闭外层流（这里只 flush，不 close 传入的流）
     */
    fun write(output: OutputStream, sheets: List<XlsxSheet>) {
        require(sheets.isNotEmpty()) { "至少需要一张工作表" }
        val names = legalSheetNames(sheets.map { it.name })

        // ZipOutputStream 关闭时会顺带关闭 output，这里用不关闭底层流的写法
        val zip = ZipOutputStream(NonClosingOutputStream(output))
        try {
            putEntry(zip, "[Content_Types].xml", contentTypes(sheets.size))
            putEntry(zip, "_rels/.rels", rootRels())
            putEntry(zip, "xl/workbook.xml", workbook(names))
            putEntry(zip, "xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
            putEntry(zip, "xl/styles.xml", STYLES)
            sheets.forEachIndexed { index, sheet ->
                putEntry(zip, "xl/worksheets/sheet${index + 1}.xml", worksheet(sheet))
            }
            zip.finish()
            zip.flush()
        } finally {
            // finish 之后不再写，直接释放 zip 的缓冲区
            zip.close()
        }
    }

    // ====================== 各部件 xml ======================

    private fun contentTypes(sheetCount: Int): String = buildString {
        append(XML_HEAD)
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        for (i in 1..sheetCount) {
            append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        }
        append("</Types>")
    }

    private fun rootRels(): String = buildString {
        append(XML_HEAD)
        append("<Relationships xmlns=\"$NS_PKG_REL\">")
        append("<Relationship Id=\"rId1\" Type=\"$NS_REL/officeDocument\" Target=\"xl/workbook.xml\"/>")
        append("</Relationships>")
    }

    private fun workbook(sheetNames: List<String>): String = buildString {
        append(XML_HEAD)
        append("<workbook xmlns=\"$NS_MAIN\" xmlns:r=\"$NS_REL\">")
        append("<sheets>")
        sheetNames.forEachIndexed { index, name ->
            append("<sheet name=\"${escape(name)}\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>")
        }
        append("</sheets>")
        append("</workbook>")
    }

    private fun workbookRels(sheetCount: Int): String = buildString {
        append(XML_HEAD)
        append("<Relationships xmlns=\"$NS_PKG_REL\">")
        for (i in 1..sheetCount) {
            append("<Relationship Id=\"rId$i\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet$i.xml\"/>")
        }
        // 样式表关系必须排在 sheet 之后，编号顺延
        append("<Relationship Id=\"rId${sheetCount + 1}\" Type=\"$NS_REL/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun worksheet(sheet: XlsxSheet): String = buildString {
        append(XML_HEAD)
        append("<worksheet xmlns=\"$NS_MAIN\">")

        if (sheet.columnWidths.isNotEmpty()) {
            append("<cols>")
            sheet.columnWidths.forEachIndexed { index, width ->
                val col = index + 1
                append("<col min=\"$col\" max=\"$col\" width=\"$width\" customWidth=\"1\"/>")
            }
            append("</cols>")
        }

        append("<sheetData>")

        // 表头行：样式 s=1 即加粗
        append("<row r=\"1\">")
        sheet.headers.forEachIndexed { index, header ->
            append("<c r=\"${columnName(index + 1)}1\" s=\"1\" t=\"inlineStr\">")
            append("<is><t xml:space=\"preserve\">${escape(header)}</t></is></c>")
        }
        append("</row>")

        // 数据行，Excel 行号从 2 开始
        sheet.rows.forEachIndexed { rowIndex, row ->
            val rowNum = rowIndex + 2
            append("<row r=\"$rowNum\">")
            row.forEachIndexed { colIndex, cell ->
                val ref = "${columnName(colIndex + 1)}$rowNum"
                when (cell) {
                    is XlsxCell.Text -> {
                        append("<c r=\"$ref\" t=\"inlineStr\">")
                        append("<is><t xml:space=\"preserve\">${escape(cell.value)}</t></is></c>")
                    }

                    is XlsxCell.Number -> {
                        append("<c r=\"$ref\"><v>${numberText(cell.value)}</v></c>")
                    }
                }
            }
            append("</row>")
        }

        append("</sheetData>")
        append("</worksheet>")
    }

    /**
     * 最小可用样式表：两个字体（常规 / 加粗），两个单元格格式（默认 / 表头加粗）
     * fills 必须至少两个且第二个是 gray125，否则 Excel 会报文件损坏
     */
    private val STYLES: String = buildString {
        append(XML_HEAD)
        append("<styleSheet xmlns=\"$NS_MAIN\">")
        append("<fonts count=\"2\">")
        append("<font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
        append("<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>")
        append("</fonts>")
        append("<fills count=\"2\">")
        append("<fill><patternFill patternType=\"none\"/></fill>")
        append("<fill><patternFill patternType=\"gray125\"/></fill>")
        append("</fills>")
        append("<borders count=\"1\"><border/></borders>")
        append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")
        append("<cellXfs count=\"2\">")
        append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>")
        append("<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>")
        append("</cellXfs>")
        append("<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>")
        append("</styleSheet>")
    }

    // ====================== 工具方法 ======================

    private fun putEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    /**
     * 列号转列名：1 → A，27 → AA
     */
    private fun columnName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    /**
     * 数字文本：5.0 写成 5，4.5 写成 4.5
     */
    private fun numberText(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            // 课时最多两位小数，避免浮点尾数污染
            String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    private fun escape(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                // xml 1.0 不允许的控制字符直接丢掉
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * 工作表名合法化：去掉 Excel 不接受的字符合集、截断到 31 字符、重名补序号
     */
    private fun legalSheetNames(rawNames: List<String>): List<String> {
        val used = mutableSetOf<String>()
        return rawNames.mapIndexed { index, raw ->
            var base = raw.filterNot { it in "[]:*?/\\" }.trim().ifBlank { "Sheet${index + 1}" }
            if (base.length > 31) base = base.substring(0, 31)
            var candidate = base
            var suffix = 2
            while (!used.add(candidate.lowercase())) {
                val tail = "($suffix)"
                candidate = (if (base.length + tail.length > 31) base.substring(0, 31 - tail.length) else base) + tail
                suffix++
            }
            candidate
        }
    }

    /**
     * 包装底层流：ZipOutputStream 关闭时不连带关闭外部传入的流
     * （写 SAF 的 OutputStream 时由调用方自己 close）
     */
    private class NonClosingOutputStream(private val delegate: OutputStream) : OutputStream() {
        override fun write(b: Int) = delegate.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = delegate.write(b, off, len)
        override fun flush() = delegate.flush()
        override fun close() = delegate.flush()
    }
}