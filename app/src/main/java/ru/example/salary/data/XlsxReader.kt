package ru.example.salary.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/** Видимый лист таблицы: строки с номером (с 1) и значения колонок (с 0). */
class XlsxSheet(val title: String, val rows: Map<Int, Map<Int, String>>)

/**
 * Минимальный читатель .xlsx (это zip с XML-файлами).
 * Читает только видимые листы и значения, которые сохранил Google при экспорте.
 */
object XlsxReader {

    fun readVisibleSheets(bytes: ByteArray, includeHidden: Boolean = false): List<XlsxSheet> {
        val files = unzip(bytes)
        val shared = parseSharedStrings(files["xl/sharedStrings.xml"])
        val rels = parseRelationships(
            files["xl/_rels/workbook.xml.rels"] ?: error("В файле нет связей между листами")
        )
        val workbook = files["xl/workbook.xml"] ?: error("В файле нет workbook.xml")

        val visible = mutableListOf<Pair<String, String>>() // имя листа -> путь к его XML
        val p = newParser(workbook)
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && p.name == "sheet") {
                val name = p.getAttributeValue(null, "name")
                val state = p.getAttributeValue(null, "state") ?: "visible"
                val target = attr(p, "id")?.let { rels[it] }
                if (name != null && (includeHidden || state == "visible") && target != null) {
                    visible += name to target
                }
            }
            event = p.next()
        }

        return visible.map { (name, path) ->
            XlsxSheet(name, parseSheet(files[path] ?: error("Нет листа «$name»"), shared))
        }
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val map = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) map[entry.name] = zip.readBytes()
                entry = zip.nextEntry
            }
        }
        return map
    }

    private fun parseSharedStrings(xml: ByteArray?): List<String> {
        if (xml == null) return emptyList()
        val out = ArrayList<String>()
        val sb = StringBuilder()
        val p = newParser(xml)
        var inItem = false
        var inText = false
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "si" -> { inItem = true; sb.clear() }
                    "t" -> if (inItem) inText = true
                }
                XmlPullParser.TEXT -> if (inText) sb.append(p.text)
                XmlPullParser.END_TAG -> when (p.name) {
                    "t" -> inText = false
                    "si" -> { inItem = false; out += sb.toString() }
                }
            }
            event = p.next()
        }
        return out
    }

    private fun parseRelationships(xml: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        val p = newParser(xml)
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && p.name == "Relationship") {
                val id = attr(p, "Id")
                val target = attr(p, "Target")
                if (id != null && target != null) map[id] = normalize(target)
            }
            event = p.next()
        }
        return map
    }

    private fun parseSheet(xml: ByteArray, shared: List<String>): Map<Int, Map<Int, String>> {
        val rows = HashMap<Int, HashMap<Int, String>>()
        val p = newParser(xml)
        val text = StringBuilder()
        var ref: String? = null
        var type: String? = null
        var inValue = false
        var inInline = false
        var inInlineText = false
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "c" -> {
                        ref = p.getAttributeValue(null, "r")
                        type = p.getAttributeValue(null, "t")
                        text.clear()
                    }
                    "v" -> { inValue = true; text.clear() }
                    "is" -> inInline = true
                    "t" -> if (inInline) inInlineText = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineText) text.append(p.text)
                XmlPullParser.END_TAG -> when (p.name) {
                    "v" -> inValue = false
                    "is" -> inInline = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val r = ref
                        if (r != null && text.isNotEmpty()) {
                            val raw = text.toString()
                            val value = if (type == "s") {
                                shared.getOrNull(raw.toIntOrNull() ?: -1).orEmpty()
                            } else {
                                raw
                            }
                            val (row, col) = parseRef(r)
                            rows.getOrPut(row) { HashMap() }[col] = value
                        }
                        text.clear()
                    }
                }
            }
            event = p.next()
        }
        return rows
    }

    /** "AB12" -> (12, 27) где колонки с нуля. */
    private fun parseRef(ref: String): Pair<Int, Int> {
        var col = 0
        var i = 0
        while (i < ref.length && ref[i].isLetter()) {
            col = col * 26 + (ref[i].uppercaseChar() - 'A' + 1)
            i++
        }
        val row = ref.substring(i).toInt()
        return row to (col - 1)
    }

    private fun attr(p: XmlPullParser, localName: String): String? {
        for (i in 0 until p.attributeCount) {
            val name = p.getAttributeName(i)
            if (name == localName || name.endsWith(":$localName")) return p.getAttributeValue(i)
        }
        return null
    }

    private fun normalize(target: String): String = when {
        target.startsWith("/") -> target.removePrefix("/")
        target.startsWith("xl/") -> target
        else -> "xl/$target"
    }

    private fun newParser(bytes: ByteArray): XmlPullParser {
        val p = Xml.newPullParser()
        p.setInput(ByteArrayInputStream(bytes), "UTF-8")
        return p
    }
}
