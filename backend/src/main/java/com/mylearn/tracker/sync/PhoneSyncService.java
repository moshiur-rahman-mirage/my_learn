package com.mylearn.tracker.sync;

import com.mylearn.tracker.common.exception.BusinessRuleException;
import com.mylearn.tracker.common.exception.ConflictException;
import com.mylearn.tracker.common.persistence.InstantText;
import com.mylearn.tracker.common.persistence.Timestamps;
import com.mylearn.tracker.sync.SyncApplier.Run;
import com.mylearn.tracker.sync.SyncApplier.Winner;
import com.mylearn.tracker.sync.SyncDtos.Change;
import com.mylearn.tracker.sync.SyncDtos.Device;
import com.mylearn.tracker.sync.SyncDtos.ForcedPlan;
import com.mylearn.tracker.sync.SyncDtos.SyncRequest;
import com.mylearn.tracker.sync.SyncDtos.SyncResponse;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/**
 * Two-way sync with the phone app: applies the phone's changes, then returns this database's
 * changes since the phone's cursor (docs/SYNC_PROTOCOL.md §3). One transaction: a failure
 * applies nothing.
 */
@Service
public class PhoneSyncService {

    private static final Logger log = LoggerFactory.getLogger(PhoneSyncService.class);
    static final int PAGE_SIZE = 2000;
    static final int MAX_INCOMING = 50_000;
    /** Clock differences beyond this are treated as a wrong clock, not skew. */
    static final Duration MAX_SKEW = Duration.ofDays(2);

    private final JdbcTemplate jdbc;
    private final EntityManager em;
    private final SyncApplier applier;
    private final SyncSnapshots snapshots;
    private final PlanSends sends;

    public PhoneSyncService(JdbcTemplate jdbc, EntityManager em, SyncApplier applier, SyncSnapshots snapshots, PlanSends sends) {
        this.jdbc = jdbc;
        this.em = em;
        this.applier = applier;
        this.snapshots = snapshots;
        this.sends = sends;
    }

    @Transactional
    public SyncResponse sync(SyncRequest req) {
        if (req.protocol() == null || req.protocol() != SyncDtos.PROTOCOL) {
            throw new ConflictException("PROTOCOL_MISMATCH: this computer speaks sync protocol " + SyncDtos.PROTOCOL
                    + "; update the app that is older.");
        }
        if (req.deviceId() == null || req.deviceId().isBlank() || req.deviceId().length() > 100) {
            throw new BusinessRuleException("deviceId is required");
        }
        List<Change> incoming = req.changes() == null ? List.of() : req.changes();
        Set<String> planKeys = req.planKeys() == null ? null : new HashSet<>(req.planKeys());
        if (planKeys != null) {
            incoming = incoming.stream().filter(c -> belongsTo(c, planKeys, Set.of())).toList();
        }
        List<ForcedPlan> forcedIn = req.forcePlans() == null ? List.of() : req.forcePlans();
        int incomingCount = incoming.size() + forcedIn.stream().mapToInt(f -> f.changes() == null ? 0 : f.changes().size()).sum();
        if (incomingCount > MAX_INCOMING) {
            throw new BusinessRuleException("Too many changes in one sync (" + incomingCount + "); the limit is " + MAX_INCOMING);
        }

        // "Send this plan" (section 8). Acknowledged sends leave the queue; a plan the phone sends now
        // wins over one queued for it here. The phone's ordinary edits to a plan that is being
        // replaced (in either direction) are dropped: the whole-plan copy decides.
        sends.acknowledge(req.deviceId(), req.forceAck());
        forcedIn.forEach(f -> sends.drop(req.deviceId(), f.planKey()));
        Set<String> replaced = new HashSet<>(sends.pendingKeys(req.deviceId()));
        forcedIn.forEach(f -> replaced.add(f.planKey()));
        if (!replaced.isEmpty()) {
            Set<String> newItems = new HashSet<>();
            forcedIn.forEach(f -> newItems.addAll(itemKeysOf(f)));
            incoming = incoming.stream().filter(c -> !belongsTo(c, replaced, newItems)).toList();
        }
        em.flush();
        em.clear(); // we write with JDBC; nothing cached may go stale

        Instant now = Timestamps.now();
        String epoch = epoch();
        boolean reset = req.epoch() != null && !req.epoch().equals(epoch);
        long since = reset || req.since() == null ? 0 : Math.max(0, req.since());

        long before = maxSeq();
        Run run = new Run(since, skew(req.clientNow(), now), req.deviceId(), req.deviceName());
        applier.apply(incoming, run);
        for (ForcedPlan f : forcedIn) {
            applyForced(f, run, now);
        }

        // what the phone sent is not echoed back to it ...
        jdbc.update("UPDATE sync_change SET origin = ? WHERE seq > ?", req.deviceId(), before);
        // ... and a row it won keeps the phone's time, so a later edit here is still compared fairly
        for (Winner w : run.winners) {
            jdbc.update("UPDATE sync_change SET changed_at = ? WHERE entity = ? AND key = ? AND origin = ?",
                    w.changedAt(), w.entity(), w.key(), req.deviceId());
        }
        // merged notes and repairs (renumbering, cleared completions) are new changes the phone must pull
        for (String key : run.mergedNotes) {
            jdbc.update("UPDATE sync_change SET origin = NULL WHERE entity = 'note' AND key = ?", key);
        }
        applier.repair(run);

        jdbc.update("""
                        INSERT INTO sync_device (device_id, name, last_sync_at) VALUES (?, ?, ?)
                        ON CONFLICT (device_id) DO UPDATE SET name = excluded.name, last_sync_at = excluded.last_sync_at""",
                req.deviceId(), req.deviceName(), InstantText.format(now));

        // After a reset the phone wipes its data, so "already came from this phone" no longer holds:
        // send everything, including what it pushed in this very request.
        Page page = pull(since, reset ? null : req.deviceId(), planKeys);
        // queued sends ride on the last page, so the phone applies them after the ordinary changes
        List<ForcedPlan> forcedOut = page.more ? List.of() : sends.outgoing(req.deviceId(), InstantText.format(now));
        if (!forcedIn.isEmpty() || !forcedOut.isEmpty()) {
            log.info("Sync with {}: plan(s) received {}, sent {}", deviceLabel(req),
                    forcedIn.stream().map(ForcedPlan::planName).toList(), forcedOut.stream().map(ForcedPlan::planName).toList());
        }
        if (!incoming.isEmpty() || !run.skipped.isEmpty()) {
            log.info("Sync with {}: applied {}, skipped {}, conflicts {}, sending {}{}", deviceLabel(req), run.applied,
                    run.skipped.size(), run.conflicts.size(), page.changes.size(), page.more ? " (more pages)" : "");
        }
        return new SyncResponse(SyncDtos.PROTOCOL, epoch, reset, page.cursor, page.more, InstantText.format(now),
                run.applied, run.skipped, run.conflicts, page.changes, forcedOut);
    }

    private record Page(List<Change> changes, long cursor, boolean more) {
    }

    /**
     * Makes this computer's copy of the plan identical to the phone's: every row of the copy is
     * written whatever the timestamps say, and rows the copy lacks are deleted.
     */
    private void applyForced(ForcedPlan f, Run run, Instant now) {
        if (f.planKey() == null || f.changes() == null) {
            return;
        }
        Set<String> items = itemKeysOf(f);
        List<Change> rows = new ArrayList<>(f.changes().stream()
                .filter(c -> !c.deleted() && belongsTo(c, Set.of(f.planKey()), items)).toList());
        boolean more = Boolean.TRUE.equals(f.more());
        List<String> kept = f.keep() == null ? List.of() : f.keep();
        boolean planPresent = rows.stream().anyMatch(c -> "plan".equals(c.entity()) && f.planKey().equals(c.key()))
                || kept.contains("plan:" + f.planKey());
        if (!more && !planPresent) {
            run.skipped.add(new SyncDtos.Skipped("plan", f.planKey(), "INVALID"));
            return; // a copy without its plan row would wipe the plan
        }
        Set<String> keep = new HashSet<>();
        rows.forEach(c -> keep.add(c.entity() + "\u0000" + c.key()));
        for (String k : kept) {
            int colon = k.indexOf(':');
            if (colon > 0) {
                keep.add(k.substring(0, colon) + "\u0000" + k.substring(colon + 1));
            }
        }
        String at = InstantText.format(now);
        if (!more) {
            rows.addAll(sends.deletionsFor(f.planKey(), keep, at));
        }
        Run forced = new Run(run.since, 0, run.deviceId, run.deviceName);
        forced.force = true;
        applier.apply(rows.stream().map(c -> new Change(c.entity(), c.key(), at, c.deleted(), c.data())).toList(), forced);
        run.applied += forced.applied;
        run.skipped.addAll(forced.skipped);
        run.touchedParents.addAll(forced.touchedParents);
    }

    /** Item keys of a whole-plan copy (they may not exist here yet). */
    private static Set<String> itemKeysOf(ForcedPlan f) {
        Set<String> keys = new HashSet<>();
        if (f.changes() != null && f.planKey() != null) {
            f.changes().stream()
                    .filter(c -> "item".equals(c.entity()) && c.data() != null && f.planKey().equals(c.data().get("planKey")))
                    .forEach(c -> keys.add(c.key()));
        }
        return keys;
    }

    /**
     * Whether an incoming change concerns one of the plans: by its plan key, or by its item, which
     * is either one of {@code knownItems} or an item that belongs to the plan here.
     */
    private boolean belongsTo(Change c, Set<String> planKeys, Set<String> knownItems) {
        String entity = c.entity();
        if (entity == null || c.key() == null) {
            return false;
        }
        if ("plan".equals(entity)) {
            return planKeys.contains(c.key());
        }
        Map<String, Object> data = c.data();
        if ("item".equals(entity) && data != null && data.get("planKey") instanceof String planKey) {
            return planKeys.contains(planKey);
        }
        String itemKey = switch (entity) {
            case "item", "note", "review", "confidence" -> c.key();
            case "itemTag", "flashcard", "noteRead" -> c.key().contains("|") ? c.key().substring(0, c.key().indexOf('|')) : null;
            case "link", "timeLog" -> data != null && data.get("itemKey") instanceof String k ? k : itemOfRow(entity, c.key());
            default -> null;
        };
        if (itemKey == null) {
            return false;
        }
        if (knownItems.contains(itemKey)) {
            return true;
        }
        String planKey = planKeyForItem(itemKey);
        return planKey != null && planKeys.contains(planKey);
    }

    private String itemOfRow(String entity, String key) {
        String table = "link".equals(entity) ? "item_link" : "time_log";
        List<String> found = jdbc.queryForList("SELECT i.external_id FROM " + table
                + " x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?", String.class, key);
        return found.isEmpty() ? null : found.getFirst();
    }

    private boolean changeBelongsToPlan(String entity, String key, Set<String> planKeys) {
        if ("plan".equals(entity)) return planKeys.contains(key);
        String itemKey = key;
        if ("itemTag".equals(entity) || "flashcard".equals(entity) || "noteRead".equals(entity)) {
            itemKey = key.contains("|") ? key.substring(0, key.indexOf('|')) : null;
        } else if ("link".equals(entity)) {
            List<String> found = jdbc.queryForList("""
                    SELECT i.external_id FROM item_link x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?""",
                    String.class, key);
            itemKey = found.isEmpty() ? null : found.getFirst();
        } else if ("timeLog".equals(entity)) {
            List<String> found = jdbc.queryForList("""
                    SELECT i.external_id FROM time_log x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?""",
                    String.class, key);
            itemKey = found.isEmpty() ? null : found.getFirst();
        } else if ("review".equals(entity) || "confidence".equals(entity) || "note".equals(entity)) {
            itemKey = key;
        }
        if (itemKey == null) return false;
        String planKey = planKeyForItem(itemKey);
        return planKey != null && planKeys.contains(planKey);
    }

    private String planKeyForItem(String itemKey) {
        List<String> found = jdbc.queryForList("""
                SELECT p.external_id FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id
                WHERE i.external_id = ?""", String.class, itemKey);
        return found.isEmpty() ? null : found.getFirst();
    }

    /** @param excludeOrigin skip lines that came from this device (null = send everything) */
    private Page pull(long since, String excludeOrigin, Set<String> planKeys) {
        List<Map<String, Object>> lines = jdbc.queryForList("""
                SELECT seq, entity, key, changed_at, deleted FROM sync_change
                WHERE seq > ? AND (? IS NULL OR origin IS NULL OR origin <> ?)
                ORDER BY seq LIMIT ?""", since, excludeOrigin, excludeOrigin, PAGE_SIZE + 1);
        boolean more = lines.size() > PAGE_SIZE;
        if (more) {
            lines = lines.subList(0, PAGE_SIZE);
        }
        List<Change> changes = new ArrayList<>(lines.size());
        for (Map<String, Object> line : lines) {
            String entity = (String) line.get("entity");
            String key = (String) line.get("key");
            if (planKeys != null && !changeBelongsToPlan(entity, key, planKeys)) continue;
            String changedAt = (String) line.get("changed_at");
            Map<String, Object> data = ((Number) line.get("deleted")).intValue() == 1 ? null : snapshots.read(entity, key);
            changes.add(new Change(entity, key, changedAt, data == null, data));
        }
        long cursor = more ? ((Number) lines.getLast().get("seq")).longValue() : Math.max(since, maxSeq());
        return new Page(changes, cursor, more);
    }

    /** Server time minus phone time, so phone timestamps compare in this computer's clock. */
    private static long skew(String clientNow, Instant now) {
        if (clientNow == null) {
            return 0;
        }
        try {
            Duration d = Duration.between(Instant.parse(clientNow), now);
            if (d.abs().compareTo(MAX_SKEW) > 0) {
                throw new BusinessRuleException("The phone's clock is more than 2 days off; fix its date and time, then sync again.");
            }
            return d.toMillis();
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException("clientNow is not a timestamp: " + clientNow);
        }
    }

    public String epoch() {
        return jdbc.queryForObject("SELECT value FROM app_meta WHERE key = 'sync_epoch'", String.class);
    }

    private long maxSeq() {
        Long seq = jdbc.queryForObject("SELECT COALESCE(MAX(seq), 0) FROM sync_change", Long.class);
        return seq == null ? 0 : seq;
    }

    @Transactional(readOnly = true)
    public List<Device> devices() {
        return jdbc.query("SELECT device_id, name, last_sync_at FROM sync_device ORDER BY last_sync_at DESC",
                (rs, n) -> new Device(rs.getString("device_id"), rs.getString("name"), rs.getString("last_sync_at")));
    }

    private static String deviceLabel(SyncRequest req) {
        return req.deviceName() == null ? req.deviceId() : req.deviceName();
    }
}
