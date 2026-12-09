package com.mylearn.tracker.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

enum class PaceStatus { DONE, ON_TRACK, BEHIND, OVERDUE, NO_TOPICS }

/** How a plan with a target date is doing (mobile/src/domain/pace.ts, port of backend plan/Pace). */
data class Pace(
    val targetDate: String,
    /** days from today to the target day, counting the target day (0 = overdue) */
    val daysLeft: Int,
    /** topics still to complete */
    val remaining: Int,
    /** topics per week needed to finish on time (null when done or overdue) */
    val perWeekNeeded: Double?,
    /** topics per week you completed over the last 28 days */
    val perWeekRecent: Double,
    /** when you'd finish at the recent rate (null when the rate is 0 or done) */
    val projectedFinish: String?,
    val status: PaceStatus
) {
    companion object {
        const val RECENT_DAYS = 28

        private fun round1(v: Double) = (v * 10).roundToLong() / 10.0

        /** @return null when the plan has no target date */
        fun of(targetDate: String?, progress: Progress, completedRecently: Int, today: String): Pace? {
            if (targetDate.isNullOrEmpty()) return null
            val daysLeft = max(0, Dates.daysBetween(today, targetDate) + 1)
            val remaining = progress.total - progress.completed
            val recent = round1(completedRecently * 7.0 / RECENT_DAYS)
            if (progress.total == 0) return Pace(targetDate, daysLeft, 0, null, recent, null, PaceStatus.NO_TOPICS)
            if (remaining == 0) return Pace(targetDate, daysLeft, 0, null, recent, null, PaceStatus.DONE)
            val projected = if (recent > 0) Dates.addDays(today, ceil(remaining / (recent / 7)).toInt() - 1) else null
            if (daysLeft == 0) return Pace(targetDate, 0, remaining, null, recent, projected, PaceStatus.OVERDUE)
            val needed = round1(remaining * 7.0 / daysLeft)
            val status = if (projected != null && projected <= targetDate) PaceStatus.ON_TRACK else PaceStatus.BEHIND
            return Pace(targetDate, daysLeft, remaining, needed, recent, projected, status)
        }
    }
}
