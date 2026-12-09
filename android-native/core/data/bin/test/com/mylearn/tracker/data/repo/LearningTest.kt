package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.HlColor
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.PlanEstimate
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.Xp
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Database halves of mobile/test: gamification (loadStats), today, shortRead, readingSpeed, planEstimate,
 * quickCards, flashcards and highlights.
 */
class LearningTest {
    private fun plan(db: Db, name: String) = Structure.createPlan(db, PlanInput(name))

    private fun topic(db: Db, planId: Long, name: String, parent: Long? = null) =
        Structure.createItem(db, planId, ItemInput(name, ItemType.TOPIC), parent)

    private fun module(db: Db, planId: Long, name: String) = Structure.createItem(db, planId, ItemInput(name, ItemType.MODULE), null)

    private fun words(n: Int) = List(n) { "word" }.joinToString(" ")

    private fun count(db: Db, sql: String, args: List<Any?> = emptyList()) = db.first(sql, args)!!.int("n")

    @Test
    fun `a note read to the end counts once per day towards XP, the goal, the streak and the year`() {
        val db = TestDb.migrated()
        val a = topic(db, plan(db, "P"), "A")
        Notes.save(db, a, "some words to read")
        ShortReads.markRead(db, a)
        ShortReads.markRead(db, a)
        ShortReads.markRead(db, a, LocalDateTime.now().minusDays(1))
        val s = Stats.load(db, 5)
        assertEquals(2, s.totals.reads)
        assertEquals(1, s.actionsToday)
        assertEquals(2, s.totals.currentStreak)
        assertEquals(2 * Xp.READ, s.xp)
        val year = Stats.yearActivity(db, LocalDateTime.now().year)
        assertEquals(1, year.first { it.day == Dates.today() }.actions)
    }

    @Test
    fun `year activity has a cell for every date and counts retained activity`() {
        val db = TestDb.migrated()
        val t = topic(db, plan(db, "P"), "Topic")
        fun iso(y: Int, m: Int, d: Int) = Dates.iso(LocalDateTime.of(y, m, d, 12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant())
        db.run("UPDATE learning_item SET created_at = ? WHERE id = ?", listOf(iso(2023, 1, 1), t))
        Items.setCompletion(db, t, true)
        db.run("UPDATE learning_item SET completed_at = ? WHERE id = ?", listOf(iso(2024, 2, 29), t))
        Notes.save(db, t, "Q: q\nA: a")
        val card = db.first("SELECT id FROM flashcard WHERE item_id = ?", listOf(t))!!.long("id")
        Cards.review(db, card, true)
        db.run("UPDATE flashcard SET last_reviewed_at = ? WHERE id = ?", listOf(iso(2024, 3, 1), card))
        assertEquals(365, Stats.yearActivity(db, 2023).size)
        val leap = Stats.yearActivity(db, 2024)
        assertEquals(366, leap.size)
        assertEquals(1, leap.first { it.day == "2024-02-29" }.actions)
        assertEquals(1, leap.first { it.day == "2024-03-01" }.actions)
        assertThrows<IllegalArgumentException> { Stats.yearActivity(db, 0) }
    }

    @Test
    fun `counts today's actions, the week and XP, and imports earn nothing`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val a = topic(db, p, "A")
        val b = topic(db, p, "B")
        val imported = topic(db, p, "Imported")
        db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")
        Items.setCompletion(db, a, true)
        Items.setCompletion(db, imported, true)
        db.run("UPDATE learning_item SET created_at = completed_at WHERE id = ?", listOf(imported))
        Notes.save(db, b, "Q: q\nA: a")
        Cards.review(db, db.first("SELECT id FROM flashcard")!!.long("id"), true)
        val s = Stats.load(db, 5)
        assertEquals(1, s.totals.topicsDone)
        assertEquals(1, s.totals.notes)
        assertEquals(1, s.totals.cardStages)
        assertEquals(0, s.totals.plansFinished)
        assertEquals(1, s.totals.currentStreak)
        assertEquals(2, s.actionsToday)
        assertEquals(7, s.week.size)
        assertEquals(2, s.week[6].actions)
        assertEquals(1, s.topicsWeek[6].actions)
        assertEquals(20 + 15 + 5, s.xp)
        assertEquals(1, s.level.level)
        assertTrue(s.badges.first { it.id == "first-step" }.earned)
    }

    @Test
    fun `counts finished plans and only notes you wrote`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val a = topic(db, p, "A")
        plan(db, "Empty")
        db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")
        Items.setCompletion(db, a, true)
        assertEquals(1, Stats.load(db, 10).totals.plansFinished)

        val d = TestDb.migrated()
        val q = plan(d, "P")
        val imp = topic(d, q, "Imported")
        val mine = topic(d, q, "Mine")
        Notes.save(d, imp, "came with the plan")
        d.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z' WHERE id = ?", listOf(mine))
        Notes.save(d, mine, "written later")
        assertEquals(1, Stats.load(d, 10).totals.notes)
    }

    @Test
    fun `today gathers next topics, due cards, time and completions`() {
        val db = TestDb.migrated()
        val p = Fixtures.insertPlan(db, "Java")
        Fixtures.insertPlan(db, "Archived", "ARCHIVED")
        val a = Fixtures.insertItem(db, p, "A", "TOPIC")
        Fixtures.insertItem(db, p, "B", "TOPIC", order = 1)
        db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")
        Items.setCompletion(db, a, true)
        Notes.save(db, a, "Q: q\nA: a")
        db.run("INSERT INTO time_log (item_id, minutes, logged_at) VALUES (?, 25, ?)", listOf(a, Dates.nowIso()))
        val d = Stats.today(db)
        assertEquals(listOf("Java"), d.nextUp.map { it.planName })
        assertEquals(listOf("B"), d.nextUp[0].topics.map { it.name })
        assertEquals(1, d.dueCards)
        assertEquals(25, d.minutesToday)
        assertEquals(1, d.completedToday)
        assertEquals(1, d.currentStreak)
        assertEquals(emptyList<DueReview>(), d.dueReviews)
        // Home counts only cards seen before, so a never-reviewed card is not "due again"
        assertEquals(HomeCounts(25, 0), Stats.homeCounts(db))
    }

    @Test
    fun `short reads pick active unread leaf notes and reset read state on edits`() {
        val db = TestDb.migrated()
        val p = plan(db, "Java")
        val m = module(db, p, "Collections")
        val t = topic(db, p, "HashMap", m)
        val noNote = topic(db, p, "No note", m)
        Notes.save(db, t, words(360))
        Notes.save(db, noNote, "")
        assertTrue(ShortReads.isPlanIncluded(db, p))
        ShortReads.setPlanIncluded(db, p, false)
        assertEquals(emptyList<Any>(), ShortReads.pick(db, 3))
        ShortReads.setPlanIncluded(db, p, true)
        val archived = plan(db, "Archived")
        db.run("UPDATE learning_plan SET status = 'ARCHIVED' WHERE id = ?", listOf(archived))
        Notes.save(db, topic(db, archived, "Old note"), "archived note")

        val picked = ShortReads.pick(db, 3).single()
        assertEquals(t, picked.itemId)
        assertEquals("Collections", picked.parentName)
        assertEquals(360, picked.wordCount)
        assertEquals(2, picked.minutes)
        assertTrue(picked.excerpt.startsWith("word word"))
        Reading.remember(db, t)
        assertFalse(ShortReads.isRead(db, t))
        ShortReads.markRead(db, t)
        assertTrue(ShortReads.isRead(db, t))
        assertEquals(emptyList<Any>(), ShortReads.pick(db, 3))
        assertEquals(setOf(t), ShortReads.readAmong(db, listOf(t)))
        db.run("UPDATE item_note SET updated_at = '2099-01-01T00:00:00.000Z' WHERE item_id = ?", listOf(t))
        assertFalse(ShortReads.isRead(db, t))
    }

    @Test
    fun `short reads avoid replaced picks when they can, and skip parents`() {
        val db = TestDb.migrated()
        val p = plan(db, "Many")
        val ids = (0 until 5).map { i -> topic(db, p, "Topic $i").also { Notes.save(db, it, words(200 * (i + 1))) } }
        val first = ShortReads.pick(db, 3)
        assertEquals(3, first.map { it.itemId }.toSet().size)
        val next = ShortReads.pick(db, 3, first.map { it.itemId })
        assertEquals(3, next.size)
        assertEquals(2, next.count { n -> first.none { it.itemId == n.itemId } })
        ShortReads.markRead(db, ids[0])
        assertEquals(ids.drop(1).toSet(), ShortReads.unreadAmong(db, ids))
        assertTrue(ShortReads.sample(db, 10, 3).all { it.minutes <= 3 })

        val d = TestDb.migrated()
        val q = plan(d, "Mixed")
        val m = module(d, q, "Overview")
        val parent = topic(d, q, "Parent topic", m)
        val leaf = topic(d, q, "Leaf", parent)
        Notes.save(d, m, words(200))
        Notes.save(d, parent, words(200))
        Notes.save(d, leaf, words(5400))
        val picked = ShortReads.pick(d, 3)
        assertEquals(listOf(leaf), picked.map { it.itemId })
        assertEquals(30, picked[0].minutes)
        assertEquals(leaf, ShortReads.pickWakeRead(d, listOf(q))?.itemId)
    }

    @Test
    fun `reading speed is kept per phone and estimates follow it`() {
        val db = TestDb.migrated()
        assertEquals(ShortRead.DEFAULT_WPM, Reading.wpm(db))
        assertEquals(216, Reading.recordReading(db, 600, 120.0))
        assertEquals(216, Reading.wpm(db))
        assertEquals(5, ShortRead.estimateReadingTime(words(1080), NoteFormat.MARKDOWN, Reading.wpm(db)).minutes)
    }

    @Test
    fun `reading order, last read and peek`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val m = module(db, p, "M")
        val a = topic(db, p, "A", m)
        val b = topic(db, p, "B", m)
        val c = topic(db, p, "C", m)
        Notes.save(db, a, words(360))
        Notes.save(db, c, "see")
        assertEquals(ReadingNav(null, c, 1, 2), Reading.nav(db, a))
        assertEquals(ReadingNav(null, a, 0, 2), Reading.nav(db, b))
        assertNull(Reading.lastItem(db))
        Reading.remember(db, a)
        Reading.saveProgress(db, a, 1.7)
        assertEquals(a, Reading.lastItem(db))
        assertEquals(LastRead(a, "A", "P", true, 1.0, 2), Reading.lastSummary(db))
        val peek = Reading.peek(db, a)!!
        assertEquals(listOf("M"), peek.path)
        assertEquals(2, peek.minutes)
        assertNull(Reading.peek(db, b)!!.excerpt)
    }

    @Test
    fun `plan estimate counts notes and shrinks as topics are completed`() {
        val db = TestDb.migrated()
        val p = Fixtures.insertPlan(db, "Java")
        val m = Fixtures.insertItem(db, p, "Basics", "MODULE")
        val a = Fixtures.insertItem(db, p, "A", "TOPIC", m)
        val b = Fixtures.insertItem(db, p, "B", "TOPIC", m, order = 1)
        Fixtures.insertItem(db, p, "No note", "TOPIC", m, order = 2)
        Notes.save(db, a, words(360))
        Notes.save(db, b, words(900))
        assertEquals(PlanEstimate(7.0, 7.0, 2, 2), Stats.planEstimate(db, p))
        Items.setCompletion(db, b, true)
        assertEquals(PlanEstimate(7.0, 2.0, 2, 1), Stats.planEstimate(db, p))
        val empty = Fixtures.insertPlan(db, "Empty")
        Fixtures.insertItem(db, empty, "T", "TOPIC")
        assertEquals(0, Stats.planEstimate(db, empty).notes)
    }

    @Test
    fun `quick cards append Q and A lines and refuse empty or repeated questions`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val t = topic(db, p, "Tides")
        Notes.save(db, t, "The moon pulls the sea.")
        assertEquals(1, QuickCards.add(db, t, "What pulls the sea?", "The moon\n pulls   the sea."))
        assertTrue(Notes.get(db, t).content!!.contains("The moon pulls the sea.\n\nQ: What pulls the sea?\nA: The moon pulls the sea.\n"))
        assertEquals(
            1,
            count(db, "SELECT COUNT(*) AS n FROM flashcard WHERE item_id = ? AND answer = 'The moon pulls the sea.'", listOf(t))
        )
        assertEquals(2, QuickCards.add(db, t, "Second?", "Yes"))
        assertTrue(assertThrows<RuleError> { QuickCards.add(db, t, "  ", "a") }.message!!.contains("question"))
        assertTrue(assertThrows<RuleError> { QuickCards.add(db, t, "q", " ") }.message!!.contains("answer"))
        assertTrue(assertThrows<RuleError> { QuickCards.add(db, t, " second?  ", "two") }.message!!.contains("already have a card"))
        assertTrue(assertThrows<RuleError> { QuickCards.add(db, 9999, "q", "a") }.message!!.contains("no longer exists"))

        val bare = topic(db, p, "Bare")
        assertEquals(1, QuickCards.add(db, bare, "q1", "a1"))
        assertEquals(NoteFormat.MARKDOWN, Notes.get(db, bare).format)
        val html = topic(db, p, "Html")
        Notes.save(db, html, "<p>Intro</p>", NoteFormat.HTML)
        assertEquals(1, QuickCards.add(db, html, "a < b?", "x & y"))
        assertEquals("<p>Intro</p><p>Q: a &lt; b?</p><p>A: x &amp; y</p>", Notes.get(db, html).content)
    }

    @Test
    fun `book cards go to one topic per book in the Quick cards plan`() {
        val db = TestDb.migrated()
        QuickCards.addBookCard(db, "Moby Dick", "Who is Ahab?", "The captain")
        QuickCards.addBookCard(db, "moby dick", "Who is Ishmael?", "The narrator")
        QuickCards.addBookCard(db, "Other Book", "q?", "a")
        val p = db.first("SELECT id FROM learning_plan WHERE name = ?", listOf(QuickCards.PLAN_NAME))!!.long("id")
        assertEquals(
            listOf("Moby Dick", "Other Book"),
            db.all("SELECT name FROM learning_item WHERE plan_id = ? ORDER BY name", listOf(p)).map {
                it.string("name")
            }
        )
        assertEquals(3, count(db, "SELECT COUNT(*) AS n FROM flashcard"))
    }

    @Test
    fun `cards are re-indexed once after a parser change, reviewed, retired and batched`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val item = topic(db, p, "I")
        Notes.save(db, item, "Q1: One?\nA1: First\n\nQ2: Two?\nA2: Second")
        db.run("DELETE FROM flashcard")
        db.run("DELETE FROM app_meta WHERE key = 'card_index_version'")
        assertTrue(Cards.reindexIfStale(db))
        assertEquals(2, count(db, "SELECT COUNT(*) AS n FROM flashcard WHERE item_id = ?", listOf(item)))
        assertFalse(Cards.reindexIfStale(db))

        assertEquals(listOf(FlashcardPlan(p, "P", 0, 2)), Cards.plans(db))
        val batch = Cards.studyBatch(db, p)
        assertEquals(2, batch.size)
        assertTrue(batch.all { it.isNew })
        val first = batch[0]
        assertEquals(CardReview(1, Dates.addDays(Dates.today(), 1)), Cards.review(db, first.id, true))
        assertEquals(CardReview(2, Dates.addDays(Dates.today(), 3)), Cards.review(db, first.id, true))
        assertEquals(CardReview(0, Dates.today()), Cards.review(db, first.id, false))
        assertEquals("2", db.first("SELECT value FROM app_meta WHERE key = ?", listOf(Cards.CARD_LEVELS_BANKED_KEY))!!.string("value"))
        assertEquals(1, Cards.countDue(db, Dates.today()))
        assertEquals(CardCounts(2, 2), Cards.counts(db, p))
        Cards.retire(db, first.id)
        assertEquals(0, Cards.countDue(db, Dates.today()))
        assertEquals(listOf(batch[1].id), Cards.due(db).map { it.id })
        assertEquals(listOf(FlashcardPlan(p, "P", 0, 1)), Cards.plans(db))
    }

    @Test
    fun `highlights are stored per item, recoloured on reselect, and counted`() {
        val db = TestDb.migrated()
        val p = plan(db, "P")
        val t = topic(db, p, "Note")
        assertTrue(assertThrows<RuleError> { NoteHighlights.add(db, t, NewHighlight("  ")) }.message!!.contains("Select"))
        val h = NoteHighlights.add(db, t, NewHighlight("moon", before = "the ", after = " pulls"))
        assertEquals(HlColor.YELLOW, h.color)
        val again = NoteHighlights.add(
            db,
            t,
            NewHighlight("moon", before = "the ", after = " pulls", color = HlColor.BLUE, note = " tide ")
        )
        assertEquals(h.id, again.id)
        assertEquals("tide", again.note)
        assertEquals(1, NoteHighlights.list(db, t).size)
        NoteHighlights.add(db, t, NewHighlight("sea"))
        assertEquals(listOf(HighlightCount(t, "Note", 2)), NoteHighlights.counts(db))
        val updated = NoteHighlights.update(db, t, h.id, color = HlColor.PINK, setNote = true)
        assertEquals(HlColor.PINK, updated[0].color)
        assertNull(updated[0].note)
        assertEquals(1, NoteHighlights.delete(db, t, h.id).size)
        NoteHighlights.clear(db, t)
        assertEquals(emptyList<Any>(), NoteHighlights.list(db, t))
        db.run("INSERT INTO app_meta (key, value) VALUES (?, 'not json')", listOf("highlights:$t"))
        assertEquals(emptyList<Any>(), NoteHighlights.list(db, t))
    }
}
