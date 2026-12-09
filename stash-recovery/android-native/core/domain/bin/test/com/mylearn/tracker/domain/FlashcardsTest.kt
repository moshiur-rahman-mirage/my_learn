package com.mylearn.tracker.domain

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** Pure flashcard cases (articleMarkdown, quickCards tests) and mobile/test/parity.test.ts. */
class FlashcardsTest {
    @Test
    fun `numbered markers Q1 and A1 are cards, like Q and A`() {
        val note = "Q1: First?\nA1: One\n\n- **Q2:** Second?\n- **A2:** Two\n\nQ10. not a marker\n\nQ3: Third?\nA3: Three\n"
        val cards = Flashcards.parseCards(note, NoteFormat.MARKDOWN)
        assertEquals(listOf("First?", "Second?", "Third?"), cards.map { it.question })
        assertEquals(listOf("One", "Two", "Three"), cards.map { it.answer })
    }

    @Test
    fun `an HTML card block parses`() {
        assertEquals(listOf(ParsedCard("q", "a")), Flashcards.parseCards("<p>Q: q</p><p>A: a</p>", NoteFormat.HTML))
    }

    @Test
    fun `escaped page text that looks like flashcards creates none`() {
        val md = "Q: What is a tide?\n\nA: The rise and fall of the sea.".replace("Q:", "Q\\:").replace("A:", "A\\:")
        assertEquals(emptyList<ParsedCard>(), Flashcards.parseCards(md, NoteFormat.MARKDOWN))
    }

    @Test
    fun `the same question twice is one card, keys ignore case and spacing`() {
        val cards = Flashcards.cardsOf("Q: Hello  World\nA: one\n\nQ: hello world\nA: two", NoteFormat.MARKDOWN)
        assertEquals(1, cards.size)
        assertEquals(24, cards[0].key.length)
        assertEquals(Flashcards.cardKey(" HELLO world "), cards[0].key)
        assertEquals(emptyList<ParsedCard>(), Flashcards.parseCards(null, NoteFormat.MARKDOWN))
        assertEquals(emptyList<ParsedCard>(), Flashcards.parseCards("Q: no answer\n# Heading\nA: late", NoteFormat.MARKDOWN))
    }

    @Test
    fun `fenced code stays in the answer`() {
        val cards = Flashcards.parseCards("Q: code?\nA: like this\n```\nQ: not a card\n\n```\nend", NoteFormat.MARKDOWN)
        assertEquals(1, cards.size)
        assertEquals("like this\n```\nQ: not a card\n\n```\nend", cards[0].answer)
    }

    /** The fixture, found by walking up from the working folder to the repository that holds `backend`. */
    private fun fixtureFile(): File {
        val path = "backend/src/test/resources/parity/flashcard-fixtures.json"
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, path).isFile) dir = dir.parentFile
        checkNotNull(dir) { "no $path above ${System.getProperty("user.dir")}" }
        return File(dir, path)
    }

    /** The desktop's own output for tricky notes: the Kotlin port must give exactly the same cards, keys and text. */
    @TestFactory
    fun `parity with the desktop (Java) implementation`(): List<DynamicTest> {
        val cases = Json.parseToJsonElement(fixtureFile().readText()).jsonObject["cases"]!!.jsonArray.map { it.jsonObject }
        assertTrue(cases.size > 10)
        return cases.map { c ->
            DynamicTest.dynamicTest(c.str("name")) {
                val format = NoteFormat.valueOf(c.str("format"))
                val content = c.str("content")
                val expected = c["cards"]!!.jsonArray.map {
                    it.jsonObject
                }.map { Card(it.str("question"), it.str("answer"), it.str("key")) }
                assertEquals(expected, Flashcards.cardsOf(content, format))
                if (format == NoteFormat.HTML) {
                    assertEquals(c.str("lines"), Text.htmlToLines(content))
                    assertEquals(c.str("plainText"), Text.htmlToPlainText(content))
                }
                assertEquals(c.str("wikiKey"), Text.wikiKey(content))
            }
        }
    }

    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content
}
