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
        assertThat(b).extracting(Badge::id).containsExactly("first-step","topics-10","topics-50","topics-100","topics-500","topics-1000","topics-2500","topics-5000","topics-10000","streak-3","streak-7","streak-30","streak-60","streak-100","streak-180","streak-365","streak-730","notes-10","notes-100","notes-250","notes-500","notes-1000","reads-10","reads-100","reads-250","reads-500","reads-1000","reads-2500","cards-100","cards-500","cards-2000","cards-5000","cards-10000","reviews-50","reviews-200","reviews-500","reviews-1000","plan-done","plans-3","plans-5","plans-10","xp-10000","xp-50000","xp-100000","level-20","level-30","level-40","all-rounder","polymath");
    }

    @Test
    void lockedBadgesSayWhereYouAreAndWhatItTakes() {
        Badge thousand = find(Gamification.badgesOf(totals(750, 0, 0, 0, 0, 0)), "topics-1000");
        assertThat(thousand.earned()).isFalse();
        assertThat(thousand.value()).isEqualTo(750);
        assertThat(thousand.target()).isEqualTo(1000);
        assertThat(thousand.tier()).isEqualTo("gold");
    }

    @Test
    void harderBadgesNeedARealAccount() {
        // 313 topics and a 9-day streak earn bronze and some silver, but no gold or platinum
        List<Badge> you = Gamification.badgesOf(totals(313, 40, 80, 300, 60, 9));
        assertThat(you).filteredOn(Badge::earned).extracting(Badge::tier).doesNotContain("gold", "platinum");
        assertThat(Gamification.badgesOf(totals(0, 0, 0, 0, 0, 0))).extracting(Badge::tier)
                .contains("bronze", "silver", "gold", "platinum");
    }

    @Test
    void allRounderNeedsEveryKind() {
        assertThat(find(Gamification.badgesOf(totals(100, 100, 0, 50, 100, 0)), "all-rounder").earned()).isFalse();
        assertThat(find(Gamification.badgesOf(totals(100, 100, 0, 100, 100, 0)), "all-rounder").earned()).isTrue();
    }

    private static Badge find(List<Badge> badges, String id) {
        return badges.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
    }
}
