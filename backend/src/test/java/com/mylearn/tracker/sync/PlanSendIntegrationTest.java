package com.mylearn.tracker.sync;

import com.mylearn.tracker.common.persistence.InstantText;
import com.mylearn.tracker.item.ItemService;
import com.mylearn.tracker.item.ItemType;
import com.mylearn.tracker.item.dto.CreateItemRequest;
import com.mylearn.tracker.note.NoteFormat;
import com.mylearn.tracker.note.NoteService;
import com.mylearn.tracker.plan.PlanService;
import com.mylearn.tracker.plan.dto.CreatePlanRequest;
import com.mylearn.tracker.support.IntegrationTest;
import com.mylearn.tracker.sync.SyncDtos.Change;
import com.mylearn.tracker.sync.SyncDtos.ForcedPlan;
import com.mylearn.tracker.sync.SyncDtos.SyncRequest;
import com.mylearn.tracker.sync.SyncDtos.SyncResponse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** "Send this plan" in both directions (docs/SYNC_PROTOCOL.md §8), with this test playing the phone. */
@AutoConfigureMockMvc
class PlanSendIntegrationTest extends IntegrationTest {

    static final String DEVICE = "phone-1";

    @Autowired PhoneSyncService sync;
    @Autowired PlanSends sends;
    @Autowired PlanService plans;
    @Autowired ItemService items;
    @Autowired NoteService notes;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired MockMvc mvc;

    Long planId;
    Long topicId;
    Long extraId;
    String planKey;
    String moduleKey;
    String topicKey;
    String extraKey;

    @BeforeEach
    void setUp() {
        planId = plans.create(new CreatePlanRequest("Desk plan", null)).id();
        Long moduleId = items.create(planId, new CreateItemRequest("Module", ItemType.MODULE, null, null, null, null)).id();
        topicId = items.create(planId, new CreateItemRequest("Heap", ItemType.TOPIC, moduleId, null, null, null)).id();
        extraId = items.create(planId, new CreateItemRequest("Extra", ItemType.TOPIC, moduleId, null, null, null)).id();
        notes.save(topicId, "Q: What is a heap?\nA: A tree.", NoteFormat.MARKDOWN);
        em.flush();
        planKey = key("learning_plan", planId);
        moduleKey = key("learning_item", moduleId);
        topicKey = key("learning_item", topicId);
        extraKey = key("learning_item", extraId);
    }

    // --- desktop → phone ---------------------------------------------------------------------------

    @Test
    void sendingQueuesThePlanForEveryPairedPhone() throws Exception {
        mvc.perform(post("/api/sync/send/" + planId)).andExpect(status().isUnprocessableEntity()); // no phone yet
        sync(0, List.of(), null, null);
        sync.sync(new SyncRequest(1, "phone-2", "Tablet", sync.epoch(), 0L, now(), List.of()));

        mvc.perform(post("/api/sync/send/" + planId)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/sync/send")).andExpect(status().isOk()).andExpect(jsonPath("$[0].planName").value("Desk plan"));
        mvc.perform(delete("/api/sync/send/" + planKey + "/phone-2")).andExpect(status().isOk());
        assertThat(sends.pending()).extracting(SyncDtos.PendingSend::deviceId).containsExactly(DEVICE);
    }

    @Test
    void aQueuedPlanTravelsUntilAcknowledgedAndOverridesThePhonesEdits() {
        long cursor = sync(0, List.of(), null, null).cursor();
        sends.send(planId);

        // the phone renamed a topic meanwhile: dropped, the desktop's copy decides
        Change phoneEdit = item(topicKey, planKey, moduleKey, "TOPIC", "Phone name", 0, Instant.now().plusSeconds(5));
        SyncResponse r = sync(cursor, List.of(phoneEdit), null, null);
        assertThat(nameOf(topicId)).isEqualTo("Heap");
        assertThat(r.forcePlans()).hasSize(1);
        ForcedPlan sent = r.forcePlans().getFirst();
        assertThat(sent.planName()).isEqualTo("Desk plan");
        assertThat(sent.changes()).extracting(Change::entity).contains("plan", "item", "note", "flashcard");
        assertThat(sent.changes().stream().filter(c -> c.entity().equals("item")).map(Change::key))
                .containsExactly(moduleKey, topicKey, extraKey); // parents first

        // not acknowledged yet: sent again
        assertThat(sync(r.cursor(), List.of(), null, null).forcePlans()).hasSize(1);
        // acknowledged: gone
        SyncResponse acked = sync(r.cursor(), List.of(), null, List.of(sent.id()));
        assertThat(acked.forcePlans()).isEmpty();
        assertThat(sends.pending()).isEmpty();
    }

    @Test
    void aSendOfADeletedPlanIsDropped() {
        sync(0, List.of(), null, null);
        sends.send(planId);
        plans.delete(planId);
        em.flush();
        assertThat(sync(0, List.of(), null, null).forcePlans()).isEmpty();
        assertThat(sends.pending()).isEmpty();
    }

    // --- phone → desktop ---------------------------------------------------------------------------

    @Test
    void aPlanSentFromThePhoneReplacesTheDesktopCopy() {
        long cursor = sync(0, List.of(), null, null).cursor();
        // the desktop edited the topic AFTER the phone's copy was taken: the copy still wins
        Instant old = Instant.now().minusSeconds(3600);
        List<Change> copy = new ArrayList<>();
        copy.add(new Change("plan", planKey, iso(old), false, Map.of("name", "Phone plan", "status", "ACTIVE")));
        copy.add(item(moduleKey, planKey, null, "MODULE", "Module", 0, old));
        copy.add(item(topicKey, planKey, moduleKey, "TOPIC", "Heap (phone)", 0, old));
        copy.add(item("11111111-2222-4333-8444-555555555555", planKey, moduleKey, "TOPIC", "New on phone", 1, old));
        Map<String, Object> note = new HashMap<>();
        note.put("itemKey", topicKey);
        note.put("content", "Phone note");
        note.put("format", "MARKDOWN");
        copy.add(new Change("note", topicKey, iso(old), false, note));
        // "Extra" is missing from the copy: deleted here

        SyncResponse r = sync(cursor, List.of(), List.of(new ForcedPlan(planKey, "Phone plan", now(), copy)), null);

        assertThat(r.skipped()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT name FROM learning_plan WHERE id = ?", String.class, planId)).isEqualTo("Phone plan");
        assertThat(nameOf(topicId)).isEqualTo("Heap (phone)");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE id = ?", Integer.class, extraId)).isZero();
        assertThat(jdbc.queryForObject("SELECT content FROM item_note WHERE item_id = ?", String.class, topicId)).isEqualTo("Phone note");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM flashcard WHERE item_id = ?", Integer.class, topicId)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE plan_id = ?", Integer.class, planId)).isEqualTo(3);
        // nothing of it is echoed back to the phone that sent it
        assertThat(r.changes()).noneMatch(c -> c.key().equals(topicKey) || c.key().equals(planKey));
    }

    @Test
    void aLargeCopyMayArriveInPiecesAndOnlyTheLastOneDeletes() {
        long cursor = sync(0, List.of(), null, null).cursor();
        Instant old = Instant.now().minusSeconds(3600);
        String newKey = "11111111-2222-4333-8444-555555555555";
        Map<String, Object> note = new HashMap<>();
        note.put("itemKey", topicKey);
        note.put("content", "Phone note");
        note.put("format", "MARKDOWN");
        String at = now();

        // piece 1: the plan and its first rows; "more follows", so nothing may be deleted yet
        List<Change> first = List.of(
                new Change("plan", planKey, iso(old), false, Map.of("name", "Phone plan", "status", "ACTIVE")),
                item(moduleKey, planKey, null, "MODULE", "Module", 0, old),
                item(topicKey, planKey, moduleKey, "TOPIC", "Heap (phone)", 0, old));
        SyncResponse one = sync(cursor, List.of(), List.of(new ForcedPlan(planKey, "Phone plan", at, first, true, null)), null);
        assertThat(one.skipped()).isEmpty();
        assertThat(nameOf(topicId)).isEqualTo("Heap (phone)");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE id = ?", Integer.class, extraId)).isOne();

        // last piece: no plan row of its own, but the keep list names it; "Extra" is not in the list
        List<Change> second = List.of(
                item(newKey, planKey, moduleKey, "TOPIC", "New on phone", 1, old),
                new Change("note", topicKey, iso(old), false, note));
        List<String> keep = List.of("plan:" + planKey, "item:" + moduleKey, "item:" + topicKey, "item:" + newKey, "note:" + topicKey);
        SyncResponse two = sync(one.cursor(), List.of(), List.of(new ForcedPlan(planKey, "Phone plan", at, second, null, keep)), null);
        assertThat(two.skipped()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE id = ?", Integer.class, extraId)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE plan_id = ?", Integer.class, planId)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT content FROM item_note WHERE item_id = ?", String.class, topicId)).isEqualTo("Phone note");
        assertThat(jdbc.queryForObject("SELECT name FROM learning_plan WHERE id = ?", String.class, planId)).isEqualTo("Phone plan");
    }

    @Test
    void aCopyWithoutItsPlanRowIsRefused() {
        long cursor = sync(0, List.of(), null, null).cursor();
        List<Change> copy = List.of(item(topicKey, planKey, moduleKey, "TOPIC", "Only me", 0, Instant.now()));
        SyncResponse r = sync(cursor, List.of(), List.of(new ForcedPlan(planKey, "x", now(), copy)), null);
        assertThat(r.skipped()).extracting(SyncDtos.Skipped::reason).containsExactly("INVALID");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM learning_item WHERE plan_id = ?", Integer.class, planId)).isEqualTo(3);
    }

    // --- helpers -----------------------------------------------------------------------------------

    private SyncResponse sync(long since, List<Change> changes, List<ForcedPlan> forcePlans, List<String> ack) {
        em.flush();
        SyncResponse r = sync.sync(new SyncRequest(1, DEVICE, "Test phone", sync.epoch(), since, now(), changes, null, forcePlans, ack));
        em.clear();
        return r;
    }

    private static Change item(String key, String plan, String parent, String type, String name, int order, Instant at) {
        Map<String, Object> d = new HashMap<>();
        d.put("planKey", plan);
        d.put("parentKey", parent);
        d.put("type", type);
        d.put("name", name);
        d.put("completed", false);
        d.put("displayOrder", order);
        return new Change("item", key, iso(at), false, d);
    }

    private String key(String table, Long id) {
        return jdbc.queryForObject("SELECT external_id FROM " + table + " WHERE id = ?", String.class, id);
    }

    private String nameOf(Long id) {
        return jdbc.queryForObject("SELECT name FROM learning_item WHERE id = ?", String.class, id);
    }

    private static String iso(Instant at) {
        return InstantText.format(at);
    }

    private static String now() {
        return iso(Instant.now());
    }
}
