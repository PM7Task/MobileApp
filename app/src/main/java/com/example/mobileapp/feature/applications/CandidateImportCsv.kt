package com.example.mobileapp.feature.applications

import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.domain.MAX_IMPORT_ROWS
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.validEmail
import java.util.UUID

internal enum class CsvIssue { Read, TooLarge, Encoding, Format, Header, Empty, TooManyRows }
internal enum class CsvRowIssue { Columns, Name, Email, Publication }

internal sealed interface CandidateCsv {
    data class Rows(val rows: List<CandidateCsvRow>) : CandidateCsv
    data class Failure(val issue: CsvIssue) : CandidateCsv
}

internal data class CandidateCsvRow(val number: Int, val entry: CandidateImportEntry?, val issue: CsvRowIssue?)

internal fun parseCandidateCsv(text: String): CandidateCsv {
    val source = text.removePrefix("\uFEFF")
    if (source.isBlank()) return CandidateCsv.Failure(CsvIssue.Empty)
    val header = source.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
    val delimiter = listOf(',', ';', '\t').firstOrNull { separator ->
        val columns = parseCsvRecords(header, separator)?.singleOrNull()?.map { it.trim().lowercase() }
        columns != null && columns.size in 2..3 && columns.toSet().size == columns.size &&
            "displayname" in columns && "email" in columns && columns.all { it in supportedHeaders }
    } ?: return CandidateCsv.Failure(CsvIssue.Header)
    val records = parseCsvRecords(source, delimiter) ?: return CandidateCsv.Failure(CsvIssue.Format)
    val columns = records.first().map { it.trim().lowercase() }
    val rows = records.drop(1)
    if (rows.isEmpty()) return CandidateCsv.Failure(CsvIssue.Empty)
    if (rows.size > MAX_IMPORT_ROWS) return CandidateCsv.Failure(CsvIssue.TooManyRows)
    val name = columns.indexOf("displayname")
    val email = columns.indexOf("email")
    val publication = columns.indexOf("publicationid")
    return CandidateCsv.Rows(rows.mapIndexed { index, fields ->
        val number = index + 1
        if (fields.size != columns.size) return@mapIndexed CandidateCsvRow(number, null, CsvRowIssue.Columns)
        val displayName = fields[name].trim()
        val address = fields[email].trim()
        val rawPlacement = fields.getOrNull(publication)?.trim().orEmpty()
        val placement = rawPlacement.takeIf(String::isNotEmpty)?.let {
            runCatching { parseUuid(it) }.getOrNull()?.takeUnless { id -> id == UUID(0, 0) }
        }
        val issue = when {
            displayName.length !in 1..160 || fields[name].any(::invalidContactCharacter) -> CsvRowIssue.Name
            !validEmail(address) || fields[email].any(::invalidContactCharacter) -> CsvRowIssue.Email
            rawPlacement.isNotEmpty() && placement == null -> CsvRowIssue.Publication
            else -> null
        }
        CandidateCsvRow(number, if (issue == null) CandidateImportEntry(displayName, address, placement) else null, issue)
    })
}

private val supportedHeaders = setOf("displayname", "email", "publicationid")

private fun parseCsvRecords(source: String, delimiter: Char): List<List<String>>? {
    val records = mutableListOf<List<String>>()
    val columns = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var closedQuote = false
    var index = 0
    fun finishField() {
        columns.add(field.toString())
        field.clear()
        closedQuote = false
    }
    fun finishRecord() {
        finishField()
        if (columns.size != 1 || columns.single().isNotBlank()) records.add(columns.toList())
        columns.clear()
    }
    while (index < source.length) {
        val ch = source[index++]
        if (quoted) {
            if (ch != '"') field.append(ch)
            else if (source.getOrNull(index) == '"') {
                field.append('"')
                index++
            } else {
                quoted = false
                closedQuote = true
            }
            continue
        }
        when (ch) {
            delimiter -> finishField()
            '\r', '\n' -> {
                if (ch == '\r' && source.getOrNull(index) == '\n') index++
                finishRecord()
            }
            '"' -> {
                if (field.isNotEmpty() || closedQuote) return null
                quoted = true
            }
            else -> {
                if (closedQuote) return null
                field.append(ch)
            }
        }
    }
    if (quoted) return null
    finishRecord()
    return records
}
