package com.mylearn.tracker.sync

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.sync.SyncFixtures.T0
import com.mylearn.tracker.sync.SyncFixtures.extId
import com.mylearn.tracker.sync.SyncFixtures.insertItem
import com.mylearn.tracker.sync.SyncFixtures.insertPlan
import com.mylearn.tracker.sync.SyncFixtures.itemChange
import com.mylearn.tracker.sync.SyncFixtures.migratedDb
import com.mylearn.tracker.sync.SyncFixtures.planChange
import com.mylearn.tracker.sync.SyncFixtures.response
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of mobile/test/syncClient.test.ts. */
class SyncClientTest {
    private fun names(db: Db, sql: String): List<String> = db.all(sql).map { it.string("name") }

    @Test
    fun `normalizes typed addresses and reads the QR code`() {
        assertEquals("http://192.168.1.20:38427", SyncClient.normalizeUrl(" 192.168.1.20:38427/ "))
        assertEquals("https://pc.local:8080", SyncClient.normalizeUrl("https://pc.local:8080"))
        assertEquals("http://10.0.0.5:38427" to "abc", SyncClient.parsePairingCode("""{"url":"http://10.0.0.5:38427","token":"abc"}"""))
        assertNull(SyncClient.parsePairingCode("not json"))
        assertNull(SyncClient.parsePairingCode("""{"url":"x"}"""))
    }

    @Test
    fun `pairing with a new computer starts a fresh history`() {
        val db = migratedDb()
        val server = FakeServer(emptyList())
        SyncClient.pair(db, server, "10.0.0.5:1", "t")
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES ('sync_since', '42')")
        SyncClient.pair(db, server, "10.0.0.5:1", "t2") // same computer: history kept
        assertEquals(42, SyncClient.readConfig(db).since)
        SyncClient.pair(db, server, "10.0.0.9:1", "t") // another computer
        assertEquals(0, SyncClient.readConfig(db).since)
    }

    @Test
    fun `refuses to sync before pairing`() {
        val e = assertThrows<SyncError> { SyncClient.syncNow(migratedDb(), FakeServer(emptyList())) }
        assertTrue(e.message!!.contains("Pair"))
        assertEquals(SyncErrorKind.NOT_PAIRED, e.kind)
    }

    @Test
    fun `can push only one plan`() {
        val db = migratedDb()
        val one = insertPlan(db, "Only one")
        val other = insertPlan(db, "Leave alone")
        insertItem(db, one, "One topic", "TOPIC")
        insertItem(db, other, "Other topic", "TOPIC")
        val oneKey = extId(db, "learning_plan", one)
        val server = FakeServer(listOf({ response() }))
        SyncClient.pair(db, server, "pc:1", "t")

        SyncClient.syncNow(db, server, planKeys = listOf(oneKey))

        assertEquals(listOf(oneKey), server.requests[0].planKeys)
        assertEquals(listOf("One topic", "Only one"), server.requests[0].changes.mapNotNull { it.data?.get("name")?.content }.sorted())
        assertEquals(2, SyncClient.pendingCount(db))
    }

    @Test
    fun `adopts a same-named plan instead of creating an empty duplicate`() {
        val db = migratedDb()
        insertPlan(db, "System Design")
        val serverKey = "dc5058c1-fb9f-4dfe-bb59-8da24bcd0553"
        val server =
            FakeServer(
                listOf({
                    response(listOf(planChange(serverKey, "System Design"), itemChange("system-topic", serverKey, "Introduction")))
                })
            )
        SyncClient.pair(db, server, "pc:1", "t")

        SyncClient.syncNow(db, server)

        assertEquals(
            listOf("System Design" to serverKey),
            db.all("SELECT name, external_id FROM learning_plan").map {
                it.string("name") to
                    it.string("external_id")
            }
        )
        assertEquals(listOf("Introduction"), names(db, "SELECT name FROM learning_item"))
    }

    @Test
    fun `coalesces overlapping sync requests for the same database`() {
        val db = migratedDb()
        val started = CountDownLatch(1)
        val finish = CountDownLatch(1)
        val server = FakeServer(
            listOf({
                started.countDown()
                finish.await(5, TimeUnit.SECONDS)
                response(cursor = 11)
            })
        )
        SyncClient.pair(db, server, "pc:1", "t")
        val pool = Executors.newFixedThreadPool(2)
        try {
            val first = pool.submit<SyncReport> { SyncClient.syncNow(db, server) }
            assertTrue(started.await(5, TimeUnit.SECONDS))
            val second = pool.submit<SyncReport> { SyncClient.syncNow(db, server) }
            Thread.sleep(100) // let the second call find the first one running
            finish.countDown()
            assertEquals(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS))
        } finally {
            pool.shutdownNow()
        }
        assertEquals(1, server.requests.size)
    }

    @Test
    fun `pushes local changes once, then only new ones`() {
        val db = migratedDb()
        val planId = insertPlan(db, "P")
        val t = insertItem(db, planId, "T", "TOPIC")
        val server = FakeServer(listOf({ response() }, { response(cursor = 11) }))
        SyncClient.pair(db, server, "pc:1", "t")

        SyncClient.syncNow(db, server)
        assertEquals(listOf("item", "plan"), server.requests[0].changes.map { it.entity }.sorted())
        assertEquals(0, SyncClient.pendingCount(db))

        Items.setCompletion(db, t, true)
        SyncClient.syncNow(db, server)
        assertEquals(10, server.requests[1].since)
        assertEquals("e1", server.requests[1].epoch)
        assertEquals(listOf("item", "plan", "review"), server.requests[1].changes.map { it.entity }.sorted())
    }

    @Test
    fun `keeps a row the user changed while the sync was under way, and pushes it next time`() {
        val db = migratedDb()
        val planId = insertPlan(db, "P")
        val t = insertItem(db, planId, "T", "TOPIC")
        val key = extId(db, "learning_item", t)
        val planKey = extId(db, "learning_plan", planId)
        val server = FakeServer(
            listOf(
                {
                    Items.setCompletion(db, t, true) // the user ticks the topic while the request is in flight
                    response(listOf(itemChange(key, planKey, "Server name")))
                },
                { response() }
            )
        )
        SyncClient.pair(db, server, "pc:1", "t")

        SyncClient.syncNow(db, server)
        val row = db.first("SELECT name, is_completed FROM learning_item WHERE id = ?", listOf(t))!!
        assertEquals("T" to 1, row.string("name") to row.int("is_completed"))
        SyncClient.syncNow(db, server)
        assertEquals("true", server.requests[1].changes.first { it.key == key }.data!!["completed"]!!.content)
    }

    @Test
    fun `follows pages and saves the cursor only after the last one`() {
        val db = migratedDb()
        val server = FakeServer(
            listOf(
                { response(listOf(planChange("p-1", "Paged")), more = true, cursor = 5) },
                { req ->
                    assertEquals(5, req.since)
                    assertEquals(emptyList<Change>(), req.changes)
                    response(listOf(itemChange("i-1", "p-1", "Leaf")), cursor = 9)
                }
            )
        )
        SyncClient.pair(db, server, "pc:1", "t")
        val seen = mutableListOf<SyncProgress>()
        val r = SyncClient.syncNow(db, server, onProgress = { seen += it })
        assertEquals(listOf(SyncProgress(1, 1, true), SyncProgress(2, 2, false)), seen)
        assertEquals(2, r.pages)
        assertEquals(9, SyncClient.readConfig(db).since)
        assertEquals(listOf("Leaf"), names(db, "SELECT name FROM learning_item"))
        assertEquals(0, SyncClient.pendingCount(db)) // what came from the server isn't pushed back
    }

    @Test
    fun `defers a child until its parent arrives on a later page`() {
        val db = migratedDb()
        val server = FakeServer(
            listOf(
                {
                    response(
                        listOf(planChange("plan-1", "Paged"), itemChange("child-1", "plan-1", "Child", parentKey = "parent-1")),
                        more = true,
                        cursor = 5
                    )
                },
                { response(listOf(itemChange("parent-1", "plan-1", "Parent", type = "MODULE")), cursor = 9) }
            )
        )
        SyncClient.pair(db, server, "pc:1", "t")
        val report = SyncClient.syncNow(db, server)
        assertEquals(emptyList<Skipped>(), report.skipped)
        assertEquals(listOf("Child", "Parent"), names(db, "SELECT name FROM learning_item ORDER BY name"))
    }

    @Test
    fun `a failed page leaves the cursor alone so the next sync repeats safely`() {
        val db = migratedDb()
        val server =
            FakeServer(listOf({ response(more = true, cursor = 5) }, { throw SyncError("Wi-Fi dropped", SyncErrorKind.UNREACHABLE) }))
        SyncClient.pair(db, server, "pc:1", "t")
        assertEquals("Wi-Fi dropped", assertThrows<SyncError> { SyncClient.syncNow(db, server) }.message)
        assertEquals(0, SyncClient.readConfig(db).since)
    }

    @Test
    fun `wipes and rebuilds when the desktop's history was replaced`() {
        val db = migratedDb()
        insertPlan(db, "Stale")
        val server = FakeServer(listOf({ response(listOf(planChange("fresh", "Fresh")), reset = true, epoch = "e2") }))
        SyncClient.pair(db, server, "pc:1", "t")
        val r = SyncClient.syncNow(db, server)
        assertTrue(r.reset)
        assertEquals(listOf("Fresh"), names(db, "SELECT name FROM learning_plan"))
        assertEquals("e2", SyncClient.readConfig(db).serverEpoch)
        assertEquals(0, SyncClient.pendingCount(db))
    }

    @Test
    fun `phoneName does not repeat the brand`() {
        assertEquals("Motorola edge 60 fusion", phoneName("motorola", "motorola edge 60 fusion"))
        assertEquals("Google Pixel 8", phoneName("Google", "Pixel 8"))
        assertEquals("Samsung SM-S918B", phoneName("samsung", "SM-S918B"))
        assertEquals("", phoneName(null, null))
    }

    // --- switching computers never duplicates plans ---

    private fun javaOn(planKey: String) = listOf(planChange(planKey, "Java"), itemChange("item-1", planKey, "Streams"))

    private fun phoneSyncedWith(url: String): Db {
        val db = migratedDb()
        val first = FakeServer(listOf({ response(javaOn("plan-key-A")) }))
        SyncClient.pair(db, first, url, "t")
        SyncClient.syncNow(db, first)
        return db
    }

    @Test
    fun `pairing with another computer replaces the phone's data instead of merging it`() {
        val db = phoneSyncedWith("test-server:1")
        val second = FakeServer(listOf({ response(javaOn("plan-key-B"), epoch = "real") }), "real")
        SyncClient.pair(db, second, "real-desktop:2", "t")
        assertTrue(SyncClient.readConfig(db).rebuild)

        val r = SyncClient.syncNow(db, second)
        assertTrue(r.rebuilt)
        assertEquals(0, second.requests[0].since)
        assertNull(second.requests[0].epoch)
        assertEquals(emptyList<Change>(), second.requests[0].changes) // pushes nothing to the new computer
        assertEquals(
            listOf("Java" to "plan-key-B"),
            db.all("SELECT name, external_id FROM learning_plan").map {
                it.string("name") to
                    it.string("external_id")
            }
        )
        assertEquals(listOf("Streams"), names(db, "SELECT name FROM learning_item"))
        assertFalse(SyncClient.readConfig(db).rebuild)
    }

    @Test
    fun `syncing many times with the same computer keeps one plan`() {
        val db = phoneSyncedWith("pc:1")
        val again = FakeServer(List(5) { { _: SyncRequest -> response(javaOn("plan-key-A")) } })
        repeat(5) { SyncClient.syncNow(db, again) }
        assertEquals(listOf("Java"), names(db, "SELECT name FROM learning_plan"))
        assertEquals(1, db.first("SELECT COUNT(*) AS n FROM learning_item")!!.int("n"))
    }

    @Test
    fun `re-pairing the same computer keeps the data`() {
        val db = phoneSyncedWith("pc:1")
        SyncClient.pair(db, FakeServer(emptyList()), "pc:1", "new-token")
        assertFalse(SyncClient.readConfig(db).rebuild)
    }

    @Test
    fun `switches saved network addresses for the same computer without rebuilding local progress`() {
        val db = phoneSyncedWith("pc-home:1")
        val localPlan = insertPlan(db, "Local progress")

        SyncClient.pair(db, FakeServer(emptyList()), "pc-office:1", "office-token", false, "Office")

        val cfg = SyncClient.readConfig(db)
        assertEquals("http://pc-office:1", cfg.url)
        assertEquals(10, cfg.since)
        assertEquals("e1", cfg.serverEpoch)
        assertFalse(cfg.rebuild)
        assertEquals("Local progress", db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(localPlan))!!.string("name"))
        assertEquals(
            listOf(SavedConnection(null, "http://pc-home:1", "t"), SavedConnection("Office", "http://pc-office:1", "office-token")),
            SyncClient.savedConnections(db)
        )
    }

    @Test
    fun `a phone that never synced uploads its own plans when first paired`() {
        val db = migratedDb()
        insertPlan(db, "Made offline")
        val server = FakeServer(listOf({ response() }))
        SyncClient.pair(db, server, "pc:1", "t")
        assertFalse(SyncClient.readConfig(db).rebuild)
        SyncClient.syncNow(db, server)
        assertTrue(server.requests[0].changes.any { it.entity == Entity.PLAN })
    }

    @Test
    fun `refuses to drop unsent changes when switching, unless told to`() {
        val db = phoneSyncedWith("test-server:1")
        insertPlan(db, "Unsent")
        val e = assertThrows<SyncError> { SyncClient.pair(db, FakeServer(emptyList(), "e2"), "real-desktop:2", "t") }
        assertEquals(SyncErrorKind.UNSENT_CHANGES, e.kind)
        assertEquals("http://test-server:1", SyncClient.readConfig(db).url) // unchanged
        SyncClient.pair(db, FakeServer(emptyList(), "e2"), "real-desktop:2", "t", true)
        assertTrue(SyncClient.readConfig(db).rebuild)
    }

    @Test
    fun `Download everything again rebuilds from the same computer`() {
        val db = phoneSyncedWith("pc:1")
        db.run("INSERT INTO learning_plan (name, external_id, created_at, updated_at) VALUES ('Java (2)', 'stray', ?, ?)", listOf(T0, T0))
        db.run("UPDATE sync_change SET origin = 'server'") // pretend it came from a bad merge, not a local edit
        SyncClient.requestRebuild(db)
        SyncClient.syncNow(db, FakeServer(listOf({ response(javaOn("plan-key-A")) })))
        assertEquals(listOf("Java"), names(db, "SELECT name FROM learning_plan"))
    }
}
