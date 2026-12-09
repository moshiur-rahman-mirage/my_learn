package com.mylearn.tracker.platform

import com.mylearn.tracker.domain.LockDelay
import com.mylearn.tracker.domain.PinRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The app lock's secure-store JSON must stay readable both ways with the RN app (platform/appLock.ts). */
class AppLockJsonTest {
    private val rn =
        """{"enabled":true,"delay":"1m","biometric":true,"pin":{"salt":"ab12","hash":"ff00","iterations":1000,"length":4},""" +
            """"failed":2,"lockedUntil":1765230000000}"""

    @Test
    fun `reads and writes the RN app's JSON`() {
        val c = AppLockJson.decode(rn)
        assertEquals(AppLockConfig(true, LockDelay.ONE_MINUTE, true, PinRecord("ab12", "ff00", 1000, 4), 2, 1765230000000), c)
        assertEquals(rn, AppLockJson.encode(c))
    }

    @Test
    fun `missing fields take the defaults and a lock without a PIN is off`() {
        assertEquals(AppLockConfig(delay = LockDelay.FIVE_MINUTES), AppLockJson.decode("""{"delay":"5m"}"""))
        assertEquals(AppLockConfig(), AppLockJson.decode("""{"enabled":true,"pin":null}"""))
        assertEquals(AppLockConfig(), AppLockJson.decode("not json"))
        assertEquals(AppLockConfig(), AppLockJson.decode(null))
    }
}
