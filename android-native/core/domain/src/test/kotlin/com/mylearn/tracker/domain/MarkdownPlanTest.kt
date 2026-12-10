package com.mylearn.tracker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarkdownPlanTest {
    @Test
    fun `headings and bullets become levels, tasks and notes`() {
        val md = """
            # Spring
            Intro text.

            ## Core
            - [x] DI
              - constructor injection
            - Scopes, and more

            ### Deep
            Some "quoted" note
        """.trimIndent()
        val csv = MarkdownPlan.toCsv(md).lines()
        assertEquals("level,type,name,completed,content,quiz", csv[0])
        assertEquals("1,,Spring,,Intro text.,", csv[1])
        assertEquals("2,,Core,,,", csv[2])
        assertEquals("3,,DI,TRUE,,", csv[3])
        assertEquals("4,,constructor injection,,,", csv[4])
        assertEquals("3,,\"Scopes, and more\",,,", csv[5])
        assertEquals("3,,Deep,,\"Some \"\"quoted\"\" note\",", csv[6])
    }

    @Test
    fun `skipped heading depths close the gap and code fences are not headings`() {
        val rows = Spreadsheet.readCsvText("t", MarkdownPlan.toCsv("# A\n### B\n```\n# not a heading\n```\n")).rows
        assertEquals(listOf("2", "", "B", "", "```\n# not a heading\n```", ""), rows[2])
    }

    @Test
    fun `looksLike needs an outline`() {
        assertTrue(MarkdownPlan.looksLike("# A\n## B\n"))
        assertTrue(MarkdownPlan.looksLike("# A\n- x\n- y"))
        assertFalse(MarkdownPlan.looksLike("just a paragraph\nof text"))
        assertFalse(MarkdownPlan.looksLike("level,name\n1,x"))
    }

    @Test
    fun `a quiz block becomes the quiz column and stays out of the note`() {
        val md = "# Topic\nNote text\n```quiz\nQ: One?\nA) x\nB) y\nAnswer: B\n```\nAfter"
        val rows = Spreadsheet.readCsvText("t", MarkdownPlan.toCsv(md)).rows
        assertEquals(listOf("1", "", "Topic", "", "Note text\nAfter", "Q: One?\nA) x\nB) y\nAnswer: B"), rows[1])
    }
}
