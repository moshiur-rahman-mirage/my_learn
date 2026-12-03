package com.mylearn.tracker.dashboard;

import com.mylearn.tracker.flashcard.FlashcardService;
import com.mylearn.tracker.item.ItemService;
import com.mylearn.tracker.item.ItemType;
import com.mylearn.tracker.item.dto.CreateItemRequest;
import com.mylearn.tracker.note.NoteFormat;
import com.mylearn.tracker.note.NoteService;
import com.mylearn.tracker.plan.PlanService;
import com.mylearn.tracker.plan.dto.CreatePlanRequest;
import com.mylearn.tracker.support.IntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class LearningStatsIntegrationTest extends IntegrationTest {

    @Autowired LearningStatsService stats;
    @Autowired PlanService plans;
    @Autowired ItemService items;
    @Autowired NoteService notes;
    @Autowired FlashcardService cards;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    @Test
    void ticksCardReviewsAndReadsAreLearningActions_importsEarnNothing() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        Long plan = plans.create(new CreatePlanRequest("P", null)).id();
        Long a = items.create(plan, new CreateItemRequest("A", ItemType.TOPIC, null, null, null, null)).id();
        Long imported = items.create(plan, new CreateItemRequest("Imported", ItemType.TOPIC, null, null, null, null)).id();
        em.flush();
        jdbc.update("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z' WHERE id = ?", a);
        em.clear();
        items.setCompletion(a, true);
        items.setCompletion(imported, true); // ticked within seconds of being created: counts as an import
        notes.save(a, "Q: q\nA: a", NoteFormat.MARKDOWN);
        em.flush();
        Long card = jdbc.queryForObject("SELECT id FROM flashcard WHERE item_id = ?", Long.class, a);
        cards.review(card, true);
        jdbc.update("INSERT INTO note_read (item_id, read_on, read_at) VALUES (?, ?, '2026-01-01T00:00:00.000Z')", a, today.toString());
        jdbc.update("INSERT INTO note_read (item_id, read_on, read_at) VALUES (?, ?, '2026-01-01T00:00:00.000Z')", a, today.minusDays(1).toString());

        LearningStatsService.LearningStats s = stats.stats(zone, 3);

        assertThat(s.totals().topicsDone()).isEqualTo(1);
        assertThat(s.totals().reads()).isEqualTo(2);
        assertThat(s.totals().cardStages()).isEqualTo(1);
        assertThat(s.actionsToday()).isEqualTo(3); // tick + card + read
        assertThat(s.totals().currentStreak()).isEqualTo(2); // yesterday's read holds the streak
        assertThat(s.xp()).isEqualTo(Gamification.XP_TOPIC + Gamification.XP_NOTE + Gamification.XP_CARD_STAGE + 2 * Gamification.XP_READ);
        assertThat(s.week()).hasSize(7);
        assertThat(s.week().getLast()).isEqualTo(new LearningStatsService.Day(today, 3));
        assertThat(s.badges()).filteredOn(Gamification.Badge::earned).extracting(Gamification.Badge::id).containsExactly("first-step", "plan-done"); // every topic of P is ticked
    }
}
