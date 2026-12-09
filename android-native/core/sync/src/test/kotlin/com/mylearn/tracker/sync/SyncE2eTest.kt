package com.mylearn.tracker.sync

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.DriverDb
import com.mylearn.tracker.data.repo.Cards
import com.mylearn.tracker.data.repo.ItemInput
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.data.repo.PlanInput
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.data.repo.Structure
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.Priority
import java.io.File
import java.net.ServerSocket
import java.net.URLEncoder
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestMethodOrder
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.condition.EnabledIfSystemProperty

/**
 * End to end (mobile/test/e2e/sync.e2e.test.ts): the real desktop server (backend jar) on a throwaway database, the
 * phone's sync code on the bundled SQLite, talking real HTTP through [OkHttpTransport]. After every sync both
 * databases must hold the same data.
 *
 *   cd backend && mvn -q package -DskipTests      # once, builds target/learning-tracker.jar
 *   LT_E2E=1 LT_JAVA=<a Java 21+ java binary> ./gradlew :core:sync:test --tests '*SyncE2eTest*'
 *
 * The backend needs Java 21+, while Gradle may run the tests on JDK 17: LT_JAVA picks the java that runs the jar.
 */
@EnabledIfSystemProperty(named = "lt.e2e", matches = "1")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class SyncE2eTest {
    private val jar = File(System.getProperty("lt.backendJar") ?: "../../backend/target/learning-tracker.jar")
    private val http = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
    private val transport = OkHttpTransport(30_000)
    private val driver = BundledSQLiteDriver()
    private lateinit var server: Process
    private lateinit var base: String
    private lateinit var serverDbPath: String
    private lateinit var token: String
    private lateinit var phone: Db
    private val desk = mutableMapOf<String, Long>()

    private fun api(method: String, path: String, body: JsonElement? = null): JsonElement? {
        val req = Request.Builder().url(base + path).method(
            method,
            body?.toString()?.toRequestBody("application/json".toMediaType()) ?: if (method == "GET") null else ByteArray(0).toRequestBody()
        ).build()
        http.newCall(req).execute().use { res ->
            val text = res.body.string()
            if (!res.isSuccessful) throw IllegalStateException("$method $path: ${res.code} $text")
            return if (res.code == 204 || text.isEmpty()) null else Json.parseToJsonElement(text)
        }
    }

    private fun id(e: JsonElement?): Long = e!!.jsonObject["id"]!!.jsonPrimitive.long

    private fun obj(vararg pairs: Pair<String, Any?>): JsonObject = buildJsonObject {
        for ((k, v) in pairs) {
            when (v) {
                null -> put(k, kotlinx.serialization.json.JsonNull)
                is String -> put(k, v)
                is Number -> put(k, v)
                is Boolean -> put(k, v)
                is JsonElement -> put(k, v)
                else -> error("bad value $v")
            }
        }
    }

    /** Everything sync carries, keyed by cross-device keys, plus the derived flashcards. */
    private fun dump(db: Db): Map<String, Any?> {
        val keys = linkedMapOf(
            Entity.PLAN to "SELECT external_id AS k FROM learning_plan",
            Entity.ITEM to "SELECT external_id AS k FROM learning_item",
            Entity.NOTE to "SELECT i.external_id AS k FROM item_note n JOIN learning_item i ON i.id = n.item_id",
            Entity.LINK to "SELECT external_id AS k FROM item_link",
            Entity.TIME_LOG to "SELECT external_id AS k FROM time_log",
            Entity.ITEM_TAG to "SELECT i.external_id || '|' || lower(t.name) AS k FROM item_tag x " +
                "JOIN learning_item i ON i.id = x.item_id JOIN tag t ON t.id = x.tag_id",
            Entity.REVIEW to "SELECT i.external_id AS k FROM item_review r JOIN learning_item i ON i.id = r.item_id",
            Entity.CONFIDENCE to "SELECT i.external_id AS k FROM item_confidence c JOIN learning_item i ON i.id = c.item_id",
            Entity.NOTE_READ to "SELECT i.external_id || '|' || r.read_on AS k FROM note_read r JOIN learning_item i ON i.id = r.item_id",
            Entity.FLASHCARD to "SELECT i.external_id || '|' || f.card_key AS k FROM flashcard f JOIN learning_item i ON i.id = f.item_id"
        )
        val out = linkedMapOf<String, Any?>()
        for ((entity, sql) in keys) {
            val ks = db.all(sql).map { it.string("k") }.sorted()
            out[entity] = ks.associateWith { Snapshots.read(db, entity, it) }
        }
        out["cards"] = db.all(
            """SELECT i.external_id AS item, f.card_key, f.question, f.answer, f.position FROM flashcard f
               JOIN learning_item i ON i.id = f.item_id ORDER BY i.external_id, f.position"""
        ).map { it.toMap() }
        out["noteRefs"] = db.all(
            "SELECT i.external_id AS item, r.target_name FROM note_ref r JOIN learning_item i ON i.id = r.source_item_id ORDER BY 1, 2"
        ).map { it.toMap() }
        return out
    }

    private fun serverDump(): Map<String, Any?> {
        val db = DriverDb.open(driver, serverDbPath)
        try {
            return dump(db)
        } finally {
            db.close()
        }
    }

    private fun assertInStep() = assertEquals(serverDump(), dump(phone))

    private fun deskPlanId(name: String): Long =
        api("GET", "/api/plans")!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == name }.let { id(it) }

    private fun phoneId(name: String): Long = phone.first("SELECT id FROM learning_item WHERE name = ?", listOf(name))!!.long("id")

    private fun deskItem(id: Long): JsonObject = api("GET", "/api/items/$id")!!.jsonObject["item"]!!.jsonObject

    @BeforeAll
    fun startServer() {
        check(jar.exists()) { "Build the backend first: ${jar.absolutePath} is missing" }
        val dataDir = Files.createTempDirectory("lt-e2e-").toFile()
        serverDbPath = File(dataDir, "learning-tracker.db").path
        val port = ServerSocket(0, 0, java.net.InetAddress.getLoopbackAddress()).use { it.localPort }
        base = "http://127.0.0.1:$port"
        val log = File(dataDir, "server.log")
        server = ProcessBuilder(
            System.getProperty("lt.java")?.ifEmpty { null } ?: "java",
            "-jar",
            jar.absolutePath,
            "--server.port=$port",
            "--app.data-dir=${dataDir.absolutePath}",
            "--app.backup.automatic=false",
            "--spring.main.banner-mode=off"
        ).redirectErrorStream(true).redirectOutput(log).start()
        for (i in 0 until 120) {
            val up = try {
                http.newCall(Request.Builder().url("$base/actuator/health").build()).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
            if (up) break
            check(server.isAlive) { "The backend stopped: " + log.readText().take(2000) }
            Thread.sleep(500)
        }
        token = api("GET", "/api/sync/pairing")!!.jsonObject["token"]!!.jsonPrimitive.content

        // the desktop has a plan before the phone ever syncs
        desk["plan"] = id(api("POST", "/api/plans", obj("name" to "Java", "description" to "Core Java")))
        fun item(name: String, type: String, parentId: Long?) = id(
            api(
                "POST",
                "/api/plans/${desk["plan"]}/items",
                obj("name" to name, "type" to type, "parentId" to parentId, "description" to null, "priority" to "MUST")
            )
        )
        desk["module"] = item("Collections", "MODULE", null)
        desk["list"] = item("ArrayList", "TOPIC", desk["module"])
        desk["map"] = item("HashMap", "TOPIC", desk["module"])
        api(
            "PUT",
            "/api/items/${desk["list"]}/notes",
            obj(
                "format" to "MARKDOWN",
                "content" to "Backed by an array. See [[HashMap]].\n\nQ: Growth factor?\nA: About 1.5x.\n\nQ: Random access cost? \nA: O(1)"
            )
        )
        api(
            "PUT",
            "/api/items/${desk["map"]}/notes",
            obj(
                "format" to "HTML",
                "content" to "<p>Q: Load factor?</p><p>A: 0.75 &amp; resize</p>"
            )
        )
        api("PUT", "/api/items/${desk["list"]}/tags", obj("tags" to JsonArray(listOf(JsonPrimitive("interview"), JsonPrimitive("Core")))))
        api("POST", "/api/items/${desk["list"]}/links", obj("url" to "docs.oracle.com/javase", "title" to "Docs"))
        api("POST", "/api/items/${desk["list"]}/time", obj("minutes" to 25))
        api("PATCH", "/api/items/${desk["map"]}/completion", obj("completed" to true))

        phone = SyncFixtures.migratedDb()
    }

    @AfterAll
    fun stopServer() {
        if (::server.isInitialized) server.destroy()
    }

    @Test
    @Order(1)
    fun `pairs and pulls everything on the first sync`() {
        SyncClient.pair(phone, transport, base.removePrefix("http://"), token)
        val r = SyncClient.syncNow(phone, transport, "Test phone")
        assertEquals(0, r.pushed)
        assertEquals(emptyList<Skipped>(), r.skipped)
        assertInStep()
        // flashcards derived on the phone have the desktop's keys, so their schedules can sync
        assertEquals(3, phone.first("SELECT COUNT(*) AS n FROM flashcard")!!.int("n"))
    }

    @Test
    @Order(2)
    fun `a second sync has nothing to do`() {
        val r = SyncClient.syncNow(phone, transport)
        assertEquals(listOf(0, 0), listOf(r.pushed, r.pulled))
    }

    @Test
    @Order(3)
    fun `pushes the phone's ticks, note edits and flashcard reviews`() {
        Items.setCompletion(phone, phoneId("ArrayList"), true)
        Notes.save(phone, phoneId("HashMap"), "# HashMap\n\nQ: Load factor?\nA: 0.75 (default)\n\nQ: Null keys?\nA: One.")
        val card = phone.first("SELECT id FROM flashcard WHERE question = 'Growth factor?'")!!.long("id")
        Cards.review(phone, card, true)
        assertTrue(SyncClient.pendingCount(phone) > 0)

        val r = SyncClient.syncNow(phone, transport)
        assertEquals(emptyList<Skipped>(), r.skipped)
        assertEquals(0, SyncClient.pendingCount(phone))
        assertInStep()
        assertTrue(deskItem(desk["list"]!!)["completed"]!!.jsonPrimitive.boolean)
    }

    @Test
    @Order(4)
    fun `pulls the desktop's renames, new items and deletions`() {
        val version = deskItem(desk["map"]!!)["version"]!!.jsonPrimitive.int
        api(
            "PUT",
            "/api/items/${desk["map"]}",
            obj("name" to "HashMap internals", "type" to "TOPIC", "description" to "buckets", "priority" to "SHOULD", "version" to version)
        )
        desk["set"] =
            id(api("POST", "/api/plans/${desk["plan"]}/items", obj("name" to "TreeSet", "type" to "TOPIC", "parentId" to desk["module"])))
        val links = api("GET", "/api/items/${desk["list"]}/links")!!.jsonArray
        api("DELETE", "/api/links/${id(links[0])}")

        SyncClient.syncNow(phone, transport)
        assertInStep()
        assertEquals("TreeSet", phone.first("SELECT name FROM learning_item WHERE name = ?", listOf("TreeSet"))?.string("name"))
    }

    @Test
    @Order(5)
    fun `a note edited on both sides keeps both texts everywhere`() {
        api("PUT", "/api/items/${desk["set"]}/notes", obj("format" to "MARKDOWN", "content" to "Desk: sorted set."))
        Thread.sleep(20)
        Notes.save(phone, phoneId("TreeSet"), "Phone: red-black tree.")

        val r = SyncClient.syncNow(phone, transport)
        assertEquals(1, r.conflicts.size)
        assertEquals(Entity.NOTE, r.conflicts[0].entity)
        assertEquals("MERGED", r.conflicts[0].resolution)
        val note = Notes.get(phone, phoneId("TreeSet")).content!!
        assertTrue("Phone: red-black tree." in note)
        assertTrue("Desk: sorted set." in note)
        assertInStep()
    }

    @Test
    @Order(6)
    fun `pushes a deletion made on the phone`() {
        phone.run("DELETE FROM learning_item WHERE name = ?", listOf("TreeSet"))
        SyncClient.syncNow(phone, transport)
        assertInStep()
        val e = assertThrows<IllegalStateException> { api("GET", "/api/items/${desk["set"]}") }
        assertTrue("404" in e.message!!)
    }

    @Test
    @Order(7)
    fun `pushes structure edits made on the phone`() {
        val planId = Structure.createPlan(phone, PlanInput("Phone plan", "made offline", "2027-06-30"))
        val m = Structure.createItem(phone, planId, ItemInput("Module", ItemType.MODULE, priority = Priority.MUST), null)
        val t1 = Structure.createItem(phone, planId, ItemInput("T1", ItemType.TOPIC), m)
        val t2 = Structure.createItem(phone, planId, ItemInput("T2", ItemType.TOPIC), m)
        Structure.createItem(phone, planId, ItemInput("T0", ItemType.TOPIC), m, 0)
        val gone = Structure.createItem(phone, planId, ItemInput("Gone", ItemType.TOPIC), null)
        Structure.moveItem(phone, t2, null, 0)
        Structure.reorderItem(phone, t1, 0)
        Structure.deleteItem(phone, gone)
        // moving a desktop item from another plan into this one is refused, as on the desktop
        val refused = assertThrows<RuleError> { Structure.moveItem(phone, phoneId("ArrayList"), m) }
        assertTrue("different plan" in refused.message!!)

        val r = SyncClient.syncNow(phone, transport)
        assertEquals(emptyList<Skipped>(), r.skipped)
        assertInStep()
        val tree = api("GET", "/api/plans/${deskPlanId("Phone plan")}/items")!!.jsonArray
        assertEquals(listOf("T2", "Module"), tree.map { it.jsonObject["name"]!!.jsonPrimitive.content })
        assertEquals(listOf("T1", "T0"), tree[1].jsonObject["children"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content })

        val v = phone.first("SELECT version FROM learning_plan WHERE id = ?", listOf(planId))!!.int("version")
        Structure.updatePlan(phone, planId, PlanInput("Phone plan", targetDate = "2027-06-30"), PlanStatus.ARCHIVED, v)
        SyncClient.syncNow(phone, transport)
        assertInStep()
        val plan = api("GET", "/api/plans")!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == "Phone plan" }
        assertEquals("ARCHIVED", plan["status"]!!.jsonPrimitive.content)
        assertEquals("2027-06-30", plan["targetDate"]!!.jsonPrimitive.content)
    }

    @Test
    @Order(8)
    fun `after a desktop restore the phone keeps its pending change and rebuilds from the desktop`() {
        val backup = api("POST", "/api/admin/backup")!!.jsonObject["fileName"]!!.jsonPrimitive.content
        api("POST", "/api/plans/${desk["plan"]}/items", obj("name" to "Lost by restore", "type" to "TOPIC", "parentId" to null))
        SyncClient.syncNow(phone, transport)
        assertTrue(phone.first("SELECT 1 AS x FROM learning_item WHERE name = ?", listOf("Lost by restore")) != null)

        api("POST", "/api/admin/backups/${URLEncoder.encode(backup, "UTF-8").replace("+", "%20")}/restore")
        Items.setCompletion(phone, phoneId("ArrayList"), false) // a change the phone makes meanwhile

        val r = SyncClient.syncNow(phone, transport)
        assertTrue(r.reset)
        assertInStep()
        assertNull(phone.first("SELECT 1 AS x FROM learning_item WHERE name = ?", listOf("Lost by restore")))
        assertEquals(false, deskItem(desk["list"]!!)["completed"]!!.jsonPrimitive.boolean)
    }
}
