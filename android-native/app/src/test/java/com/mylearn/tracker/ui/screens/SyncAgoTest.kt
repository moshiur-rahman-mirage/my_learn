package com.mylearn.tracker.ui.screens

import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncAgoTest {
    private val now = Instant.parse("2026-12-08T12:00:00Z").toEpochMilli()

    @Test
    fun `reads like sync tsx`() {
        assertEquals("never", ago(null, now))
        assertEquals("just now", ago("2026-12-08T11:59:30Z", now))
        assertEquals("5 min ago", ago("2026-12-08T11:55:00Z", now))
        assertEquals("3 h ago", ago("2026-12-08T09:00:00Z", now))
        assertEquals("never", ago("not a date", now))
    }
}
