package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.SearchText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Port of mobile/test/rules.test.ts (plan P2.7): the business rules the phone shares with the desktop, run
 * against a real migrated database, plus the database cases of qaFixes.test.ts and smallBugs.test.ts.
 */
class RulesTest {
    private class Setup(val db: Db, val planId: Long, val moduleId: Long, val topicId: Long)

    private fun setup(): Setup {
        val db = TestDb.migrated()
        val planId = Fixtures.insertPlan(db, "Spring")
        val moduleId = Fixtures.insertItem(db, planId, "Core", "MODULE")
        return Setup(db, planId, moduleId, Fixtures.insertItem(db, planId, "Dependency Injection", "TOPIC", moduleId))
    }

    private fun today() = Dates.today()

    private fun inDays(n: Int) = Dates.addDays(today(), n)

    private fun forceDue(db: Db, table: String) = db.run("UPDATE $table SET due_on = ?", listOf(today()))

    private fun cards(db: Db, itemId: Long) = db.all("SELECT id, question FROM flashcard WHERE item_id = ?", listOf(itemId))

    private fun twentyCards() = (0 until 20).joinToString("\n\n") { "Q: q$it\nA: a$it" }

    // --- completion (ItemService.setCompletion) ---

    @Test
    fun `ticking a leaf topic schedules its first review tomorrow and bumps its version`() {
        val s = setup()
        val item = Items.setCompletion(s.db, s.topicId, true)
        assertTrue(item.completed)
        assertTrue(item.completedAt!!.endsWith("Z"))
        assertEquals(1, item.version)
        val r = s.db.first("SELECT stage, due_on FROM item_review WHERE item_id = ?", listOf(s.topicId))!!
        assertEquals(0 to inDays(1), r.int("stage") to r.string("due_on"))
    }

    @Test
    fun `unticking clears completion and cancels the review, ticking twice keeps the first time`() {
        val s = setup()
        val first = Items.setCompletion(s.db, s.topicId, true)
        val second = Items.setCompletion(s.db, s.topicId, true)
        assertEquals(first.completedAt, second.completedAt)
        assertEquals(1, second.version)
        val item = Items.setCompletion(s.db, s.topicId, false)
        assertFalse(item.completed)
        assertNull(item.completedAt)
        assertNull(s.db.first("SELECT * FROM item_review WHERE item_id = ?", listOf(s.topicId)))
    }

    @Test
    fun `refuses modules and topics with children`() {
        val s = setup()
        assertThrows<RuleError> { Items.setCompletion(s.db, s.moduleId, true) }
        Fixtures.insertItem(s.db, s.planId, "Sub", "TOPIC", s.topicId)
        assertTrue(
            assertThrows<RuleError> {
                Items.setCompletion(s.db, s.topicId, true)
            }.message!!.contains("Only topics without sub-items")
        )
    }

    @Test
    fun `completion is recorded for sync`() {
        val s = setup()
        val ext = s.db.first("SELECT external_id FROM learning_item WHERE id = ?", listOf(s.topicId))!!.string("external_id")
        fun seq() = s.db.first("SELECT seq FROM sync_change WHERE entity = 'item' AND key = ?", listOf(ext))!!.long("seq")
        val before = seq()
        Items.setCompletion(s.db, s.topicId, true)
        assertTrue(seq() > before)
        assertEquals(0, s.db.first("SELECT deleted FROM sync_change WHERE entity = 'review' AND key = ?", listOf(ext))!!.int("deleted"))
    }

    // --- topic reviews (ReviewService): 1, 7, 30 days ---

    @Test
    fun `reviews walk through the stages and finish, forgetting starts over`() {
        val s = setup()
        Items.setCompletion(s.db, s.topicId, true)
        forceDue(s.db, "item_review")
        val due = Reviews.due(s.db).single()
        assertEquals(listOf<Any?>("Dependency Injection", 1, 3, "Core"), listOf(due.name, due.review, due.of, due.parentName))
        assertEquals(ReviewResult(false, inDays(7)), Reviews.review(s.db, s.topicId, true))
        assertEquals(ReviewResult(false, inDays(30)), Reviews.review(s.db, s.topicId, true))
        assertEquals(ReviewResult(true, null), Reviews.review(s.db, s.topicId, true))
        assertEquals(emptyList<DueReview>(), Reviews.due(s.db))

        val t = setup()
        Items.setCompletion(t.db, t.topicId, true)
        Reviews.review(t.db, t.topicId, true)
        assertEquals(ReviewResult(false, inDays(1)), Reviews.review(t.db, t.topicId, false))
    }

    @Test
    fun `reviews of archived plans are hidden`() {
        val s = setup()
        Items.setCompletion(s.db, s.topicId, true)
        forceDue(s.db, "item_review")
        s.db.run("UPDATE learning_plan SET status = 'ARCHIVED' WHERE id = ?", listOf(s.planId))
        assertEquals(emptyList<DueReview>(), Reviews.due(s.db))
    }

    // --- notes (NoteService) ---

    @Test
    fun `a saved note derives flashcards, links and search text`() {
        val s = setup()
        val target = Fixtures.insertItem(s.db, s.planId, "Bean Scopes", "TOPIC")
        Notes.save(s.db, s.topicId, "Spring wires beans. See [[bean  scopes]].\n\nQ: What is DI?\nA: Handing objects their dependencies.")
        assertEquals(NoteFormat.MARKDOWN, Notes.get(s.db, s.topicId).format)
        val c = s.db.all("SELECT question, stage FROM flashcard WHERE item_id = ?", listOf(s.topicId)).map {
            it.string("question") to
                it.int("stage")
        }
        assertEquals(listOf("What is DI?" to 0), c)
        assertEquals(listOf("Dependency Injection"), Notes.backlinks(s.db, target).map { it.name })
        assertEquals(target, Notes.resolveLink(s.db, s.planId, "BEAN scopes"))
        assertEquals(listOf(MatchedIn.NOTE), Search.run(s.db, "handing").hits.map { it.matchedIn })
    }

    @Test
    fun `an empty note is deleted with everything derived from it`() {
        val s = setup()
        Notes.save(s.db, s.topicId, "Q: a\nA: b")
        Notes.save(s.db, s.topicId, "   ")
        assertNull(Notes.get(s.db, s.topicId).content)
        assertEquals(0, cards(s.db, s.topicId).size)
        assertEquals(1, s.db.first("SELECT deleted FROM sync_change WHERE entity = 'note'")!!.int("deleted"))
    }

    @Test
    fun `markup-only HTML is empty, but not an image or rule`() {
        assertTrue(Notes.isEmpty("<p>&nbsp;</p><p></p>", NoteFormat.HTML))
        assertFalse(Notes.isEmpty("<p><img src=\"x\"></p>", NoteFormat.HTML))
        assertFalse(Notes.isEmpty("<hr>", NoteFormat.HTML))
        assertFalse(Notes.isEmpty("<p></p>", NoteFormat.MARKDOWN))
    }

    @Test
    fun `editing an answer keeps the card schedule, removing a question deletes the card`() {
        val s = setup()
        Notes.save(s.db, s.topicId, "Q: Keep me\nA: old\n\nQ: Drop me\nA: x")
        val id = s.db.first("SELECT id FROM flashcard WHERE question = 'Keep me'")!!.long("id")
        s.db.run("UPDATE flashcard SET stage = 3 WHERE id = ?", listOf(id))
        Notes.save(s.db, s.topicId, "Q: keep   ME\nA: new answer")
        val rows = s.db.all("SELECT id, question, answer, stage FROM flashcard WHERE item_id = ?", listOf(s.topicId))
        assertEquals(
            listOf(listOf<Any>(id, "keep   ME", "new answer", 3)),
            rows.map { listOf(it.long("id"), it.string("question"), it.string("answer"), it.int("stage")) }
        )
    }

    // --- flashcards (FlashcardService): 1, 3, 7, 14, 30, 60, 120 days ---

    @Test
    fun `remembered moves through the intervals, forgot is due again today`() {
        val s = setup()
        Notes.save(s.db, s.topicId, "Q: q\nA: a")
        val card = Cards.due(s.db).single()
        assertEquals("q", card.question)
        assertEquals(CardCounts(1, 1), Cards.counts(s.db, s.planId))
        assertEquals(CardReview(1, inDays(1)), Cards.review(s.db, card.id, true))
        assertEquals(CardReview(2, inDays(3)), Cards.review(s.db, card.id, true))
        assertEquals(CardReview(0, today()), Cards.review(s.db, card.id, false))
        s.db.run("UPDATE flashcard SET stage = 20 WHERE id = ?", listOf(card.id))
        assertEquals(CardReview(21, inDays(120)), Cards.review(s.db, card.id, true))
    }

    @Test
    fun `a card schedule change is recorded for sync`() {
        val s = setup()
        Notes.save(s.db, s.topicId, "Q: q\nA: a")
        assertNull(s.db.first("SELECT * FROM sync_change WHERE entity = 'flashcard'"))
        Cards.review(s.db, Cards.due(s.db).single().id, true)
        assertEquals(0, s.db.first("SELECT deleted FROM sync_change WHERE entity = 'flashcard'")!!.int("deleted"))
    }

    @Test
    fun `a retired card stays out of the queue after its note is re-indexed`() {
        val s = setup()
        Notes.save(s.db, s.topicId, "Q: q\nA: first answer")
        Cards.retire(s.db, Cards.due(s.db).single().id)
        Notes.save(s.db, s.topicId, "Q: q\nA: updated answer")
        assertEquals(emptyList<DueCard>(), Cards.due(s.db))
        assertEquals(1, cards(s.db, s.topicId).size)
    }

    @Test
    fun `lists plans with new or due cards and loads at most 15 new ones from the selected plan`() {
        val s = setup()
        val otherPlanId = Fixtures.insertPlan(s.db, "Other plan")
        val otherTopicId = Fixtures.insertItem(s.db, otherPlanId, "Other topic", "TOPIC")
        val readPlanId = Fixtures.insertPlan(s.db, "Read only plan")
        val readTopicId = Fixtures.insertItem(s.db, readPlanId, "Read topic", "TOPIC")
        Notes.save(s.db, s.topicId, twentyCards())
        Notes.save(s.db, otherTopicId, "Q: other\nA: answer")
        Notes.save(s.db, readTopicId, "Q: read\nA: answer")
        Cards.review(s.db, Cards.due(s.db, readPlanId).first().id, true)

        val ids = cards(s.db, s.topicId).associate { it.string("question") to it.long("id") }
        val reviewedId = ids.getValue("q0")
        val retiredId = ids.getValue("q1")
        Cards.review(s.db, reviewedId, true)
        Cards.retire(s.db, retiredId)

        val batch = Cards.studyBatch(s.db, s.planId)
        assertEquals(15, batch.size)
        assertTrue(batch.all { it.planId == s.planId && it.isNew })
        assertTrue(batch.none { it.id == reviewedId || it.id == retiredId })
        // reviewed cards aren't due until tomorrow, so 'Read only plan' has nothing to study today
        assertEquals(listOf(FlashcardPlan(otherPlanId, "Other plan", 0, 1), FlashcardPlan(s.planId, "Spring", 0, 18)), Cards.plans(s.db))
        assertEquals(listOf("other"), Cards.studyBatch(s.db, otherPlanId).map { it.question })
    }

    @Test
    fun `brings reviewed cards back when due, before new ones, most overdue first`() {
        val s = setup()
        Notes.save(s.db, s.topicId, twentyCards())
        val ids = cards(s.db, s.topicId).associate { it.string("question") to it.long("id") }
        for (q in listOf("q0", "q1", "q2")) Cards.review(s.db, ids.getValue(q), true)
        s.db.run("UPDATE flashcard SET due_on = ? WHERE id = ?", listOf(inDays(-1), ids.getValue("q0")))
        s.db.run("UPDATE flashcard SET due_on = ? WHERE id = ?", listOf(inDays(-5), ids.getValue("q1")))

        val batch = Cards.studyBatch(s.db, s.planId)
        assertEquals(listOf("q1" to false, "q0" to false), batch.take(2).map { it.question to it.isNew })
        assertEquals(15, batch.size)
        assertTrue(batch.drop(2).all { it.isNew })
        assertTrue(batch.none { it.question == "q2" })
        val plan = Cards.plans(s.db).first { it.id == s.planId }
        assertEquals(2 to 17, plan.due to plan.fresh)
    }

    // --- search (SearchService) ---

    @Test
    fun `every search word becomes a safe quoted prefix`() {
        assertEquals("\"sprin\"* \"boo\"*", SearchText.toMatchQuery("sprin boo"))
        assertEquals("\"C\"* \"AND\"* \"x\"* \"OR\"* \"y\"*", SearchText.toMatchQuery("C++ \"AND\" (x) OR-y"))
        assertNull(SearchText.toMatchQuery("***"))
        assertEquals("\"Ünïcödé\"* \"中文\"*", SearchText.toMatchQuery("Ünïcödé 中文"))
        assertEquals(
            listOf(SearchText.Segment("a ", false), SearchText.Segment("hit", true), SearchText.Segment(" b", false)),
            SearchText.segments("a \u0002hit\u0003 b")
        )
    }

    @Test
    fun `search finds by prefix with the path, name hits first, and filters by tag`() {
        val s = setup()
        Fixtures.insertItem(s.db, s.planId, "Other", "TOPIC", order = 1)
        s.db.run("UPDATE learning_item SET description = 'about dependency handling' WHERE name = 'Other'")
        val r = Search.run(s.db, "depend inj")
        assertEquals(
            listOf(Triple("Dependency Injection", listOf("Core"), MatchedIn.NAME)),
            r.hits.map {
                Triple(it.name, it.path, it.matchedIn)
            }
        )
        assertEquals(s.topicId, r.hits[0].itemId)
        val d = Search.run(s.db, "handl")
        assertEquals(MatchedIn.DESCRIPTION, d.hits[0].matchedIn)
        assertTrue(d.hits[0].snippet.any { it.hit && it.text.lowercase().startsWith("handl") })

        s.db.run("INSERT INTO tag (name) VALUES ('Interview')")
        s.db.run("INSERT INTO item_tag (item_id, tag_id) SELECT ?, id FROM tag", listOf(s.topicId))
        assertEquals(listOf("Dependency Injection"), Search.run(s.db, "", "interview").hits.map { it.name })
        assertEquals(emptyList<SearchHit>(), Search.run(s.db, "core", "interview").hits)
        assertEquals(SearchResult(emptyList(), false), Search.run(s.db, "  "))
    }

    // --- qaFixes.test.ts and smallBugs.test.ts (database cases) ---

    @Test
    fun `plans are found ignoring case in every alphabet, and the saved-articles plan is left out of overall progress`() {
        val db = TestDb.migrated()
        Fixtures.insertPlan(db, "Физика")
        Fixtures.insertPlan(db, "Économie")
        assertEquals(listOf("Физика"), Plans.list(db, search = "физ").map { it.name })
        assertEquals(listOf("Économie"), Plans.list(db, search = "éco").map { it.name })

        val d = TestDb.migrated()
        val p = Fixtures.insertPlan(d, "Visible")
        Fixtures.insertItem(d, p, "T", "TOPIC")
        val saved = Fixtures.insertPlan(d, "Saved articles")
        Fixtures.insertItem(d, saved, "A1", "TOPIC")
        Fixtures.insertItem(d, saved, "A2", "TOPIC")
        assertEquals(1, Plans.overallProgress(d).total)
    }

    @Test
    fun `retired cards are not due, and renaming a folder to another's name in other case is refused`() {
        val db = TestDb.migrated()
        val p = Fixtures.insertPlan(db, "P")
        val t = Fixtures.insertItem(db, p, "T", "TOPIC")
        db.run(
            """INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, last_reviewed_at, created_at)
               VALUES (?, 'k', 'Q', 'A', 0, 1, '2020-01-01', ?, ?)""",
            listOf(t, Fixtures.T0, Fixtures.T0)
        )
        assertEquals(1, Cards.countDue(db, "2026-12-07"))
        Cards.retire(db, db.first("SELECT id FROM flashcard")!!.long("id"))
        assertEquals(0, Cards.countDue(db, "2026-12-07"))

        SavedArticles.createFolder(db, "Tech")
        val other = SavedArticles.createFolder(db, "News")
        assertTrue(assertThrows<RuleError> { SavedArticles.renameFolder(db, other, "tech") }.message!!.contains("already a folder"))
        SavedArticles.renameFolder(db, other, "news")
    }

    @Test
    fun `card XP survives Again, imported ticks finish no plan, and a quick card closes an open code block`() {
        val db = TestDb.migrated()
        val p = Fixtures.insertPlan(db, "P")
        val t = Fixtures.insertItem(db, p, "T", "TOPIC")
        db.run(
            "INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, created_at) VALUES (?, 'k', 'Q', 'A', 0, 0, '2020-01-01', ?)",
            listOf(t, Fixtures.T0)
        )
        val id = db.first("SELECT id FROM flashcard")!!.long("id")
        fun stages() = Stats.load(db, 10).totals.cardStages
        Cards.review(db, id, true)
        Cards.review(db, id, true)
        assertEquals(2, stages())
        Cards.review(db, id, false)
        assertEquals(2, stages())
        Cards.review(db, id, true)
        assertEquals(3, stages())

        val d = TestDb.migrated()
        val q = Fixtures.insertPlan(d, "Imported")
        val u = Fixtures.insertItem(d, q, "T", "TOPIC")
        d.run("UPDATE learning_item SET is_completed = 1, completed_at = created_at WHERE id = ?", listOf(u))
        assertEquals(0, Stats.load(d, 10).totals.plansFinished)

        val e = TestDb.migrated()
        val r = Fixtures.insertPlan(e, "P")
        val v = Fixtures.insertItem(e, r, "T", "TOPIC")
        Notes.save(e, v, "Intro\n\n```js\nconst x = 1", NoteFormat.MARKDOWN)
        assertEquals(1, QuickCards.add(e, v, "What is x?", "One"))
    }
}
