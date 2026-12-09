package com.mylearn.tracker.domain

import com.mylearn.tracker.domain.article.Urls
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The pure cases of mobile/test/qaFixes.test.ts and smallBugs.test.ts (plan P2.7); the database cases are in RulesTest. */
class QaFixesTest {
    @Test
    fun `counts Bengali and Hindi words with their vowel signs as one word`() {
        assertEquals(4, ShortRead.estimateReadingTime("আমি বাংলায় গান গাই", NoteFormat.MARKDOWN).wordCount)
        assertEquals(5, ShortRead.estimateReadingTime("मैं हिंदी में गाना गाता", NoteFormat.MARKDOWN).wordCount)
        assertEquals(2, ShortRead.estimateReadingTime("don't stop", NoteFormat.MARKDOWN).wordCount)
    }

    @Test
    fun `links into the local network are flagged, public sites are not`() {
        for (u in listOf(
            "http://192.168.1.1/admin", "http://10.0.0.5", "http://172.20.1.1", "http://127.0.0.1:8080", "http://localhost/x",
            "http://router.local", "http://[::1]/", "http://[fe80::1]/", "http://169.254.169.254/", "http://nas/"
        )) {
            assertTrue(Urls.isPrivateHost(u), u)
        }
        for (u in listOf("https://example.com/a", "https://8.8.8.8/", "https://172.32.0.1/", "https://en.wikipedia.org/wiki/X")) {
            assertFalse(Urls.isPrivateHost(u), u)
        }
    }

    @Test
    fun `never cuts an emoji in half, and tells hash routes apart but not anchors`() {
        val cut = Urls.cleanTitle("a".repeat(9) + "😀" + "b".repeat(10), 11)
        assertEquals("a".repeat(9) + "…", cut)
        assertFalse(cut.any { it.isHighSurrogate() })
        assertNotEquals(Urls.canonical("https://app.example.com/#/a"), Urls.canonical("https://app.example.com/#/b"))
        assertEquals(Urls.canonical("https://example.com/post"), Urls.canonical("https://example.com/post#comments"))
    }

    @Test
    fun `does not announce a badge again after untick and re-tick`() {
        val earned = Gamification.badgesOf(LearningTotals(topicsDone = 1))
        val none = Gamification.badgesOf(LearningTotals())
        val lv = Gamification.levelOf(0)
        val s0 = Celebrations.snapshotOf(lv, none, false, "2026-12-07", null)
        val s1 = Celebrations.snapshotOf(lv, earned, false, "2026-12-07", s0)
        assertTrue(Celebrations.between(s0, s1, lv, earned, 0).isNotEmpty())
        val s2 = Celebrations.snapshotOf(lv, none, false, "2026-12-07", s1)
        val s3 = Celebrations.snapshotOf(lv, earned, false, "2026-12-07", s2)
        assertEquals(emptyList<Celebration>(), Celebrations.between(s2, s3, lv, earned, 0))
    }
}
