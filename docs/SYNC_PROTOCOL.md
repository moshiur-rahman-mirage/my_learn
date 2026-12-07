# Phone ⇄ desktop sync protocol (v1)

Two-way sync between the Android app (`mobile/`) and the desktop server (`backend/`).
Both sides hold a full SQLite database with the **same schema** (migrations V1–V10).
The phone works fully offline. When it reaches the desktop over Wi-Fi it calls one endpoint, which pushes its own changes and pulls the desktop's.

> Analogy: each side keeps a **logbook** (`sync_change`) with one line per row it has touched. Each line records
> *what* changed and *when*. Syncing means swapping the logbook pages written since the last swap. If both sides
> wrote about the same row, the later entry wins. A note is never thrown away, though: the losing text is
> appended to the winning note.

## 1. Schema additions: `V7__sync.sql` (identical on both sides)

### 1.1 Stable cross-device keys
Database `id`s differ per device, so rows are matched by keys that never change:

| Entity (`entity`) | Table | `key` |
|---|---|---|
| `plan` | learning_plan | `learning_plan.external_id` **(new column, UUID)** |
| `item` | learning_item | `learning_item.external_id` (exists) |
| `note` | item_note | the item's external_id |
| `link` | item_link | `item_link.external_id` **(new column, UUID)** |
| `timeLog` | time_log | `time_log.external_id` **(new column, UUID)** |
| `itemTag` | item_tag (+ tag) | `<itemExtId>\|<lower(tagName)>` |
| `review` | item_review | the item's external_id |
| `confidence` | item_confidence | the item's external_id |
| `flashcard` | flashcard | `<itemExtId>\|<card_key>`; **schedule only** (`stage`, `due_on`, `last_reviewed_at`) |
| `noteRead` | note_read (V9) | `<itemExtId>\|<read_on>`: a note read to the end on that local day; rows are only inserted (and go with their item) |

**Not synced** (each side derives them locally from synced data): `search_index`, `note_ref`, `tag` rows
(created on demand, orphans removed), flashcard rows themselves and their question/answer/position
(re-derived from notes), `import_batch`, `app_meta`, `flyway_schema_history`.

**The new `external_id` columns** are added with `ALTER TABLE … ADD COLUMN` and filled for existing rows with SQL-generated
UUIDs. A unique index is added after that. Application code does **not** need to set them: an `AFTER INSERT … WHEN NEW.external_id IS NULL`
trigger fills them, so JPA inserts, JDBC inserts, imports and plan restores are all covered unchanged.

### 1.2 Change log
```sql
CREATE TABLE sync_change (
  seq        INTEGER PRIMARY KEY AUTOINCREMENT,  -- monotonically increasing cursor
  entity     TEXT NOT NULL,
  key        TEXT NOT NULL,
  changed_at TEXT NOT NULL,      -- ISO-8601 UTC, ms precision ("2026-11-25T10:00:00.123Z")
  deleted    INTEGER NOT NULL DEFAULT 0,
  origin     TEXT,               -- NULL = changed locally; otherwise who it came from (deviceId / 'server')
  UNIQUE (entity, key)
);
CREATE TABLE sync_device (       -- server only uses it; harmless on the phone
  device_id    TEXT PRIMARY KEY,
  name         TEXT,
  last_sync_at TEXT NOT NULL
);
```
- **Triggers** on every synced table run `INSERT OR REPLACE INTO sync_change (entity, key, changed_at, deleted)`.
  REPLACE drops the old line, so there is **one line per row, carrying the newest `seq`**. Deletes leave a line with
  `deleted = 1`, which serves as the tombstone.
- Child rows deleted by an item cascade compute their key from the (already deleted) item and get NULL. Those
  triggers insert nothing (`WHERE key IS NOT NULL`), because the item's own tombstone carries the cascade.
- `flashcard`: only `AFTER UPDATE OF stage, due_on, last_reviewed_at`. Inserts and deletes come from notes and are derived locally.
- `INSERT OR REPLACE` into `item_review`/`item_confidence` fires only the INSERT trigger (`recursive_triggers` is off), which is what we want.
- The migration **seeds** `sync_change` with one line for every existing row, so the first full pull carries everything.
- `app_meta('sync_epoch')` holds a random UUID. It is created by V7 and **regenerated after every database restore** on the
  desktop (`RestoreService`). A different epoch tells the phone that the server's history was replaced.

## 2. Endpoint

`POST /api/sync`, with headers `Authorization: Bearer <pairing token>` and `Content-Type: application/json`

### Request
```jsonc
{
  "protocol": 1,
  "deviceId": "6f1c…",                 // UUID chosen by the phone at install
  "deviceName": "Pixel 8",
  "epoch": "a2b9…",                    // last epoch the phone saw; null on first sync
  "since": 1234,                       // server cursor from the last response; 0 on first sync
  "clientNow": "2026-11-25T10:00:00.000Z",
  "changes": [ Change, … ]             // phone's local lines with origin IS NULL and seq > lastPushedSeq
}
```

### Change
```jsonc
{
  "entity": "item",
  "key": "0b6e…",
  "changedAt": "2026-11-25T09:58:12.345Z",
  "deleted": false,
  "data": { … }                        // row snapshot (below); null when deleted
}
```

### Row snapshots (`data`): all references use external keys
| entity | fields |
|---|---|
| plan | `name, description, status, targetDate, tag (optional), createdAt, updatedAt` |
| item | `planKey, parentKey (null = root), type, name, description, priority, completed, completedAt, displayOrder, createdAt, updatedAt` |
| note | `itemKey, content, format ('HTML'\|'MARKDOWN'), updatedAt` |
| link | `itemKey, url, title, displayOrder, createdAt` |
| timeLog | `itemKey, minutes, loggedAt` |
| itemTag | `itemKey, tagName` |
| review | `itemKey, stage, dueOn, lastReviewedAt` |
| confidence | `itemKey, level, ratedAt` |
| flashcard | `itemKey, cardKey, stage, dueOn, lastReviewedAt` |
| noteRead | `itemKey, readOn, readAt` |

**Plan `tag` (migration `V10__plan_tag.sql`, adds nullable `learning_plan.tag`).** One of `CS, MATH, SCIENCE, FINANCE, BUSINESS, LANGUAGE, HUMANITIES, OTHER`
or `null`. It is an optional field of the plan snapshot, so the protocol number stays 1. Receivers normalise it to upper case and treat an unknown value as `null`
(the change is still applied). An **absent** `tag` field (older peer) never clears an existing tag; only an explicit `null` or value overwrites it. Older peers ignore the field.

### Response
```jsonc
{
  "protocol": 1,
  "epoch": "a2b9…",
  "reset": false,                      // true: epoch changed. The phone must wipe its data and rebuild from these pages
  "cursor": 1301,                      // pass as `since` next time
  "more": false,                       // true: call again with since=cursor and changes=[]
  "serverNow": "2026-11-25T10:00:00.120Z",
  "applied": 12,
  "skipped": [ { "entity": "item", "key": "…", "reason": "PARENT_DELETED" } ],
  "conflicts": [ { "entity": "note", "key": "…", "resolution": "MERGED" } ],
  "changes": [ Change, … ]             // server lines with seq > since, origin <> deviceId, ordered by seq, max 2000
}
```
Errors: `401` bad or missing token · `409 PROTOCOL_MISMATCH` · `413` too large. A 4xx/5xx means **nothing** was applied (one transaction).

## 3. Server algorithm (one transaction)

1. Check the token and protocol. Upsert `sync_device`. Compute `skew = serverNow − clientNow`. Every incoming `changedAt` is
   shifted by `skew`, so both clocks are compared in server time.
2. `reset = (request.epoch != null && request.epoch != serverEpoch)`. On reset, `since` is treated as 0.
3. `before = max(seq)`. Apply the incoming changes in **entity order**: plan → item → note → link → timeLog → itemTag →
   review → confidence → noteRead → flashcard. Items are applied parents first, in repeated passes over the batch.
   For each change, take the local line `L = sync_change(entity, key)`:
   - `L` exists and `L.changed_at > shifted changedAt` → **the local row wins**. Skip the change, except for notes (step 4).
   - otherwise → **the incoming change wins**. Upsert or delete the row with plain JDBC, mapping keys to ids. Item updates do `version = version + 1`.
4. **Note conflict.** Both sides edited the note since the last sync: `L.seq > since`, `L.origin <> deviceId` and the contents differ.
   The winner by time keeps its content, and the loser's text is appended below a marker
   (`\n\n---\n**Conflicting copy from <device> (<time>)**\n\n…` for Markdown, `<hr><p><strong>…</strong></p>…` for HTML).
   The merged note is a new local change, so the phone pulls it back.
5. Integrity fixes after applying: renumber siblings `0..n-1` (by `display_order`, then `updated_at`) for every
   touched parent. A TOPIC that now has children loses its completion and review. A plan name that collides with another plan
   gets a ` (2)` suffix. Any note that was applied or merged has its derived data rebuilt: `SearchIndexer.indexNote`,
   `FlashcardService.syncFromNote`, then `NoteLinks.update`.
   Flashcard schedules are applied **after** their notes, so the card rows exist. Missing cards → `skipped: CARD_NOT_FOUND`.
6. Every line with `seq > before` gets `origin = deviceId`, so it is not echoed back. Lines of rows that the incoming change won get
   `changed_at = shifted changedAt`.
7. Pull: `SELECT … FROM sync_change WHERE seq > since AND (origin IS NULL OR origin <> deviceId) ORDER BY seq LIMIT 2001`,
   joining each line to its current row to build the snapshot. Set `more` if there are 2001 lines.
   Lines whose row has disappeared are sent as `deleted`.

Skip reasons: `PARENT_DELETED`, `PLAN_DELETED`, `ITEM_DELETED`, `CARD_NOT_FOUND`, `CYCLE` (a move under its own
descendant, e.g. both sides moved two items into each other), `INVALID`.

Ties: when both timestamps are equal, the incoming change wins. Implementation: `backend/.../sync/` (`PhoneSyncService`, `SyncApplier`, `SyncSnapshots`).

## 4. Phone algorithm

```
pushedUpTo = max(local seq)                         // snapshot before sending
send changes = lines with origin IS NULL AND seq > lastPushedSeq
for each response page (first page carries the push; later pages: since=cursor, changes=[]):
  BEGIN
    if reset and first page: delete all synced rows (plans cascade everything; tags, sync_change)
    apply changes in entity order:
       skip a change whose local line has origin IS NULL AND seq > pushedUpTo   // edited during the request; pushed next time
    the same integrity fixes and derived-data rebuild as the server (shared rules, ported to TS)
    mark lines with seq > beforeApply as origin = 'server'
  COMMIT
lastPushedSeq = pushedUpTo; since = cursor; epoch = response.epoch   (saved in app_meta after the last page)
```
A failure on any page leaves `since` and `epoch` unsaved. The next sync repeats safely, because applying the same snapshot twice is a no-op.

**Reset (desktop database restored).** Local unpushed changes are pushed first, in the same request, and merged by the server
with `since = 0`. Then the phone rebuilds from the server's full history.

## 5. Pairing and network safety

- **Token.** The desktop creates a random 32-byte token (base64url) on first use and keeps it in `settings.properties`, which survives
  database restores. Settings → *Phone sync* shows the server address(es), the token and a QR code of
  `{"url":"http://192.168.1.20:38427","token":"…"}`, and lets you **reset** the token, which unpairs every device.
- **Remote access filter.** A request from a non-loopback address may only call `POST /api/sync` and `GET /api/sync/ping`,
  and only with a valid token. Anything else from the LAN gets `403`.
  Docker (requests arrive through nginx) sets `app.remote-access=all` to keep its current behaviour.
- **Binding.** Sync needs the server to listen on the LAN. The installed Windows app's profile (`application-desktop.yml`)
  used to bind `127.0.0.1`; it now binds `0.0.0.0`, and the filter above keeps everything except sync this-PC-only.
  `install-autostart.ps1` binds `127.0.0.1` unless `-AllowPhoneSync` is given. Windows Firewall asks once: allow private networks.
- `GET /api/sync/ping` (token required) → `{ "app": "learning-tracker", "protocol": 1, "epoch": "…" }`, used by the pairing screen.

## 6. Shared rules that must match byte-for-byte (parity tests)

- **Flashcard `card_key`** = first 12 bytes of SHA-256(`lower(question)` with whitespace collapsed and stripped), as 24 hex chars.
  Java's `\s` and `strip()` are ASCII/`Character.isWhitespace` based, so the TS port must not use JS's Unicode `\s`.
  A fixture file `backend/src/test/resources/sync/flashcard-fixtures.json` of note → keys is generated from Java and
  checked by the mobile unit tests.
- **`HtmlText.toLines`** (HTML notes → lines) and **`wikiKey`** (`trim`, collapse spaces, lower case).
- **Timestamps**: `YYYY-MM-DDTHH:mm:ss.SSSZ` UTC everywhere. Dates (`due_on`, `target_date`) are local `YYYY-MM-DD`.

## 7. Known limits (v1)

- Tombstones are never pruned (small rows). A future version may prune lines older than the oldest device's last sync.
- An item edited on the phone whose parent was deleted on the desktop is skipped and reported, not resurrected.
- Moving an item between plans isn't supported by the app, so it isn't handled by sync.

## 8. "Send this plan" (whole-plan replace)

Normal sync merges row by row (newest wins). **Send** is for "make the other side's copy of this plan exactly mine":
every row of the plan is overwritten whatever the timestamps say, and rows the receiver has but the copy lacks are deleted
(flashcard rows excepted: they follow their notes). Notes are not merged.

> Analogy: normal sync swaps logbook pages; a send is a photocopy of the whole chapter. The receiver tears out its own
> chapter and pastes the copy in.

```jsonc
// ForcedPlan: in the request (phone → desktop) and in the response (desktop → phone)
{ "planKey": "…", "planName": "…", "requestedAt": "2026-11-30T08:00:00.000Z",
  "changes": [ Change, … ] }        // plan row first, items parents first, then notes, links, time logs, tags,
                                    // reviews, confidence, flashcard schedules. Must contain the plan row, or it is refused (INVALID).
```
Request gains `forcePlans: ForcedPlan[]` and `forceAck: string[]`; response gains `forcePlans: ForcedPlan[]`.
A ForcedPlan's id is `planKey@requestedAt`.

**Desktop → phone.** The phone can't be called, so the desktop queues the send: `POST /api/sync/send/{planId}` adds one
`sync_force(plan_key, device_id, requested_at)` row (migration V8) per device in `sync_device`. `GET /api/sync/send` lists the queue,
`DELETE /api/sync/send/{planKey}/{deviceId}` cancels one (these three are this-computer-only). On the phone's next sync:
1. While a send is queued for that phone, the phone's ordinary changes to that plan are dropped (the copy decides).
2. The copy rides on the **last page** only, so the phone applies it after the ordinary changes (`force`: also over rows edited during the sync),
   deletes local rows the copy lacks, and marks the resulting lines `origin = 'server'`.
3. The phone sends one more short request with `forceAck: [id]`; the server deletes the queue row. Until acknowledged the copy is re-sent;
   the phone remembers applied ids (`app_meta.sync_force_applied`) and only acknowledges a repeat. A send of a deleted plan is dropped.

**Phone → desktop.** Plan menu → *Send to computer* stores the plan key in `app_meta.sync_force_send` and syncs. The first request carries the
copy in `forcePlans`; the server drops the phone's ordinary changes to that plan and any send queued for it on this phone, applies the copy
with `force` (inside the same transaction), and marks those lines `origin = deviceId`, so nothing is echoed back. The phone clears the
request after a successful first page; a failed sync keeps it for the next one.

**Batched pushes.** The phone never sends everything in one request (500 rows each, so a request stays well inside its 60 s timeout).
Ordinary changes are ordered parents-first (plans, items parent-first, other entities; deletes last), because the server only orders rows
within one request. All requests but the last are push-only: the phone ignores their answers and keeps its cursor, so the last request does the
pulling and a reset is still noticed. Nothing is marked sent until the last request succeeds; a failure part-way resends everything, which is harmless.

A plan copy over 500 rows is split into pieces sent in order, each in its own request. `ForcedPlan` gains two optional fields:
`more: true` on every piece but the last (rows are written, **nothing is deleted**), and `keep: ["entity:key", …]` on the last piece, listing
every row of the whole copy. The last piece deletes the plan's rows that are not in `keep` plus its own rows, and its plan-row check accepts
`plan:<planKey>` in `keep`. A copy that fits one request is sent whole, without either field, so older servers keep working.

