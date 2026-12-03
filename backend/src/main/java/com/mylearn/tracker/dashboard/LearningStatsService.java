package com.mylearn.tracker.dashboard;

import com.mylearn.tracker.common.persistence.InstantText;
import com.mylearn.tracker.dashboard.Gamification.Badge;
import com.mylearn.tracker.dashboard.Gamification.Level;
import com.mylearn.tracker.dashboard.Gamification.Totals;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Level, XP, badges, the daily goal and the learning streak (port of mobile {@code data/stats.ts}
 * loadStats; keep in step). A learning action is a topic you ticked, a flashcard or topic review,
 * or a note read to the end. Past days count the last review of each card/topic only (only the
 * latest review time is stored).
 */
@Service
@Transactional(readOnly = true)
public class LearningStatsService {

    static final String IS_LEAF_TOPIC =
            " i.item_type = 'TOPIC' AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) ";

    private final JdbcTemplate jdbc;
    private final EntityManager em;
    public LearningStatsService(JdbcTemplate jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    public LearningStats stats(ZoneId zone, int goal) {
        em.flush();
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, zone);
        String since = InstantText.format(now.minus(Duration.ofDays(8)));

        Map<LocalDate, Integer> actions = new HashMap<>();
        Map<LocalDate, Integer> topics = new HashMap<>();
        int topicsDone = 0;
        for (Map<String, Object> row : jdbc.queryForList("SELECT i.created_at, i.completed_at FROM learning_item i "
                + "WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND" + IS_LEAF_TOPIC)) {
            Instant created = Instant.parse((String) row.get("created_at"));
            Instant completed = Instant.parse((String) row.get("completed_at"));
            if (Duration.between(created, completed).abs().compareTo(ActivityCalculator.IMPORTED_TOLERANCE) <= 0) {
                continue; // came in ticked: an import, not your work
            }
            topicsDone++;
            LocalDate d = LocalDate.ofInstant(completed, zone);
            topics.merge(d, 1, Integer::sum);
            actions.merge(d, 1, Integer::sum);
        }
        for (String at : jdbc.queryForList("""
                SELECT last_reviewed_at FROM flashcard WHERE last_reviewed_at >= ?
                UNION ALL SELECT last_reviewed_at FROM item_review WHERE last_reviewed_at >= ?""", String.class, since, since)) {
            actions.merge(LocalDate.ofInstant(Instant.parse(at), zone), 1, Integer::sum);
        }
        int reads = 0;
        for (Map<String, Object> row : jdbc.queryForList("SELECT read_on, COUNT(*) AS n FROM note_read GROUP BY read_on")) {
            int n = ((Number) row.get("n")).intValue();
            actions.merge(LocalDate.parse((String) row.get("read_on")), n, Integer::sum);
            reads += n;
        }

        List<Day> week = new ArrayList<>();
        List<Day> topicsWeek = new ArrayList<>();
        for (LocalDate d = today.minusDays(6); !d.isAfter(today); d = d.plusDays(1)) {
            week.add(new Day(d, actions.getOrDefault(d, 0)));
            topicsWeek.add(new Day(d, topics.getOrDefault(d, 0)));
        }

        int notes = count("""
                SELECT COUNT(*) FROM item_note n JOIN learning_item i ON i.id = n.item_id
                WHERE (julianday(n.updated_at) - julianday(i.created_at)) * 86400 > 60""");
        int cardStages = count("SELECT COALESCE(SUM(stage), 0) FROM flashcard");
        int reviewStages = count("""
                SELECT COALESCE((SELECT SUM(stage) FROM item_review), 0)
                     + 3 * (SELECT COUNT(*) FROM learning_item i WHERE i.is_completed = 1 AND""" + IS_LEAF_TOPIC + """
                            AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5
                            AND NOT EXISTS (SELECT 1 FROM item_review r WHERE r.item_id = i.id)
                            AND i.completed_at < ?)""", InstantText.format(now.minus(Duration.ofDays(37))));
        int plansFinished = count("""
                SELECT COUNT(*) FROM (
                  SELECT i.plan_id FROM learning_item i WHERE""" + IS_LEAF_TOPIC + """
                  GROUP BY i.plan_id HAVING COUNT(*) > 0 AND SUM(i.is_completed) = COUNT(*))""");

        TreeSet<LocalDate> activeDays = new TreeSet<>(actions.keySet());
        Totals totals = new Totals(topicsDone, notes, reviewStages, cardStages, plansFinished, reads,
                ActivityCalculator.currentStreak(activeDays, today), ActivityCalculator.bestStreak(activeDays));
        int xp = Gamification.xpOf(totals);
        int safeGoal = Math.max(1, goal);
        return new LearningStats(totals, xp, Gamification.levelOf(xp), Gamification.badgesOf(totals), safeGoal,
                actions.getOrDefault(today, 0), week, topicsWeek);
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    public record Day(LocalDate day, int actions) {
    }

    /**
     * @param actionsToday learning actions today (towards {@code goal})
     * @param week         the last 7 days of actions, oldest first
     * @param topicsWeek   topics completed on each of the last 7 days, oldest first
     */
    public record LearningStats(Totals totals, int xp, Level level, List<Badge> badges, int goal, int actionsToday,
                                List<Day> week, List<Day> topicsWeek) {
    }
}
