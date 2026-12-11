package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.ImportOptions
import com.mylearn.tracker.domain.Spreadsheet
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class QuizzesTest {
    @Test
    fun `the quiz column is stored for its topic and results are kept`() {
        val db = TestDb.migrated()
        val text = "level,name,content,quiz\n1,Security,,\n" +
            "2,CIA,# CIA,\"Q: What is C?\nA) Confidentiality\nB) Cost\nAnswer: A\nWhy: first letter\n\nQ: Broken\nA) x\"\n"
        val sheets = listOf(Spreadsheet.readCsvText("r", text))
        val preview = Importer.preview(db, "r.csv", sheets, ImportOptions())
        assertEquals(1, preview.stats.quizzes)
        val plan = Importer.confirm(db, "r.csv", sheets, ImportOptions(), ImportTarget.New("Sec"), false).single()
        val id = db.first("SELECT id FROM learning_item WHERE plan_id = ? AND name = 'CIA'", listOf(plan.planId))!!.long("id")
        val qs = Quizzes.questions(db, id)
        assertEquals(1, qs.size)
        assertEquals("first letter", qs[0].why)
        val moduleId = db.first("SELECT id FROM learning_item WHERE plan_id = ? AND name = 'Security'", listOf(plan.planId))!!.long("id")
        assertNull(Quizzes.summary(db, moduleId))

        assertNull(Quizzes.summary(db, id)!!.last)
        Quizzes.record(db, id, 0, 1, now = 10)
        Quizzes.record(db, id, 1, 1, now = 20)
        val s = Quizzes.summary(db, id)!!
        assertEquals(20L, s.last!!.at)
        assertEquals(100, s.best!!.percent)
        assertEquals(2, Quizzes.attempts(db, id).size)
    }
}
