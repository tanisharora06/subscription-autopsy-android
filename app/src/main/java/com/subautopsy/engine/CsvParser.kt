package com.subautopsy.engine

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Parses a CSV statement with columns: date, description, amount.
 * A header row is optional and auto-detected. Amounts are read as the
 * value charged (sign is ignored; credits/refunds aren't expected here).
 */
object CsvParser {

    private val formats = listOf(
        "yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy", "dd-MMM-yyyy", "yyyy/MM/dd"
    ).map { DateTimeFormatter.ofPattern(it) }

    fun parse(text: String): List<Txn> {
        val lines = text.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        var start = 0
        val firstCols = splitCsvLine(lines[0])
        if (firstCols.isEmpty() || parseDate(firstCols[0]) == null) start = 1  // skip header

        val out = mutableListOf<Txn>()
        for (i in start until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size < 3) continue
            val date = parseDate(cols[0]) ?: continue
            val amount = parseAmount(cols[2]) ?: continue
            if (amount <= 0.0) continue
            out += Txn(date, cols[1].trim(), amount)
        }
        return out
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (c in line) {
            when {
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(c)
            }
        }
        out.add(sb.toString())
        return out.map { it.trim() }
    }

    private fun parseDate(s: String): LocalDate? {
        val t = s.trim()
        for (f in formats) {
            try {
                return LocalDate.parse(t, f)
            } catch (_: Exception) { /* try next */ }
        }
        return null
    }

    private fun parseAmount(s: String): Double? {
        val cleaned = s.replace(Regex("[^0-9.\\-]"), "")
        val v = cleaned.toDoubleOrNull() ?: return null
        return if (v < 0) -v else v
    }
}
