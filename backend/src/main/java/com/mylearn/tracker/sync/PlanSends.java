package com.mylearn.tracker.sync;

import com.mylearn.tracker.common.exception.BusinessRuleException;
import com.mylearn.tracker.common.exception.NotFoundException;
import com.mylearn.tracker.common.persistence.InstantText;
import com.mylearn.tracker.common.persistence.Timestamps;
import com.mylearn.tracker.sync.SyncDtos.Change;
import com.mylearn.tracker.sync.SyncDtos.ForcedPlan;
import com.mylearn.tracker.sync.SyncDtos.PendingSend;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "Send this plan": a whole plan pushed to the other side, which then holds exactly that copy
 * (docs/SYNC_PROTOCOL.md §8).
 *
 * <p>Analogy: normal sync swaps logbook pages and lets the newest entry win, row by row. A send is
 * a photocopy of the whole chapter: the receiver tears out its own chapter and pastes the copy in.
 *
 * <p>The phone can't be reached from here (it calls us), so a desktop → phone send is queued in
 * {@code sync_force}, one row per paired phone, and travels with that phone's next sync until the
 * phone acknowledges it.
 */
@Component
public class PlanSends {

    private final JdbcTemplate jdbc;
    private final SyncSnapshots snapshots;

    PlanSends(JdbcTemplate jdbc, SyncSnapshots snapshots) {
        this.jdbc = jdbc;
        this.snapshots = snapshots;
    }

    // --- queue (desktop → phone) -------------------------------------------------------------

    /** Queues the plan for every phone that has synced with this computer. */
    @Transactional
    public List<PendingSend> send(long planId) {
        List<String> keys = jdbc.queryForList("SELECT external_id FROM learning_plan WHERE id = ?", String.class, planId);
        if (keys.isEmpty()) {
            throw new NotFoundException("Plan", planId);
        }
        List<String> devices = jdbc.queryForList("SELECT device_id FROM sync_device", String.class);
        if (devices.isEmpty()) {
            throw new BusinessRuleException("No phone has synced with this computer yet. Pair one in Settings → Phone sync, sync once, then send.");
        }
        String now = InstantText.format(Timestamps.now());
        for (String device : devices) {
            jdbc.update("""
                    INSERT INTO sync_force (plan_key, device_id, requested_at) VALUES (?, ?, ?)
                    ON CONFLICT (plan_key, device_id) DO UPDATE SET requested_at = excluded.requested_at""",
                    keys.getFirst(), device, now);
        }
        return pending().stream().filter(p -> p.planKey().equals(keys.getFirst())).toList();
    }

    @Transactional(readOnly = true)
    public List<PendingSend> pending() {
        return jdbc.query("""
                        SELECT f.plan_key, p.name AS plan_name, f.device_id, d.name AS device_name, f.requested_at
                        FROM sync_force f
                        LEFT JOIN learning_plan p ON p.external_id = f.plan_key
                        LEFT JOIN sync_device d ON d.device_id = f.device_id
                        ORDER BY f.requested_at DESC""",
                (rs, n) -> new PendingSend(rs.getString("plan_key"), rs.getString("plan_name"), rs.getString("device_id"),
                        rs.getString("device_name"), rs.getString("requested_at")));
    }

    @Transactional
    public void cancel(String planKey, String deviceId) {
        jdbc.update("DELETE FROM sync_force WHERE plan_key = ? AND device_id = ?", planKey, deviceId);
    }

    /** Plan keys queued for this phone. */
    Set<String> pendingKeys(String deviceId) {
        return new LinkedHashSet<>(jdbc.queryForList("SELECT plan_key FROM sync_force WHERE device_id = ?", String.class, deviceId));
    }

    /** The phone received these (ids {@code planKey@requestedAt}); a newer send of the same plan stays queued. */
    void acknowledge(String deviceId, List<String> ids) {
        if (ids == null) {
            return;
        }
        for (String id : ids) {
            int at = id == null ? -1 : id.lastIndexOf('@');
            if (at > 0) {
                jdbc.update("DELETE FROM sync_force WHERE plan_key = ? AND device_id = ? AND requested_at = ?",
                        id.substring(0, at), deviceId, id.substring(at + 1));
            }
        }
    }

    void drop(String deviceId, String planKey) {
        jdbc.update("DELETE FROM sync_force WHERE plan_key = ? AND device_id = ?", planKey, deviceId);
    }

    /** The queued sends for this phone as whole-plan copies; sends of plans deleted meanwhile are dropped. */
    List<ForcedPlan> outgoing(String deviceId, String changedAt) {
        List<ForcedPlan> out = new ArrayList<>();
        for (Map<String, Object> row : jdbc.queryForList("SELECT plan_key, requested_at FROM sync_force WHERE device_id = ? ORDER BY requested_at",
                deviceId)) {
            String planKey = (String) row.get("plan_key");
            List<String> names = jdbc.queryForList("SELECT name FROM learning_plan WHERE external_id = ?", String.class, planKey);
            if (names.isEmpty()) {
                drop(deviceId, planKey);
                continue;
            }
            out.add(new ForcedPlan(planKey, names.getFirst(), (String) row.get("requested_at"), snapshot(planKey, changedAt)));
        }
        return out;
    }

    // --- whole-plan rows ---------------------------------------------------------------------

    /** Every synced row of the plan, as changes (plan first, then items, notes, …). */
    List<Change> snapshot(String planKey, String changedAt) {
        List<Change> out = new ArrayList<>();
        for (String[] ek : rowKeys(planKey, true)) {
            Map<String, Object> data = snapshots.read(ek[0], ek[1]);
            if (data != null) {
                out.add(new Change(ek[0], ek[1], changedAt, false, data));
            }
        }
        return out;
    }

    /**
     * Deletes for the rows of the plan that the incoming copy doesn't have. Flashcards are left out:
     * they come and go with their notes.
     */
    List<Change> deletionsFor(String planKey, Set<String> keep, String changedAt) {
        List<Change> out = new ArrayList<>();
        for (String[] ek : rowKeys(planKey, false)) {
            if (!keep.contains(ek[0] + "\u0000" + ek[1])) {
                out.add(new Change(ek[0], ek[1], changedAt, true, null));
            }
        }
        return out;
    }

    private List<String[]> rowKeys(String planKey, boolean withFlashcards) {
        List<String[]> out = new ArrayList<>();
        List<Long> ids = jdbc.queryForList("SELECT id FROM learning_plan WHERE external_id = ?", Long.class, planKey);
        if (ids.isEmpty()) {
            return out;
        }
        long planId = ids.getFirst();
        out.add(new String[]{"plan", planKey});
        // items parents first, so a receiver that applies in order never waits for a parent
        add(out, "item", """
                WITH RECURSIVE t(id, depth) AS (
                    SELECT id, 0 FROM learning_item WHERE plan_id = ? AND parent_id IS NULL
                    UNION ALL SELECT i.id, t.depth + 1 FROM learning_item i JOIN t ON i.parent_id = t.id)
                SELECT i.external_id FROM t JOIN learning_item i ON i.id = t.id ORDER BY t.depth, i.display_order""", planId);
        add(out, "note", "SELECT i.external_id FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?", planId);
        add(out, "link", "SELECT l.external_id FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ?", planId);
        add(out, "timeLog", "SELECT t.external_id FROM time_log t JOIN learning_item i ON i.id = t.item_id WHERE i.plan_id = ?", planId);
        add(out, "itemTag", """
                SELECT i.external_id || '|' || lower(t.name) FROM item_tag it
                JOIN learning_item i ON i.id = it.item_id JOIN tag t ON t.id = it.tag_id WHERE i.plan_id = ?""", planId);
        add(out, "review", "SELECT i.external_id FROM item_review r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?", planId);
        add(out, "confidence", "SELECT i.external_id FROM item_confidence c JOIN learning_item i ON i.id = c.item_id WHERE i.plan_id = ?", planId);
        add(out, "noteRead", "SELECT i.external_id || '|' || r.read_on FROM note_read r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?", planId);
        if (withFlashcards) {
            add(out, "flashcard", "SELECT i.external_id || '|' || f.card_key FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE i.plan_id = ?",
                    planId);
        }
        return out;
    }

    private void add(List<String[]> out, String entity, String sql, long planId) {
        for (String key : jdbc.queryForList(sql, String.class, planId)) {
            if (key != null) {
                out.add(new String[]{entity, key});
            }
        }
    }
}
