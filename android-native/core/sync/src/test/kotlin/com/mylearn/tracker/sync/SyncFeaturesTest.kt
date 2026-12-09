package com.mylearn.tracker.sync

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.sync.SyncFixtures.T0
import com.mylearn.tracker.sync.SyncFixtures.change
import com.mylearn.tracker.sync.SyncFixtures.extId
import com.mylearn.tracker.sync.SyncFixtures.insertItem
import com.mylearn.tracker.sync.SyncFixtures.insertPlan
import com.mylearn.tracker.sync.SyncFixtures.itemChange
import com.mylearn.tracker.sync.SyncFixtures.migratedDb
import com.mylearn.tracker.sync.SyncFixtures.response
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Ports of planSend, noteReadSync, syncPlanRename, syncBatching, syncPlanOnly and syncTransport tests, and qaFixes' isRealDay. */
class SyncFeaturesTest {
    private fun count(db: Db, sql: String, params: List<Any?> = emptyList()): Int = db.first(sql, params)!!.int("n")

    // --- send a plan (planSend.test.ts) ---

    private class Setup(
        val db: Db,
        val planId: Long,
        val topicId: Long,
        val extraId: Long,
        val planKey: String,
        val moduleKey: String,
        val topicKey: String
    )

    private fun setup(): Setup {
        val db = migratedDb()
        val planId = insertPlan(db, "Algorithms")
        val moduleId = insertItem(db, planId, "Sorting", "MODULE")
        val topicId = insertItem(db, planId, "Heap sort", "TOPIC", moduleId)
        val extraId = insertItem(db, planId, "Only on phone", "TOPIC", moduleId, order = 1)
        Notes.save(db, topicId, "Q: Heap?\nA: A tree.", NoteFormat.MARKDOWN)
        return Setup(
            db,
            planId,
            topicId,
            extraId,
            extId(db, "learning_plan", planId),
            extId(db, "learning_item", moduleId),
            extId(db, "learning_item", topicId)
        )
    }

    @Test
    fun `sends the whole plan as one copy, then forgets the request`() {
        val s = setup()
        val db = s.db
        val other = insertPlan(db, "Other")
        insertItem(db, other, "Not sent", "TOPIC")
        val server = FakeServer(listOf({ response() }))
        SyncClient.pair(db, server, "pc:1", "t")
        Force.requestSend(db, s.planKey)
        Force.requestSend(db, s.planKey) // once is enough

        val report = SyncClient.syncNow(db, server)

        val sent = server.requests[0].forcePlans!!.single()
        assertEquals(s.planKey, sent.planKey)
        assertEquals("Algorithms", sent.planName)
        val entities = sent.changes.map { it.entity }
        assertEquals(Entity.PLAN, entities[0])
        assertEquals(3, entities.count { it == Entity.ITEM })
        assertTrue(Entity.NOTE in entities)
        assertTrue(Entity.FLASHCARD in entities)
        assertEquals(s.topicKey, sent.changes.first { it.entity == Entity.NOTE }.key)
        assertFalse(sent.changes.any { it.data?.get("name")?.content == "Not sent" })
        assertEquals(listOf("Algorithms"), report.sentPlans)
        assertEquals(emptyList<String>(), Force.pendingSends(db))
        assertEquals(0, SyncClient.pendingCount(db))
    }

    @Test
    fun `keeps the send request when the sync fails`() {
        val s = setup()
        val failing = Transport { url, _, _, _ ->
            if (url.endsWith(
                    "/ping"
                )
            ) {
                """{"app":"learning-tracker","protocol":1,"epoch":"e1"}"""
            } else {
                throw SyncError("offline", SyncErrorKind.UNREACHABLE)
            }
        }
        SyncClient.pair(s.db, failing, "pc:1", "t")
        Force.requestSend(s.db, s.planKey)
        assertThrows<SyncError> { SyncClient.syncNow(s.db, failing) }
        assertEquals(listOf(s.planKey), Force.pendingSends(s.db))
    }

    @Test
    fun `a received plan replaces the phone copy, deletes rows the copy lacks, and is acknowledged once`() {
        val s = setup()
        val db = s.db
        val server0 = FakeServer(listOf({ response() }))
        SyncClient.pair(db, server0, "pc:1", "t")
        SyncClient.syncNow(db, server0) // everything pushed
        // an unsent phone edit of the plan: the computer's copy overrides it
        db.run("UPDATE learning_item SET name = 'Phone rename', updated_at = '2030-01-01T00:00:00.000Z' WHERE id = ?", listOf(s.topicId))

        val pk = s.planKey
        val copy = ForcedPlan(
            pk,
            "Algorithms (desk)",
            "2026-11-30T08:00:00.000Z",
            listOf(
                change(
                    Entity.PLAN,
                    pk,
                    "name" to "Algorithms (desk)",
                    "description" to null,
                    "status" to "ACTIVE",
                    "targetDate" to null,
                    "createdAt" to T0,
                    "updatedAt" to T0
                ),
                itemChange(s.moduleKey, pk, "Sorting", type = "MODULE"),
                change(
                    Entity.ITEM, s.topicKey, "planKey" to pk, "parentKey" to s.moduleKey, "type" to "TOPIC", "name" to "Heap sort (desk)",
                    "priority" to "MUST", "completed" to true, "completedAt" to T0, "displayOrder" to 0, "createdAt" to T0,
                    "updatedAt" to T0
                ),
                change(
                    Entity.ITEM, "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee", "planKey" to pk, "parentKey" to s.moduleKey, "type" to "TOPIC",
                    "name" to "From desk", "completed" to false, "displayOrder" to 1, "createdAt" to T0, "updatedAt" to T0
                )
            )
        )
        val server = FakeServer(listOf({ response(forcePlans = listOf(copy)) }, { response(cursor = 11) }))
        val report = SyncClient.syncNow(db, server)

        assertEquals(listOf("Algorithms (desk)"), report.receivedPlans)
        assertEquals(listOf("$pk@2026-11-30T08:00:00.000Z"), server.requests[1].forceAck)
        assertEquals(emptyList<Change>(), server.requests[1].changes)
        val items = db.all("SELECT name, is_completed FROM learning_item WHERE plan_id = ? ORDER BY name", listOf(s.planId))
            .map { it.string("name") to it.int("is_completed") }
        assertEquals(listOf("From desk" to 0, "Heap sort (desk)" to 1, "Sorting" to 0), items)
        assertNull(db.first("SELECT 1 FROM learning_item WHERE id = ?", listOf(s.extraId)))
        assertNull(db.first("SELECT 1 FROM item_note WHERE item_id = ?", listOf(s.topicId))) // the copy has no note
        assertEquals("Algorithms (desk)", db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(s.planId))!!.string("name"))
        assertEquals(0, SyncClient.pendingCount(db)) // nothing of it is pushed back

        // the acknowledgement got lost and the computer sends the same copy again: not re-applied
        db.run("UPDATE learning_item SET name = 'Edited after' WHERE id = ?", listOf(s.topicId))
        val again = FakeServer(listOf({ response(forcePlans = listOf(copy)) }, { response() }))
        val second = SyncClient.syncNow(db, again)
        assertEquals(emptyList<String>(), second.receivedPlans)
        assertEquals(listOf("$pk@2026-11-30T08:00:00.000Z"), again.requests[1].forceAck)
        assertEquals("Edited after", db.first("SELECT name FROM learning_item WHERE id = ?", listOf(s.topicId))!!.string("name"))
    }

    @Test
    fun `ignores a copy without its plan row instead of wiping the plan`() {
        val s = setup()
        val server = FakeServer(listOf({ response(forcePlans = listOf(ForcedPlan(s.planKey, "x", T0, emptyList()))) }, { response() }))
        SyncClient.pair(s.db, server, "pc:1", "t")
        val report = SyncClient.syncNow(s.db, server)
        assertEquals(listOf(Skipped(Entity.PLAN, s.planKey, "INVALID")), report.skipped)
        assertEquals(3, count(s.db, "SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ?", listOf(s.planId)))
    }

    // --- noteRead (noteReadSync.test.ts) ---

    @Test
    fun `a note read on the phone becomes a change line with a snapshot, and reads from the computer apply`() {
        val db = migratedDb()
        val plan = insertPlan(db, "P")
        val item = insertItem(db, plan, "A", "TOPIC")
        Notes.save(db, item, "words to read", NoteFormat.MARKDOWN)
        val itemKey = extId(db, "learning_item", item)
        ShortReads.markRead(db, item, LocalDateTime.of(2026, 12, 3, 9, 0))
        val line = db.first("SELECT key, origin FROM sync_change WHERE entity = 'noteRead'")!!
        assertEquals("$itemKey|2026-12-03", line.string("key"))
        assertNull(line.stringOrNull("origin"))
        val snap = Snapshots.read(db, Entity.NOTE_READ, line.string("key"))!!
        assertEquals(itemKey, snap["itemKey"]!!.content)
        assertEquals("2026-12-03", snap["readOn"]!!.content)

        val out = Apply.serverChanges(
            db,
            listOf(
                change(
                    Entity.NOTE_READ,
                    "$itemKey|2026-12-01",
                    "itemKey" to itemKey,
                    "readOn" to "2026-12-01",
                    "readAt" to "2026-12-01T08:00:00.000Z"
                ),
                change(Entity.NOTE_READ, "$itemKey|someday", "itemKey" to itemKey)
            ),
            0
        )
        assertEquals(1, out.applied)
        assertEquals(listOf(Skipped(Entity.NOTE_READ, "$itemKey|someday", "INVALID")), out.skipped)
        assertEquals(
            "2026-12-01T08:00:00.000Z",
            db.first("SELECT read_at FROM note_read WHERE item_id = ? AND read_on = '2026-12-01'", listOf(item))!!.string("read_at")
        )
    }

    @Test
    fun `refuses calendar days that do not exist`() {
        assertTrue(Apply.isRealDay("2026-02-28"))
        assertTrue(Apply.isRealDay("2028-02-29"))
        assertFalse(Apply.isRealDay("2026-02-31"))
        assertFalse(Apply.isRealDay("2026-13-01"))
    }

    // --- plans renamed on the computer (syncPlanRename.test.ts) ---

    private fun plan(key: String, name: String) = change(
        Entity.PLAN,
        key,
        "name" to name,
        "status" to "ACTIVE",
        "description" to null,
        "targetDate" to null
    )

    @Test
    fun `a new plan with an old name does not take over the renamed plan`() {
        val db = migratedDb()
        val oldKey = extId(db, "learning_plan", insertPlan(db, "Java"))
        val newKey = "11111111-1111-4111-8111-111111111111"
        Apply.serverChanges(db, listOf(plan(newKey, "Java"), plan(oldKey, "Kotlin")), Long.MAX_VALUE)
        val rows = db.all("SELECT external_id, name FROM learning_plan ORDER BY name").map { it.string("external_id") to it.string("name") }
        assertEquals(listOf(newKey to "Java", oldKey to "Kotlin"), rows)
    }

    @Test
    fun `still adopts a same-named plan the computer knows under another key`() {
        val db = migratedDb()
        insertPlan(db, "System Design")
        val serverKey = "22222222-2222-4222-8222-222222222222"
        Apply.serverChanges(db, listOf(plan(serverKey, "System Design")), 0)
        assertEquals(listOf(serverKey), db.all("SELECT external_id FROM learning_plan").map { it.string("external_id") })
    }

    // --- batching (syncBatching.test.ts) ---

    private fun item(key: String, parentKey: String?) = change(Entity.ITEM, key, "parentKey" to parentKey, "planKey" to "p")

    @Test
    fun `orderForPush puts parents before children and deletes last, and survives a cycle`() {
        val input =
            listOf(Change(Entity.ITEM, "gone", T0, true, null), item("c", "b"), item("b", "a"), item("a", null), change(Entity.PLAN, "p"))
        assertEquals(listOf("p", "a", "b", "c", "gone"), Batching.orderForPush(input).map { it.key })
        assertEquals(2, Batching.orderForPush(listOf(item("x", "y"), item("y", "x"))).size)
        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5)), Batching.chunk(listOf(1, 2, 3, 4, 5), 2))
        assertEquals(emptyList<List<Int>>(), Batching.chunk(emptyList<Int>(), 2))
    }

    private class Counting(val failOn: Int = Int.MAX_VALUE) : Transport {
        val requests = mutableListOf<SyncRequest>()
        private var failed = false

        override fun send(url: String, method: String, token: String, body: String?): String {
            if (url.endsWith("/ping")) return """{"app":"learning-tracker","protocol":1,"epoch":"e1"}"""
            val req = Protocol.json.decodeFromString(SyncRequest.serializer(), body!!)
            requests += req
            if (requests.size == failOn && !failed) {
                failed = true
                throw SyncError("boom", SyncErrorKind.UNREACHABLE)
            }
            return Protocol.json.encodeToString(SyncResponse.serializer(), response(cursor = 7, applied = req.changes.size))
        }
    }

    private fun bigPlan(items: Int, name: String = "P"): Db {
        val db = migratedDb()
        val plan = insertPlan(db, name)
        db.transaction { repeat(items) { insertItem(db, plan, "T$it", "TOPIC") } }
        return db
    }

    @Test
    fun `splits a large push into several requests that together carry every change once`() {
        val db = bigPlan(1200)
        val t = Counting()
        SyncClient.pair(db, t, "pc:1", "t")
        val seen = mutableListOf<Int>()
        val report = SyncClient.syncNow(db, t, onProgress = { p -> p.sent?.let { seen += it } })
        assertEquals(listOf(500, 500, 201), t.requests.map { it.changes.size })
        assertEquals(1201, t.requests.flatMap { r -> r.changes.map { it.key } }.toSet().size)
        assertEquals(Entity.PLAN, t.requests[0].changes[0].entity) // parent first
        assertTrue(t.requests.all { it.since == 0L })
        assertEquals(1201, report.pushed)
        assertEquals(1201, report.appliedOnServer)
        assertEquals(listOf(500, 1000), seen)
    }

    @Test
    fun `marks nothing as sent when a later batch fails, then resends everything`() {
        val db = bigPlan(1200)
        val t = Counting(failOn = 2)
        SyncClient.pair(db, t, "pc:1", "t")
        assertThrows<SyncError> { SyncClient.syncNow(db, t) }
        assertEquals(1201, SyncClient.pendingCount(db))
        t.requests.clear()
        SyncClient.syncNow(db, t)
        assertEquals(listOf(500, 500, 201), t.requests.map { it.changes.size })
        assertEquals(0, SyncClient.pendingCount(db))
    }

    @Test
    fun `splitForcedPlan leaves a small copy whole and marks the pieces of a large one`() {
        fun copy(n: Int) = ForcedPlan("p", "P", T0, listOf(change(Entity.PLAN, "p")) + List(n) { item("i$it", null) })
        val small = copy(10)
        assertEquals(listOf(small), Batching.splitForcedPlan(small))
        val pieces = Batching.splitForcedPlan(copy(1100), 500)
        assertEquals(listOf(500, 500, 101), pieces.map { it.changes.size })
        assertEquals(listOf(true, true, false), pieces.map { it.more ?: false })
        assertNull(pieces[0].keep)
        assertEquals(1101, pieces[2].keep!!.size)
        assertTrue("plan:p" in pieces[2].keep!!)
        assertEquals(Entity.PLAN, pieces[0].changes[0].entity)
    }

    @Test
    fun `a large Send this plan goes in pieces, the last one in the request that pulls`() {
        val db = bigPlan(1100, "Big")
        val t = Counting()
        SyncClient.pair(db, t, "pc:1", "t")
        Force.requestSend(db, db.first("SELECT external_id FROM learning_plan")!!.string("external_id"))
        val report = SyncClient.syncNow(db, t)
        val pieces = t.requests.flatMap { it.forcePlans.orEmpty() }
        assertTrue(pieces.size > 1)
        assertTrue(pieces.dropLast(1).all { it.more == true })
        assertEquals(1, t.requests.last().forcePlans!!.size)
        assertEquals(1101, t.requests.last().forcePlans!![0].keep!!.size)
        assertEquals(listOf("Big"), report.sentPlans)
    }

    // --- one-plan sync (syncPlanOnly.test.ts) ---

    @Test
    fun `a one-plan sync becomes a full sync when download everything again is pending`() {
        val db = migratedDb()
        val a = insertPlan(db, "Alpha")
        insertPlan(db, "Beta")
        val server = FakeServer(List(2) { { _: SyncRequest -> response() } })
        SyncClient.pair(db, server, "pc:1", "t")
        SyncClient.syncNow(db, server)
        SyncClient.requestRebuild(db)

        SyncClient.syncNow(db, server, planKeys = listOf(extId(db, "learning_plan", a)))

        assertNull(server.requests[1].planKeys) // a full download, not just Alpha
        assertEquals(0, server.requests[1].since)
        assertEquals(10, SyncClient.readConfig(db).since)
    }

    @Test
    fun `a one-plan sync still sends an edit made while its request was in flight`() {
        val db = migratedDb()
        val planId = insertPlan(db, "P")
        val t = insertItem(db, planId, "T", "TOPIC")
        val planKey = extId(db, "learning_plan", planId)
        val itemKey = extId(db, "learning_item", t)
        val server = FakeServer(
            listOf(
                {
                    Items.setCompletion(db, t, true)
                    response()
                },
                { response() }
            )
        )
        SyncClient.pair(db, server, "pc:1", "t")
        SyncClient.syncNow(db, server, planKeys = listOf(planKey))
        SyncClient.syncNow(db, server)
        assertEquals("true", server.requests[1].changes.first { it.key == itemKey }.data!!["completed"]!!.content)
    }

    @Test
    fun `a one-plan sync does not count what it pulled as phone changes`() {
        val db = migratedDb()
        val planKey = extId(db, "learning_plan", insertPlan(db, "P"))
        val key = "srv-item-0000-0000-0000-000000000001"
        val server = FakeServer(listOf({ response(listOf(itemChange(key, planKey, "From the computer"))) }))
        SyncClient.pair(db, server, "pc:1", "t")
        SyncClient.syncNow(db, server, planKeys = listOf(planKey))
        assertEquals("server", db.first("SELECT origin FROM sync_change WHERE key = ?", listOf(key))!!.string("origin"))
    }

    // --- the real transport (syncTransport.test.ts) ---

    private fun <T> withServer(handler: (com.sun.net.httpserver.HttpExchange) -> Unit, block: (String) -> T): T {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            try {
                handler(ex)
            } catch (_: Exception) {
                // the client gave up
            } finally {
                ex.close()
            }
        }
        server.start()
        try {
            return block("http://127.0.0.1:${server.address.port}")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a non-JSON reply (captive portal) is a protocol error`() {
        val e = withServer({ ex ->
            val body = "<html>Sign in</html>".toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.write(body)
        }) { url -> assertThrows<SyncError> { SyncClient.pair(migratedDb(), OkHttpTransport(2_000), url, "t") } }
        assertEquals(SyncErrorKind.PROTOCOL, e.kind)
    }

    @Test
    fun `a body that stalls after the headers times out`() {
        val e = withServer({ ex ->
            ex.sendResponseHeaders(200, 100)
            ex.responseBody.write("{".toByteArray())
            ex.responseBody.flush()
            Thread.sleep(2_000)
        }) { url -> assertThrows<SyncError> { OkHttpTransport(300).send("$url/api", "GET", "t", null) } }
        assertEquals(SyncErrorKind.UNREACHABLE, e.kind)
    }

    @Test
    fun `HTTP errors become readable sync errors`() {
        val e = withServer({ ex ->
            val body = """{"message":"Protocol mismatch"}""".toByteArray()
            ex.sendResponseHeaders(409, body.size.toLong())
            ex.responseBody.write(body)
        }) { url -> assertThrows<SyncError> { OkHttpTransport(2_000).send("$url/api", "POST", "t", "{}") } }
        assertEquals(SyncErrorKind.PROTOCOL, e.kind)
        assertEquals("Sync failed on the computer: Protocol mismatch", e.message)
        val unauthorized = withServer({ ex -> ex.sendResponseHeaders(401, -1) }) { url ->
            assertThrows<SyncError> { OkHttpTransport(2_000).send("$url/api", "GET", "t", null) }
        }
        assertEquals(SyncErrorKind.NOT_PAIRED, unauthorized.kind)
    }
}
