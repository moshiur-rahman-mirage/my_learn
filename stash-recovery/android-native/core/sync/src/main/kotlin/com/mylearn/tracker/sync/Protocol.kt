package com.mylearn.tracker.sync

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

/**
 * Wire types of POST /api/sync (docs/SYNC_PROTOCOL.md §2), ported from mobile/src/sync/protocol.ts;
 * they mirror the backend's sync/SyncDtos.
 *
 * Encoding follows what the TS client sent with JSON.stringify: fields that are `null` in the TS
 * (deviceName, epoch, a deleted row's data) are written as null; optional fields the TS left
 * `undefined` (planKeys, forcePlans, forceAck, more, keep) are left out when not set. Decoding accepts
 * the backend's explicit nulls for those and ignores fields this app does not know.
 */
object Protocol {
    const val PROTOCOL = 1

    @OptIn(ExperimentalSerializationApi::class)
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
        coerceInputValues = false
    }
}

/** Entity names on the wire (an unknown one from a newer peer is kept as text, as in the TS). */
object Entity {
    const val PLAN = "plan"
    const val ITEM = "item"
    const val NOTE = "note"
    const val LINK = "link"
    const val TIME_LOG = "timeLog"
    const val ITEM_TAG = "itemTag"
    const val REVIEW = "review"
    const val CONFIDENCE = "confidence"
    const val NOTE_READ = "noteRead"
    const val FLASHCARD = "flashcard"

    /** Upserts are applied in this order (parents first); deletes in reverse. */
    val ORDER = listOf(PLAN, ITEM, NOTE, LINK, TIME_LOG, ITEM_TAG, REVIEW, CONFIDENCE, NOTE_READ, FLASHCARD)
}

/** A row snapshot: field -> string | number | boolean | null (JsonNull is a JsonPrimitive). */
typealias Snapshot = Map<String, JsonPrimitive>

/** One changed row; [data] is null when [deleted]. */
@Serializable
data class Change(val entity: String, val key: String, val changedAt: String, val deleted: Boolean, val data: Snapshot?)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SyncRequest(
    val protocol: Int,
    val deviceId: String,
    val deviceName: String?,
    val epoch: String?,
    val since: Long,
    val clientNow: String,
    val changes: List<Change>,
    /** If set, only sync changes belonging to these plan UUIDs. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val planKeys: List<String>? = null,
    /** "Send this plan to the computer": whole-plan copies that replace the computer's (§8) */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val forcePlans: List<ForcedPlan>? = null,
    /** ids of plans the computer sent that this phone has applied */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val forceAck: List<String>? = null
)

/**
 * A whole plan sent with "Send this plan": the receiver makes its copy identical to it (every row
 * overwritten, rows missing from [changes] deleted), whatever the timestamps say.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ForcedPlan(
    val planKey: String,
    val planName: String,
    val requestedAt: String,
    val changes: List<Change>,
    /** a large copy travels in several requests: true on every piece but the last (rows written, nothing deleted) */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val more: Boolean? = null,
    /** on the last piece of a split copy: `entity:key` of every row of the whole copy, so the rest can be deleted */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val keep: List<String>? = null
) {
    /** The id a received plan is acknowledged by (backend SyncDtos.ForcedPlan.id). */
    val id: String get() = forcedId(planKey, requestedAt)
}

fun forcedId(planKey: String, requestedAt: String): String = "$planKey@$requestedAt"

@Serializable
data class Skipped(val entity: String, val key: String, val reason: String)

@Serializable
data class Conflict(val entity: String, val key: String, val resolution: String)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SyncResponse(
    val protocol: Int,
    val epoch: String,
    val reset: Boolean,
    val cursor: Long,
    val more: Boolean,
    val serverNow: String,
    val applied: Int,
    val skipped: List<Skipped>,
    val conflicts: List<Conflict>,
    val changes: List<Change>,
    /** plans the computer sent to this phone (only on the last page) */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val forcePlans: List<ForcedPlan>? = null
)

@Serializable
data class Ping(val app: String, val protocol: Int, val epoch: String)

/** `<itemKey>|<rest>` split at the FIRST bar (item keys are UUIDs; a tag name may contain a bar). */
fun splitKey(key: String): Pair<String, String> {
    val bar = key.indexOf('|')
    if (bar <= 0 || bar == key.length - 1) throw IllegalArgumentException("Not a composite key: $key")
    return key.substring(0, bar) to key.substring(bar + 1)
}
