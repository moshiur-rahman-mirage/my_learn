package com.mylearn.tracker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class QuizTest {
    private val sample = """
        Q: What does the CIA triad stand for?
        A) Confidentiality, Integrity, Availability
        B) Control, Identity, Access
        C) Cost, Impact, Audit
        Answer: A
        Why: It names the three core security goals.

        Q2. Which one is a hash?
        a) AES
        b) SHA-256
        Answer: b
        Explanation: AES encrypts,
        SHA hashes.
        Q: Broken one
        A) only one
        Answer: A
    """.trimIndent()

    @Test
    fun `parses questions, answers and explanations and skips incomplete ones`() {
        val qs = Quiz.parse(sample)
        assertEquals(2, qs.size)
        assertEquals("What does the CIA triad stand for?", qs[0].text)
        assertEquals(3, qs[0].options.size)
        assertEquals(0, qs[0].answer)
        assertEquals("It names the three core security goals.", qs[0].why)
        assertEquals("Which one is a hash?", qs[1].text)
        assertEquals(1, qs[1].answer)
        assertEquals("AES encrypts, SHA hashes.", qs[1].why)
    }

    @Test
    fun `json round trip and scoring`() {
        val qs = Quiz.parse(sample)
        assertEquals(qs, Quiz.fromJson(Quiz.toJson(qs)))
        assertEquals(1, Quiz.score(qs, listOf(0, 0)))
        assertEquals(2, Quiz.score(qs, listOf(0, 1)))
        assertEquals(0, Quiz.score(qs, listOf(null, null)))
        assertEquals(emptyList<McqQuestion>(), Quiz.fromJson("not json"))
        val at = listOf(QuizAttempt(5L, 3, 4))
        assertEquals(at, Quiz.attemptsFromJson(Quiz.attemptsToJson(at)))
        assertEquals(75, at[0].percent)
        assertNull(Quiz.parse("just text").firstOrNull())
    }
}
