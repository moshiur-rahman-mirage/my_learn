package com.mylearn.tracker.sync

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class SyncConfig(
    val deviceId: String,
    val url: String?,
    val token: String?,
    val serverEpoch: String?,
    val since: Long,
    val pushedSeq: Long,
    val lastSyncAt: String?,
    /** the next sync will download everything again */
    val rebuild: Boolean
)

@Serializable
data class SavedConnection(val label: String?, val url: String, val token: String)

data class SyncReport(
    val pushed: Int,
    var pulled: Int = 0,
    var appliedOnServer: Int = 0,
    val skipped: MutableList<Skipped> = mutableListOf(),
    val conflicts: MutableList<Conflict> = mutableListOf(),
    var reset: Boolean = false,
    /** this phone's data was replaced by the computer's (new computer, or "Download everything again") */
    var rebuilt: Boolean = false,
    var pages: Int = 0,
    /** plans this phone sent to replace the computer's copy ("Send this plan") */
    val sentPlans: List<String> = emptyList(),
    /** plans the computer sent that replaced this phone's copy */
    val receivedPlans: MutableList<String> = mutableListOf()
)

data class SyncProgress(
    /** pages received so far */
    val pages: Int,
    /** changes applied on this phone so far */
    val received: Int,
    /** more pages are coming */
    val more: Boolean,
    /** while pushing: changes the computer has taken so far, and how many there are in all */
    val sent: Int? = null,
    val toSend: Int? = null
)

enum class SyncErrorKind { NOT_PAIRED, UNREACHABLE, SERVER, PROTOCOL, UNSENT_CHANGES }

class SyncError(message: String, val kind: SyncErrorKind) : Exception(message)

/**
 * Sends one request and returns the response body (JSON text); throws [SyncError] for HTTP and network failures.
 * Blocking: call it off the main thread.
 */
fun interface Transport {
    fun send(url: String, method: String, token: String, body: String?): String
}

/**
 * Phone side of two-way sync (docs/SYNC_PROTOCOL.md §4; mobile/src/sync/client.ts). The phone keeps a logbook of
 * rows it changed; syncing hands the desktop the pages written since the last visit and takes back the desktop's
 * pages. The desktop decides any argument about the same row.
 */
object SyncClient {
    // app_meta keys (V7 creates the phone's OWN `sync_epoch`; the server's is stored separately)
    private const val DEVICE_ID = "device_id"
    private const val URL = "sync_server_url"
    private const val TOKEN = "sync_token"
    private const val SERVER_EPOCH = "sync_server_epoch"
    private const val SINCE = "sync_since"
    private const val PUSHED_SEQ = "sync_pushed_seq"
    private const val LAST_SYNC_AT = "sync_last_at"

    /** the computer whose data this phone holds (set by a completed sync; kept when unpairing) */
    private const val HISTORY_URL = "sync_history_url"
    private const val HISTORY_EPOCH = "sync_history_epoch"
    private const val CONNECTIONS = "sync_saved_connections"

    /** '1': the next sync discards the phone's synced data and downloads everything again */
    private const val REBUILD = "sync_rebuild"

    private val json = Protocol.json
    private val connectionsSerializer = ListSerializer(SavedConnection.serializer())

    private fun meta(db: Db, key: String): String? =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf(key))?.stringOrNull("value")

    private fun setMeta(db: Db, key: String, value: String?) {
        if (value == null) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(key))
        } else {
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(key, value))
        }
    }

    /** JS Number(text): an unparsable value is NaN, which the request would carry as null; here it is 0. */
    private fun number(v: String?): Long = v?.trim()?.toDoubleOrNull()?.toLong() ?: 0

    fun readConfig(db: Db): SyncConfig {
        var deviceId = meta(db, DEVICE_ID)
        if (deviceId.isNullOrEmpty()) {
            deviceId = db.first("SELECT lower(hex(randomblob(16))) AS id")!!.string("id")
            setMeta(db, DEVICE_ID, deviceId)
        }
        return SyncConfig(
            deviceId,
            meta(db, URL),
            meta(db, TOKEN),
            meta(db, SERVER_EPOCH),
            number(meta(db, SINCE)),
            number(meta(db, PUSHED_SEQ)),
            meta(db, LAST_SYNC_AT),
            meta(db, REBUILD) == "1"
        )
    }

    /** A damaged list is forgotten (pairing again saves a fresh one). */
    fun savedConnections(db: Db): List<SavedConnection> {
        val value = meta(db, CONNECTIONS) ?: return emptyList()
        return try {
            json.decodeFromString(connectionsSerializer, value)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Normalizes what the user typed or scanned: "192.168.1.20:38427" becomes "http://192.168.1.20:38427". */
    fun normalizeUrl(raw: String): String {
        var url = raw.trim().replace(Regex("/+$"), "")
        if (!Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(url)) url = "http://$url"
        return url
    }

    @Serializable
    private data class PairingCode(val url: String? = null, val token: String? = null)

    /** Parses the desktop's pairing QR code: {"url":"http://…","token":"…"}. */
    fun parsePairingCode(text: String): Pair<String, String>? = try {
        val v = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(PairingCode.serializer(), text)
        if (v.url != null && !v.token.isNullOrEmpty()) normalizeUrl(v.url) to v.token else null
    } catch (_: Exception) {
        null
    }

    /**
     * Checks the address and token with the desktop, then stores them. Pairing with a DIFFERENT computer than the one
     * this phone's data came from makes the next sync start fresh, so unsent changes would be lost: that needs
     * [discardUnsent], else a [SyncErrorKind.UNSENT_CHANGES] error. A phone that never synced keeps its data.
     */
    fun pair(db: Db, transport: Transport, rawUrl: String, token: String, discardUnsent: Boolean = false, label: String? = null): Ping {
        val url = normalizeUrl(rawUrl)
        val ping = decode(transport.send("$url/api/sync/ping", "GET", token, null), Ping.serializer())
        if (ping.app != "learning-tracker") throw SyncError("That address is not a Learning Tracker.", SyncErrorKind.PROTOCOL)
        if (ping.protocol != Protocol.PROTOCOL) {
            throw SyncError(
                "The computer speaks sync protocol ${ping.protocol}, this app ${Protocol.PROTOCOL}. Update the older one.",
                SyncErrorKind.PROTOCOL
            )
        }
        val old = readConfig(db)
        val history = meta(db, HISTORY_URL)
        val historyEpoch = meta(db, HISTORY_EPOCH)
        val sameComputer = history != null && (history == url || historyEpoch == ping.epoch)
        val otherComputer = history != null && !sameComputer
        if (otherComputer && !discardUnsent) {
            val unsent = pendingCount(db)
            if (unsent > 0) {
                throw SyncError(
                    "This phone has $unsent change(s) not yet sent to $history. Pairing with another computer replaces this phone's data " +
                        "with that computer's, so they would be lost.",
                    SyncErrorKind.UNSENT_CHANGES
                )
            }
        }
        db.transaction {
            if (old.url != url && !sameComputer) {
                setMeta(db, SINCE, "0")
                setMeta(db, SERVER_EPOCH, null)
                setMeta(db, LAST_SYNC_AT, null)
            }
            if (otherComputer) setMeta(db, REBUILD, "1")
            setMeta(db, URL, url)
            setMeta(db, TOKEN, token)
            val connections = savedConnections(db).toMutableList()
            val next = SavedConnection(label?.trim()?.ifEmpty { null }, url, token)
            val existing = connections.indexOfFirst { it.url == url }
            if (existing < 0) connections += next else connections[existing] = next
            setMeta(db, CONNECTIONS, json.encodeToString(connectionsSerializer, connections))
        }
        return ping
    }

    /** Makes the next sync replace this phone's synced data with the computer's; refuses while changes are unsent. */
    fun requestRebuild(db: Db, discardUnsent: Boolean = false) {
        if (!discardUnsent) {
            val unsent = pendingCount(db)
            if (unsent > 0) {
                throw SyncError(
                    "$unsent change(s) on this phone haven't been sent yet. Sync first, or discard them.",
                    SyncErrorKind.UNSENT_CHANGES
                )
            }
        }
        setMeta(db, REBUILD, "1")
    }

    fun unpair(db: Db) = db.transaction { listOf(URL, TOKEN, SERVER_EPOCH, SINCE).forEach { setMeta(db, it, null) } }

    /** Local changes not yet sent: lines changed on this phone after the last successful push. */
    private fun localChanges(db: Db, pushedSeq: Long, planKeys: List<String>?): List<Change> =
        db.all("SELECT entity, key, changed_at, deleted FROM sync_change WHERE origin IS NULL AND seq > ? ORDER BY seq", listOf(pushedSeq))
            .mapNotNull { l ->
                val entity = l.string("entity")
                val key = l.string("key")
                val data = if (l.bool("deleted")) null else Snapshots.read(db, entity, key)
                if (planKeys != null && !belongsToPlan(db, entity, key, data, planKeys)) return@mapNotNull null
                Change(entity, key, l.string("changed_at"), data == null, data)
            }

    private fun belongsToPlan(db: Db, entity: String, key: String, data: Snapshot?, planKeys: List<String>): Boolean {
        if (entity == Entity.PLAN) return key in planKeys
        val itemKey = when {
            entity == Entity.ITEM -> key

            entity == Entity.ITEM_TAG || entity == Entity.FLASHCARD || entity == Entity.NOTE_READ -> key.substringBefore('|')

            data?.get("itemKey")?.isString == true -> data.getValue("itemKey").content

            else -> db.first(
                when (entity) {
                    Entity.LINK ->
                        "SELECT i.external_id AS key FROM item_link x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?"

                    Entity.TIME_LOG ->
                        "SELECT i.external_id AS key FROM time_log x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?"

                    else -> "SELECT i.external_id AS key FROM learning_item i WHERE i.external_id = ?"
                },
                listOf(key)
            )?.stringOrNull("key")
        }
        if (itemKey.isNullOrEmpty()) return false
        val plan = db.first(
            "SELECT p.external_id AS key FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id WHERE i.external_id = ?",
            listOf(itemKey)
        )
        return plan != null && plan.string("key") in planKeys
    }

    /** Number of local changes waiting to be synced (shown on the Sync button). */
    fun pendingCount(db: Db): Int =
        db.first("SELECT COUNT(*) AS n FROM sync_change WHERE origin IS NULL AND seq > ?", listOf(readConfig(db).pushedSeq))?.int("n") ?: 0

    private fun maxSeq(db: Db): Long = db.first("SELECT COALESCE(MAX(seq), 0) AS s FROM sync_change")!!.long("s")

    /** Removes every synced row before rebuilding from the server (its history was replaced). */
    private fun wipe(db: Db) {
        db.run("DELETE FROM learning_plan") // cascades items and everything hanging off them
        db.run("DELETE FROM tag")
        db.run("DELETE FROM sync_change")
    }

    private val active = ConcurrentHashMap<Db, CompletableFuture<SyncReport>>()

    /**
     * Pushes local changes and pulls the desktop's, page by page; [onProgress] runs after each page. A second call
     * while one runs waits for that one and gets its report.
     */
    fun syncNow(
        db: Db,
        transport: Transport,
        deviceName: String? = null,
        onProgress: ((SyncProgress) -> Unit)? = null,
        planKeys: List<String>? = null
    ): SyncReport {
        val mine = CompletableFuture<SyncReport>()
        val running = active.putIfAbsent(db, mine)
        if (running != null) {
            return try {
                running.get()
            } catch (e: ExecutionException) {
                throw e.cause ?: e
            }
        }
        try {
            val report = performSync(db, transport, deviceName, onProgress, planKeys)
            mine.complete(report)
            return report
        } catch (e: Throwable) {
            mine.completeExceptionally(e)
            throw e
        } finally {
            active.remove(db, mine)
        }
    }

    private fun <T> decode(text: String, serializer: kotlinx.serialization.KSerializer<T>): T = try {
        json.decodeFromString(serializer, text)
    } catch (_: Exception) {
        throw SyncError(
            "The address answered, but not like the Learning Tracker (a Wi-Fi sign-in page, or another app?). Check the address.",
            SyncErrorKind.PROTOCOL
        )
    }

    private fun post(transport: Transport, cfg: SyncConfig, request: SyncRequest): SyncResponse {
        val res =
            decode(
                transport.send("${cfg.url}/api/sync", "POST", cfg.token!!, json.encodeToString(SyncRequest.serializer(), request)),
                SyncResponse.serializer()
            )
        if (res.protocol !=
            Protocol.PROTOCOL
        ) {
            throw SyncError("The computer answered with another sync protocol version.", SyncErrorKind.PROTOCOL)
        }
        return res
    }

    private class Part(val changes: List<Change>, val forcePlans: List<ForcedPlan>)

    private fun performSync(
        db: Db,
        transport: Transport,
        deviceName: String?,
        onProgress: ((SyncProgress) -> Unit)?,
        requested: List<String>?
    ): SyncReport {
        val cfg = readConfig(db)
        if (cfg.url == null || cfg.token == null) throw SyncError("Pair with your computer first (Sync → Pair).", SyncErrorKind.NOT_PAIRED)
        // A pending "download everything again" wipes the phone first, so it must be a full sync: a one-plan sync
        // would wipe, bring back only that plan, and clear the flag (the rest gone for good).
        val planKeys = if (cfg.rebuild) null else requested
        val rebuild = cfg.rebuild
        val pushedUpTo = maxSeq(db)
        val changes = if (rebuild) emptyList() else localChanges(db, cfg.pushedSeq, planKeys)
        // "Send this plan": whole-plan copies that replace the computer's (not when starting fresh)
        val sendKeys = Force.pendingSends(db)
        val forcePlans = if (rebuild) {
            emptyList()
        } else {
            val requestedAt = Dates.nowIso()
            sendKeys.mapNotNull { Force.planCopy(db, it, requestedAt) }
        }
        val report = SyncReport(pushed = changes.size, sentPlans = forcePlans.map { it.planName })

        // Push in batches. Every part but the last goes in its own request whose answer is not used: the cursor stays
        // put, so the last request (which pulls) sees the same history and a reset is still noticed. Nothing is marked
        // sent until the last request succeeds, and the computer applies repeats harmlessly.
        val parts = (
            Batching.chunk(Batching.orderForPush(changes), Batching.PUSH_BATCH_SIZE).map { Part(it, emptyList()) } +
                forcePlans.flatMap { Batching.splitForcedPlan(it) }.map { Part(emptyList(), listOf(it)) }
            ).toMutableList()
        var lastPart = parts.removeLastOrNull() ?: Part(emptyList(), emptyList())
        // a plan copy that fits in one piece rides with the last ordinary changes, as one request
        val before = parts.lastOrNull()
        if (lastPart.forcePlans.isNotEmpty() && before != null && before.forcePlans.isEmpty()) {
            parts.removeAt(parts.size - 1)
            lastPart = Part(before.changes, lastPart.forcePlans)
        }
        val toSend = changes.size + forcePlans.sumOf { it.changes.size }
        var sentSoFar = 0
        for (part in parts) {
            val res = post(
                transport,
                cfg,
                SyncRequest(
                    Protocol.PROTOCOL, cfg.deviceId, deviceName, cfg.serverEpoch, cfg.since, Dates.nowIso(), part.changes,
                    planKeys = planKeys, forcePlans = part.forcePlans.ifEmpty { null }
                )
            )
            report.appliedOnServer += res.applied
            report.skipped += res.skipped
            report.conflicts += res.conflicts
            sentSoFar += part.changes.size + part.forcePlans.sumOf { it.changes.size }
            onProgress?.invoke(SyncProgress(0, 0, true, sentSoFar, toSend))
        }

        var request = SyncRequest(
            Protocol.PROTOCOL, cfg.deviceId, deviceName, if (rebuild) null else cfg.serverEpoch, if (rebuild) 0 else cfg.since,
            Dates.nowIso(), lastPart.changes, planKeys = planKeys, forcePlans = lastPart.forcePlans.ifEmpty { null }
        )
        var deferred = emptyList<Change>()
        var acks = mutableListOf<String>()
        var ackRounds = 0
        while (true) {
            val res = post(transport, cfg, request)
            val first = report.pages == 0
            report.pages++
            db.transaction {
                val fresh = first && (res.reset || rebuild)
                if (fresh) {
                    report.reset = res.reset
                    report.rebuilt = rebuild
                    wipe(db)
                }
                val seqBefore = maxSeq(db)
                val seen = HashSet<Pair<String, String>>()
                val combined = (deferred + res.changes).filter { seen.add(it.entity to it.key) }
                val outcome = Apply.serverChanges(db, combined, if (fresh) 0 else pushedUpTo)
                val waiting = setOf("PARENT_DELETED", "PLAN_DELETED")
                deferred = outcome.skipped.filter { it.reason in waiting }
                    .mapNotNull { s -> combined.firstOrNull { it.entity == s.entity && it.key == s.key } }
                // what came from the server is not ours to push back
                if (planKeys != null) {
                    // only the rows that were sent: an edit made while the request was in flight still goes out next time
                    for (c in changes) {
                        db.run(
                            "UPDATE sync_change SET origin = 'server' WHERE origin IS NULL AND seq <= ? AND entity = ? AND key = ?",
                            listOf(pushedUpTo, c.entity, c.key)
                        )
                    }
                }
                db.run("UPDATE sync_change SET origin = 'server' WHERE seq > ?", listOf(seqBefore))
                report.pulled += outcome.applied
                report.skipped += outcome.skipped.filter { it.reason !in waiting }

                // plans the computer sent: they replace this phone's copy, after the ordinary changes
                val received = res.forcePlans.orEmpty()
                if (received.isNotEmpty()) {
                    val beforeForce = maxSeq(db)
                    for (f in received) {
                        if (!Force.wasApplied(db, f.id)) {
                            val forced = Force.applyPlan(db, f)
                            report.pulled += forced.applied
                            report.skipped += forced.skipped
                            report.receivedPlans += f.planName
                            Force.markApplied(db, f.id)
                        }
                        acks += f.id
                    }
                    db.run("UPDATE sync_change SET origin = 'server' WHERE seq > ?", listOf(beforeForce))
                }
                if (first) {
                    // the computer took the copies sent with this request: they are done, as are their rows
                    Force.clearSends(db, sendKeys)
                    for (f in forcePlans) {
                        for (c in f.changes) {
                            db.run(
                                "UPDATE sync_change SET origin = 'server' WHERE origin IS NULL AND seq <= ? AND entity = ? AND key = ?",
                                listOf(pushedUpTo, c.entity, c.key)
                            )
                        }
                    }
                    report.appliedOnServer += res.applied
                    report.skipped += res.skipped
                    report.conflicts += res.conflicts
                    // a plan-only sync must not mark unrelated local changes or advance the global cursor
                    setMeta(
                        db,
                        PUSHED_SEQ,
                        (
                            if (planKeys != null) {
                                cfg.pushedSeq
                            } else if (fresh) {
                                maxSeq(db)
                            } else {
                                pushedUpTo
                            }
                            ).toString()
                    )
                }
                if (!res.more) {
                    if (planKeys == null) setMeta(db, SINCE, res.cursor.toString())
                    setMeta(db, SERVER_EPOCH, res.epoch)
                    setMeta(db, LAST_SYNC_AT, Dates.nowIso())
                    setMeta(db, HISTORY_URL, cfg.url)
                    setMeta(db, HISTORY_EPOCH, res.epoch)
                    setMeta(db, REBUILD, null)
                }
            }
            onProgress?.invoke(SyncProgress(report.pages, report.pulled, res.more))
            // tell the computer which sent plans arrived, so it stops sending them (one short extra request)
            val ack = acks.isNotEmpty() && ackRounds < 3
            if (!res.more && !ack) return report
            if (!res.more) ackRounds++
            request = SyncRequest(
                request.protocol, request.deviceId, request.deviceName, res.epoch, res.cursor, Dates.nowIso(), emptyList(),
                planKeys = planKeys, forceAck = acks.toList().ifEmpty { null }
            )
            acks = mutableListOf()
        }
    }
}

/** The real transport: OkHttp with a timeout over the whole exchange and readable errors. */
class OkHttpTransport(timeoutMs: Long = 60_000, base: OkHttpClient = OkHttpClient()) : Transport {
    private val client = base.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build()
    private val jsonType = "application/json".toMediaType()

    override fun send(url: String, method: String, token: String, body: String?): String {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .method(method, body?.toRequestBody(jsonType))
            .build()
        val call = try {
            client.newCall(request).execute()
        } catch (e: InterruptedIOException) {
            throw SyncError(
                "Your computer took too long to answer. It may be busy or asleep; try again in a moment.",
                SyncErrorKind.UNREACHABLE
            )
        } catch (e: IOException) {
            throw SyncError(
                "Can't reach your computer. Check that it's on, the Learning Tracker is running, and both are on the same Wi-Fi.",
                SyncErrorKind.UNREACHABLE
            )
        } catch (e: IllegalArgumentException) {
            throw SyncError("That address isn't valid. Check it and try again.", SyncErrorKind.UNREACHABLE)
        }
        call.use { res ->
            if (res.code == 401) throw SyncError("Not paired: the token is wrong or was reset. Pair again.", SyncErrorKind.NOT_PAIRED)
            if (res.code == 403) throw SyncError("The computer refused the connection (403). Update the desktop app.", SyncErrorKind.SERVER)
            val text = try {
                res.body.string()
            } catch (e: IOException) {
                throw SyncError("The computer stopped answering partway through. Try again.", SyncErrorKind.UNREACHABLE)
            }
            if (!res.isSuccessful) {
                val message = runCatching {
                    (Protocol.json.parseToJsonElement(text) as kotlinx.serialization.json.JsonObject)["message"]
                        ?.let { (it as kotlinx.serialization.json.JsonPrimitive).content }
                }.getOrNull() ?: "${res.code} ${res.message}"
                throw SyncError(
                    "Sync failed on the computer: $message",
                    if (res.code ==
                        409
                    ) {
                        SyncErrorKind.PROTOCOL
                    } else {
                        SyncErrorKind.SERVER
                    }
                )
            }
            return text
        }
    }
}
