package com.mylearn.tracker.ui.components

import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** The calendar grid of DatePickerSheet.tsx: Monday-first weeks, blanks before the 1st and after the last day. */
class SheetsTest {
    @Test
    fun `lays a month out in Monday-first weeks`() {
        val dec = monthCells(YearMonth.of(2026, 12)) // 1 Dec 2026 is a Tuesday
        assertNull(dec[0])
        assertEquals("2026-12-01", dec[1])
        assertEquals("2026-12-31", dec.filterNotNull().last())
        assertEquals(35, dec.size)
        val feb = monthCells(YearMonth.of(2027, 2)) // 1 Feb 2027 is a Monday, 28 days
        assertEquals("2027-02-01", feb[0])
        assertEquals(28, feb.size)
        assertEquals(29, monthCells(YearMonth.of(2028, 2)).count { it != null })
    }
}
