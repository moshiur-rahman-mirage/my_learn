package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of the database parts of mobile/test/savedArticles.test.ts (the queue runs come with capture, P7.3), plus search. */
class SavedArticlesTest {
    private fun input(title: String = "Tides", url: String = "https://example.com/tides?utm_source=x", folderId: Long? = null) =
        SaveInput(title = title, url = url, body = "Body.", folderId = folderId)

    @Test
    fun `creates the plan on first save, one TOPIC per article with note and source link`() {
        val db = TestDb.migrated()
        val (itemId, planId) = SavedArticles.save(db, input().copy(siteName = "Example", byline = "Ann"))
        val plan = db.first("SELECT name, external_id FROM learning_plan WHERE id = ?", listOf(planId))!!
        assertEquals(SavedArticles.PLAN_NAME, plan.string("name"))
        val item = db.first("SELECT * FROM learning_item WHERE id = ?", listOf(itemId))!!
        assertEquals("Tides", item.string("name"))
        assertEquals("TOPIC", item.string("item_type"))
        assertNull(item.longOrNull("parent_id"))
        assertTrue(Regex("^Example · saved \\d{4}-\\d{2}-\\d{2}$").matches(item.string("description")))
        val note = Notes.get(db, itemId)
        assertEquals(NoteFormat.MARKDOWN, note.format)
        assertTrue(
            Regex(
                "^# Tides\n\n\\*\\[Example]\\(https://example\\.com/tides\\?utm_source=x\\) · by Ann · saved \\d{4}-\\d{2}-\\d{2}\\*\n\n---\n\nBody\\."
            )
                .containsMatchIn(note.content!!),
            note.content
        )
        assertEquals(
            "https://example.com/tides?utm_source=x",
            db.first("SELECT url FROM item_link WHERE item_id = ?", listOf(itemId))!!.string("url")
        )
        assertEquals(plan.string("external_id"), db.first("SELECT value FROM app_meta WHERE key = 'saved_articles_plan'")!!.string("value"))
        assertEquals(
            setOf("plan", "item", "note", "link"),
            db.all("SELECT entity FROM sync_change WHERE origin IS NULL").map {
                it.string("entity")
            }.toSet()
        )
    }

    @Test
    fun `reuses the plan, and finds an existing plan of that name`() {
        val db = TestDb.migrated()
        assertTrue(assertThrows<RuleError> { Structure.createPlan(db, PlanInput("saved ARTICLES")) }.message!!.contains("Saved articles"))
        val preset = Fixtures.insertPlan(db, "saved ARTICLES")
        assertEquals(preset, SavedArticles.ensurePlan(db))
        SavedArticles.save(db, input())
        SavedArticles.save(db, input("Other", "https://example.com/other"))
        assertEquals(1, db.first("SELECT COUNT(*) AS n FROM learning_plan")!!.int("n"))
        assertEquals(2, db.first("SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ?", listOf(preset))!!.int("n"))
    }

    @Test
    fun `detects duplicates by canonical URL and can be told to save anyway`() {
        val db = TestDb.migrated()
        assertNull(SavedArticles.find(db, "https://example.com/tides"))
        val (itemId) = SavedArticles.save(db, input())
        assertEquals(ExistingArticle(itemId, "Tides"), SavedArticles.find(db, "http://www.example.com/tides/#top"))
        assertNull(SavedArticles.find(db, "https://example.com/other"))
        assertTrue(
            assertThrows<RuleError> {
                SavedArticles.save(db, input(url = "https://example.com/tides"))
            }.message!!.contains("Already saved")
        )
        val copy = SavedArticles.save(db, input(url = "https://example.com/tides").copy(allowDuplicate = true))
        assertEquals(listOf(itemId), SavedArticles.list(db, ArticleScope.All).filter { it.duplicate }.map { it.id })
        assertEquals(1, SavedArticles.deleteDuplicates(db))
        assertEquals(listOf(copy.itemId), SavedArticles.list(db, ArticleScope.All).map { it.id })
    }

    @Test
    fun `articles can be ticked done, archived, favourited and deleted`() {
        val db = TestDb.migrated()
        val (itemId) = SavedArticles.save(db, input())
        assertTrue(Items.setCompletion(db, itemId, true).completed)
        SavedArticles.setFavourite(db, itemId, true)
        assertEquals(1, SavedArticles.folders(db).favourites)
        assertEquals(1, SavedArticles.archiveRead(db))
        assertEquals(listOf(itemId), SavedArticles.list(db, ArticleScope.Archive).map { it.id })
        assertEquals(emptyList<SavedArticleRow>(), SavedArticles.list(db, ArticleScope.All))
        assertEquals(SavedCounts(emptyList(), 0, 0, 0, 1), SavedArticles.folders(db))
        SavedArticles.delete(db, itemId)
        assertNull(db.first("SELECT 1 FROM learning_item WHERE id = ?", listOf(itemId)))
        assertNull(db.first("SELECT 1 FROM item_note WHERE item_id = ?", listOf(itemId)))
        assertNull(db.first("SELECT 1 FROM item_link WHERE item_id = ?", listOf(itemId)))
        assertNull(db.first("SELECT 1 FROM app_meta WHERE key = 'saved_articles_flags'"))
    }

    @Test
    fun `keeps the title within the limit and falls back to the host`() {
        val db = TestDb.migrated()
        val a = SavedArticles.save(db, input("x".repeat(400)))
        assertEquals(300, db.first("SELECT name FROM learning_item WHERE id = ?", listOf(a.itemId))!!.string("name").length)
        val b = SavedArticles.save(db, input("   ", "https://www.news.org/a"))
        assertEquals("news.org", db.first("SELECT name FROM learning_item WHERE id = ?", listOf(b.itemId))!!.string("name"))
    }

    @Test
    fun `lists folders with counts and filters articles by folder`() {
        val db = TestDb.migrated()
        assertEquals(SavedCounts(emptyList(), 0, 0, 0, 0), SavedArticles.folders(db))
        val history = SavedArticles.createFolder(db, "  History  ")
        val science = SavedArticles.createFolder(db, "Science")
        SavedArticles.save(db, input("Kush", "https://e.com/kush", history))
        SavedArticles.save(db, input("Rome", "https://e.com/rome", history))
        SavedArticles.save(db, input("Tides", "https://e.com/tides"))
        val l = SavedArticles.folders(db)
        assertEquals(listOf("History" to 2, "Science" to 0), l.folders.map { it.name to it.count })
        assertEquals(1 to 3, l.unsorted to l.total)
        assertEquals(listOf("Rome", "Kush"), SavedArticles.list(db, ArticleScope.Folder(history)).map { it.name })
        assertEquals(listOf("Tides"), SavedArticles.list(db, ArticleScope.Unsorted).map { it.name })
        assertEquals(3, SavedArticles.list(db, ArticleScope.All).size)
        assertEquals(0, SavedArticles.list(db, ArticleScope.Folder(science)).size)
        assertEquals(history, SavedArticles.createFolder(db, "history"))
        assertTrue(assertThrows<RuleError> { SavedArticles.createFolder(db, "   ") }.message!!.contains("name"))
    }

    @Test
    fun `moves articles between folders, renames and deletes folders`() {
        val db = TestDb.migrated()
        val f = SavedArticles.createFolder(db, "A")
        val g = SavedArticles.createFolder(db, "B")
        val (itemId) = SavedArticles.save(db, input())
        SavedArticles.move(db, itemId, f)
        assertEquals(listOf(itemId), SavedArticles.list(db, ArticleScope.Folder(f)).map { it.id })
        SavedArticles.move(db, itemId, g)
        assertEquals(listOf(0, 1), SavedArticles.folders(db).folders.map { it.count })
        SavedArticles.move(db, itemId, null)
        assertEquals(listOf(itemId), SavedArticles.list(db, ArticleScope.Unsorted).map { it.id })
        assertTrue(assertThrows<RuleError> { SavedArticles.move(db, itemId, 99999) }.message!!.contains("folder"))
        assertTrue(
            assertThrows<RuleError> {
                SavedArticles.save(db, input(url = "https://e.com/x", folderId = itemId))
            }.message!!.contains("folder")
        )

        SavedArticles.move(db, itemId, f)
        SavedArticles.renameFolder(db, f, "New name")
        assertTrue(assertThrows<RuleError> { SavedArticles.renameFolder(db, g, "new NAME") }.message!!.contains("already a folder"))
        assertEquals(listOf("B", "New name"), SavedArticles.folders(db).folders.map { it.name })
        SavedArticles.rememberFolder(db, f)
        assertEquals(f, SavedArticles.lastFolder(db))
        SavedArticles.deleteFolder(db, f)
        assertNull(SavedArticles.lastFolder(db))
        assertEquals(listOf("B"), SavedArticles.folders(db).folders.map { it.name })
        assertEquals(listOf(itemId), SavedArticles.list(db, ArticleScope.Unsorted).map { it.id })
        assertNotNull(db.first("SELECT 1 FROM item_note WHERE item_id = ?", listOf(itemId)))
    }

    @Test
    fun `searches saved articles and shows reading time and thumbnails`() {
        val db = TestDb.migrated()
        val lead = "data:image/png;base64,QUJD"
        val (itemId) = SavedArticles.save(db, input().copy(body = "The moon pulls the oceans. " + "word ".repeat(400), leadImage = lead))
        val hits = SavedArticles.search(db, "ocean")
        assertEquals(listOf(itemId), hits.map { it.id })
        assertTrue(hits[0].snippet!!.any { it.hit && it.text.startsWith("ocean") })
        assertEquals(emptyList<SavedArticleRow>(), SavedArticles.search(db, "   "))
        assertEquals(3, SavedArticles.readMinutes(db, itemId))
        assertEquals(lead, SavedArticles.thumbnail(db, itemId))
    }

    @Test
    fun `search finds names, descriptions and notes, active plans first, optionally by tag`() {
        val db = TestDb.migrated()
        val active = Structure.createPlan(db, PlanInput("Java"))
        val old = Structure.createPlan(db, PlanInput("Old"))
        db.run("UPDATE learning_plan SET status = 'ARCHIVED' WHERE id = ?", listOf(old))
        val m = Structure.createItem(db, active, ItemInput("Collections", ItemType.MODULE), null)
        val t = Structure.createItem(db, active, ItemInput("HashMap", ItemType.TOPIC, "buckets and hashing"), m)
        val n = Structure.createItem(db, active, ItemInput("TreeMap", ItemType.TOPIC), m)
        Notes.save(db, n, "a red-black tree keeps keys sorted")
        Structure.createItem(db, old, ItemInput("Hash tables", ItemType.TOPIC), null)

        val byName = Search.run(db, "hash")
        assertEquals(listOf("HashMap", "Hash tables"), byName.hits.map { it.name })
        assertEquals(MatchedIn.NAME, byName.hits[0].matchedIn)
        assertEquals(listOf("Collections"), byName.hits[0].path)
        assertTrue(byName.hits[1].planArchived)
        assertEquals(MatchedIn.DESCRIPTION, Search.run(db, "buckets").hits.single().matchedIn)
        val note = Search.run(db, "sorted").hits.single()
        assertEquals(MatchedIn.NOTE, note.matchedIn)
        assertTrue(note.checkable)
        assertEquals(SearchResult(emptyList(), false), Search.run(db, "  "))
        Extras.setTags(db, t, listOf("Core"))
        assertEquals(listOf("HashMap"), Search.run(db, "", "core").hits.map { it.name })
    }
}
