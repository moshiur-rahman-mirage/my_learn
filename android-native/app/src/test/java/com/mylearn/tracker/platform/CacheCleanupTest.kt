package com.mylearn.tracker.platform

import java.io.File
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CacheCleanupTest {
    @Test
    fun deletesOnlyOldShareLeftovers() {
        val dir = kotlin.io.path.createTempDirectory("cache").toFile()
        try {
            val old = File(dir, "Tomo-snapshot-2026-12-09-0756.tomo").apply { writeText("12345") }
            val fresh = File(dir, "Tomo-snapshot-2026-12-09-0830.tomo").apply { writeText("123") }
            val other = File(dir, "picked-backup.db").apply { writeText("x") }
            val freed = CacheCleanup.cleanIn(listOf(dir, File(dir, "missing")), LocalDateTime.of(2026, 12, 9, 9, 0))
            assertEquals(5L, freed)
            assertFalse(old.exists())
            assertTrue(fresh.exists())
            assertTrue(other.exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
