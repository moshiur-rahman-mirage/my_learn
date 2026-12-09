package com.mylearn.tracker.domain

/**
 * Flashcards written in notes as "Q: ... / A: ..." (mobile/src/domain/flashcards.ts, port of backend
 * flashcard/FlashcardParser; keep in step: card keys must match on both devices or schedules won't sync).
 */
data class ParsedCard(val question: String, val answer: String)

data class Card(val question: String, val answer: String, val key: String)

object Flashcards {
    const val MAX_CARDS = 300
    const val MAX_QUESTION = 2_000
    const val MAX_ANSWER = 20_000

    /** Review intervals in days after each "Remembered" (FlashcardService.INTERVALS). */
    val CARD_INTERVALS = listOf(1, 3, 7, 14, 30, 60, 120)

    private val JS = Text.JS
    private val MARKER = Regex(
        "^$JS*(?:[-*+]$JS+|[0-9]+[.)]$JS+)?(?:\\*\\*|__)?([QqAa])[0-9]*(?:\\*\\*|__)?$JS*[:：](?:\\*\\*|__)?$JS?(${Text.JDOT}*)$"
    )
    private val FENCE = Regex("^$JS*(```|~~~)")
    private val HEADING = Regex("^$JS{0,3}#{1,6}$JS")

    /** The normalized question a card's key is the hash of: lower case, single spaces, stripped. */
    fun normalizeQuestion(question: String): String = Text.javaStrip(Text.collapseJavaSpaces(question.lowercase()))

    /** Card key: the first 12 bytes of SHA-256 of the normalized question, as 24 hex characters. */
    fun cardKey(question: String): String = Codec.sha256Hex(normalizeQuestion(question)).substring(0, 24)

    /** Parses the cards of a note, in order; the same question twice is one card. */
    fun parseCards(content: String?, format: NoteFormat): List<ParsedCard> {
        if (content == null || Text.javaIsBlank(content)) return emptyList()
        val text = if (format == NoteFormat.HTML) Text.htmlToLines(content) else content
        val lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        val cards = mutableListOf<ParsedCard>()
        val seen = HashSet<String>()
        var question: String? = null
        var answer: String? = null
        var inFence = false

        fun add() {
            val q0 = question ?: return
            val a0 = answer ?: return
            if (cards.size >= MAX_CARDS) return
            var q = Text.javaStrip(q0)
            var a = Text.javaStrip(a0)
            if (q.isEmpty() || a.isEmpty()) return
            if (q.length > MAX_QUESTION) q = q.substring(0, MAX_QUESTION)
            if (a.length > MAX_ANSWER) a = a.substring(0, MAX_ANSWER)
            if (seen.add(normalizeQuestion(q))) cards += ParsedCard(q, a)
        }

        for (line in lines) {
            if (FENCE.containsMatchIn(line)) {
                inFence = !inFence
                if (answer != null) answer += line + "\n"
                continue
            }
            if (inFence) {
                if (answer != null) answer += line + "\n"
                continue
            }
            val m = MARKER.find(line)
            val letter = m?.groupValues?.get(1)?.lowercase()
            if (letter == "q") {
                add()
                question = m.groupValues[2]
                answer = null
            } else if (letter == "a" && question != null && answer == null) {
                answer = m.groupValues[2] + "\n"
            } else if (Text.javaIsBlank(line) || HEADING.containsMatchIn(line)) {
                if (answer != null) {
                    add()
                    question = null
                    answer = null
                } else if (question != null && HEADING.containsMatchIn(line)) {
                    question = null // a question without an answer
                }
            } else if (answer != null) {
                answer += line + "\n"
            } else if (question != null) {
                question += "\n" + line
            }
            if (cards.size >= MAX_CARDS) return cards
        }
        add()
        return cards
    }

    /** Parses a note's cards and computes their keys. */
    fun cardsOf(content: String?, format: NoteFormat): List<Card> =
        parseCards(content, format).map { Card(it.question, it.answer, cardKey(it.question)) }
}
