package com.mylearn.tracker.sync

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.DriverDb
import com.mylearn.tracker.data.db.Migrations
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/** Test helpers for the sync module (mobile/test/nodeDb.ts, fixtures.ts and the fake desktop of the sync tests). */
object SyncFixtures {
    const val T0 = "2026-11-25T10:00:00.000Z"
    private val driver = BundledSQLiteDriver()

    fun migratedDb(): DriverDb = DriverDb.open(driver, ":memory:").also {
        Migrations.configure(it)
        Migrations.migrate(it)
    }

    fun insertPlan(db: Db, name: String): Long = db.run(
        "INSERT INTO learning_plan (name, status, created_at, updated_at) VALUES (?, 'ACTIVE', ?, ?)",
        listOf(name, T0, T0)
    ).lastInsertRowId

    fun insertItem(db: Db, planId: Long, name: String, type: String, parentId: Long? = null, order: Int = 0): Long = db.run(
        """INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, is_completed, display_order, created_at, updated_at)
           VALUES (lower(hex(randomblob(16))), ?, ?, ?, ?, 0, ?, ?, ?)""",
        listOf(planId, parentId, type, name, order, T0, T0)
    ).lastInsertRowId

    fun extId(db: Db, table: String, id: Long): String =
        db.first("SELECT external_id FROM $table WHERE id = ?", listOf(id))!!.string("external_id")

    fun snap(vararg pairs: Pair<String, Any?>): Snapshot = linkedMapOf<String, JsonPrimitive>().also { m ->
        for ((k, v) in pairs) {
            m[k] = when (v) {
                null -> JsonNull
                is String -> JsonPrimitive(v)
                is Number -> JsonPrimitive(v)
                is Boolean -> JsonPrimitive(v)
                else -> error("bad snapshot value $v")
            }
        }
    }

    fun change(entity: String, key: String, vararg data: Pair<String, Any?>): Change = Change(entity, key, T0, false, snap(*data))

    fun planChange(key: String, name: String): Change = change(Entity.PLAN, key, "name" to name, "status" to "ACTIVE")

    fun itemChange(key: String, planKey: String, name: String, parentKey: String? = null, type: String = "TOPIC"): Change = change(
        Entity.ITEM,
        key,
        "planKey" to planKey,
        "parentKey" to parentKey,
        "type" to type,
        "name" to name,
        "completed" to false,
        "displayOrder" to 0
    )

    fun response(
        changes: List<Change> = emptyList(),
        cursor: Long = 10,
        more: Boolean = false,
        reset: Boolean = false,
        epoch: String = "e1",
        applied: Int = 0,
        forcePlans: List<ForcedPlan>? = null
    ): SyncResponse = SyncResponse(1, epoch, reset, cursor, more, T0, applied, emptyList(), emptyList(), changes, forcePlans)
}

/** A scripted desktop: answers each POST from the list and records the requests. */
class FakeServer(private val answers: List<(SyncRequest) -> SyncResponse>, private val pingEpoch: String = "e1") : Transport {
    val requests = mutableListOf<SyncRequest>()
    val urls = mutableListOf<String>()

    override fun send(url: String, method: String, token: String, body: String?): String {
        urls += url
        if (url.endsWith("/ping")) return """{"app":"learning-tracker","protocol":1,"epoch":"$pingEpoch"}"""
        val req = Protocol.json.decodeFromString(SyncRequest.serializer(), body!!)
        requests += req
        val answer = answers.getOrNull(requests.size - 1) ?: error("unexpected request #${requests.size}")
        return Protocol.json.encodeToString(SyncResponse.serializer(), answer(req))
    }
}
