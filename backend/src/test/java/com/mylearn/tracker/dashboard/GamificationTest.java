package com.mylearn.tracker.dashboard;

import com.mylearn.tracker.dashboard.Gamification.Badge;
import com.mylearn.tracker.dashboard.Gamification.Totals;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** The same expectations as mobile test/gamification.test.ts: both devices must agree. */
class GamificationTest {

    static Totals totals(int topics, int notes, int reviews, int cards, int reads, int bestStreak) {
        return new Totals(topics, notes, reviews, cards, 0, reads, 0, bestStreak);
    }

    @Test
    void levelsStartAt0_100_300_600_1000Xp() {
        assertThat(IntStream.of(0, 99, 100, 299, 300, 600, 1000).map(x -> Gamification.levelOf(x).level()).toArray())
                .containsExactly(1, 1, 2, 2, 3, 4, 5);
        assertThat(Gamification.levelOf(150)).isEqualTo(new Gamification.Level(2, 50, 200, 300, "Curious"));
        assertThat(Gamification.levelOf(-5).level()).isEqualTo(1);
        assertThat(Gamification.levelOf(50 * 4 * 3).title()).isEqualTo("Learner"); // level 4
    }

    @Test
    void weightsTopicsNotesReviewsCardsAndReads() {
        assertThat(Gamification.xpOf(totals(2, 1, 3, 4, 0, 0))).isEqualTo(40 + 15 + 30 + 20);
        assertThat(Gamification.xpOf(totals(0, 0, 0, 0, 3, 0))).isEqualTo(15);
    }

    @Test
    void badgesKnowWhatIsEarnedAndHowCloseTheRestAre() {
        List<Badge> b = Gamification.badgesOf(totals(5, 0, 0, 0, 10, 7));
        assertThat(find(b, "first-step").earned()).isTrue();
        assertThat(find(b, "topics-10").progress()).isEqualTo(0.5);
        assertThat(find(b, "streak-7").earned()).isTrue();
        assertThat(find(b, "streak-30").earned()).isFalse();
        assertThat(find(b, "reads-10").earned()).isTrue();
        assertThat(b).extracting(Badge::id).containsExactly("first-step", "topics-10", "topics-50", "topics-100", "topics-500",
                "streak-3", "streak-7", "streak-30", "notes-10", "notes-100", "reads-10", "reads-100", "cards-100", "reviews-50", "plan-done");
    }

    private static Badge find(List<Badge> badges, String id) {
        return badges.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
    }
}
