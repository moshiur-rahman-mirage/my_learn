package com.mylearn.tracker.ui.components

import androidx.compose.ui.graphics.Color
import com.mylearn.tracker.ui.theme.hex
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** PlanCover.tsx and Fancy.tsx helpers; the hashes are what the JS gave. */
class FancyTest {
    @Test
    fun `hashes names like the JS, including the one that hashes to minus 2 to the 31`() {
        assertEquals(2301506L, hashOf("Java"))
        assertEquals(1542181071L, hashOf("System Design"))
        assertEquals(1931612036L, hashOf("বাংলা"))
        assertEquals(0L, hashOf(""))
        assertEquals(2147483648L, hashOf("polygenelubricants"))
        assertEquals(hex("#4f8a66"), coverFor("polygenelubricants").from) // index 8: forest
    }

    @Test
    fun `picks the cover colours and icon from the name`() {
        assertEquals(Cover(hex("#a8874f"), hex("#7f6538"), "cafe"), coverFor("Java")) // 2301506 % 10 = 6: ochre
        assertEquals(Cover(hex("#4f6d9a"), hex("#384f73"), "construct"), coverFor("System Design")) // 1: slate blue
        assertEquals(Cover(hex("#3f7f78"), hex("#2c5c57"), "cloud"), coverFor("AWS Cloud Practitioner")) // 0: deep teal
        assertEquals("book", coverFor("বাংলা").icon)
    }

    @Test
    fun `initials prefer words that start with a letter`() {
        assertEquals("OD", initials("Odoo 19 Developer"))
        assertEquals("SD", initials("System Design"))
        assertEquals("JA", initials("Java"))
        assertEquals("?", initials(""))
        assertEquals("19", initials("19"))
    }

    @Test
    fun `shade scales each channel`() {
        assertEquals(hex("#808080"), shade(hex("#404040"), 2f))
        assertEquals(Color.White, shade(Color.White, 1.5f))
    }
}
