package com.mylearn.tracker.dashboard;

import com.mylearn.tracker.common.exception.BusinessRuleException;
import com.mylearn.tracker.dashboard.ActivityCalculator.Activity;
import com.mylearn.tracker.dashboard.DashboardService.DashboardSummary;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboard;
    private final TodayService today;
    private final CompletedHistoryService completed;
    private final LearningStatsService stats;

    public DashboardController(DashboardService dashboard, TodayService today, CompletedHistoryService completed,
                               LearningStatsService stats) {
        this.dashboard = dashboard;
        this.today = today;
        this.completed = completed;
        this.stats = stats;
    }

    /**
     * Level, XP, badges, the learning streak and today's actions towards the daily goal.
     *
     * @param goal learning actions a day (the goal is kept by the browser, as on the phone)
     * @param tz   IANA time zone of the viewer
     */
    @GetMapping("/stats")
    public LearningStatsService.LearningStats stats(@RequestParam(defaultValue = "10") int goal,
                                                    @RequestParam(required = false) String tz) {
        if (goal < 1 || goal > 500) {
            throw new BusinessRuleException("goal must be between 1 and 500");
        }
        return stats.stats(zoneOf(tz), goal);
    }

    /**
     * Topics you completed between two days (inclusive), grouped by day and plan.
     *
     * @param from ISO date; defaults to today in {@code tz}
     * @param to   ISO date; defaults to {@code from}
     */
    @GetMapping("/completed")
    public CompletedHistoryService.CompletedHistory completed(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String tz,
            @RequestParam(required = false) Long planId) {
        ZoneId zone = zoneOf(tz);
        LocalDate start = from != null ? from : LocalDate.now(zone);
        return completed.completed(start, to != null ? to : start, zone, planId);
    }

    /** @param tz IANA time zone of the viewer, for "time spent today" */
    @GetMapping("/today")
    public TodayService.Today today(@RequestParam(required = false) String tz) {
        return today.today(zoneOf(tz));
    }

    /**
     * @param days 7..3660, or 0 for all history
     * @param tz   IANA time zone of the viewer (e.g. Asia/Dhaka); defaults to the server's
     */
    @GetMapping("/activity")
    public Activity activity(@RequestParam(defaultValue = "90") int days,
                             @RequestParam(required = false) String tz,
                             @RequestParam(required = false) Long planId) {
        if (days < 0 || days > ActivityCalculator.MAX_DAYS) {
            throw new BusinessRuleException("days must be between 0 (all) and " + ActivityCalculator.MAX_DAYS);
        }
        return dashboard.activity(days, zoneOf(tz), planId);
    }

    private static ZoneId zoneOf(String tz) {
        if (tz == null || tz.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(tz);
        } catch (DateTimeException e) {
            throw new BusinessRuleException("Unknown time zone: " + tz);
        }
    }

    @GetMapping("/summary")
    public DashboardSummary summary() {
        return dashboard.summary();
    }
}
