package com.example.mobileapp

import com.example.mobileapp.feature.applications.CandidateCsv
import com.example.mobileapp.feature.applications.CsvIssue
import com.example.mobileapp.feature.applications.CsvRowIssue
import com.example.mobileapp.feature.applications.parseCandidateCsv
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test

class CandidateImportCsvTest {
    @Test
    fun parsesBomExcelDelimiterQuotedNamesAndOptionalPublication() {
        val publication = UUID(0, 5)
        val text = "\uFEFFemail;displayName;publicationId\r\n" +
            "first@example.test;\"Name; \"\"Junior\"\"\";$publication\r\n" +
            "second@example.test;Second;\r\n"
        val rows = (parseCandidateCsv(text) as CandidateCsv.Rows).rows
        assertEquals(listOf(1, 2), rows.map { it.number })
        assertEquals("Name; \"Junior\"", rows[0].entry?.displayName)
        assertEquals(publication, rows[0].entry?.publicationId)
        assertEquals(null, rows[1].entry?.publicationId)
    }

    @Test
    fun keepsRowNumbersForInvalidRowsAndAcceptsTabSeparatedFiles() {
        val rows = (parseCandidateCsv(
            "displayName\temail\tpublicationId\nValid\tvalid@example.test\t\nBroken\tbad-email\t\n" +
                "Bad placement\tvalid@example.test\tnot-a-uuid\nToo few columns\n\"Bad\nName\"\tvalid@example.test\t",
        ) as CandidateCsv.Rows).rows
        assertEquals(listOf(1, 2, 3, 4, 5), rows.map { it.number })
        assertEquals(listOf(null, CsvRowIssue.Email, CsvRowIssue.Publication, CsvRowIssue.Columns, CsvRowIssue.Name), rows.map { it.issue })
    }

    @Test
    fun rejectsBadHeadersBrokenQuotesAndOversizedBatches() {
        assertEquals(CandidateCsv.Failure(CsvIssue.Header), parseCandidateCsv("displayName,unknown\nName,email@example.test"))
        assertEquals(CandidateCsv.Failure(CsvIssue.Format), parseCandidateCsv("displayName,email\n\"Never closed"))
        assertEquals(CandidateCsv.Failure(CsvIssue.Empty), parseCandidateCsv("displayName,email\n"))
        val header = "displayName,email\n"
        val line = "Name,email@example.test\n"
        assertEquals(100, (parseCandidateCsv(header + line.repeat(100)) as CandidateCsv.Rows).rows.size)
        assertEquals(CandidateCsv.Failure(CsvIssue.TooManyRows), parseCandidateCsv(header + line.repeat(101)))
    }
}
