package io.legado.app.help.coroutine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudWatchdogTest {

    @Test
    fun testWatchdogTimeoutTriggers() = runBlocking {
        var triggeredCount = 0
        val scope = CoroutineScope(Dispatchers.Default)

        val watchdog = ReadAloudWatchdog(scope) {
            triggeredCount++
        }

        // Arm with explicit min timeout of 120ms
        watchdog.arm(textLength = 1, minTimeoutMs = 120L, extraGraceMs = 0L)
        assertTrue(watchdog.isArmActive)

        // Wait 40ms -> should not trigger yet
        delay(40L)
        assertEquals(0, triggeredCount)
        assertTrue(watchdog.isArmActive)

        // Wait another 120ms (total 160ms > 120ms) -> must trigger
        delay(120L)
        assertEquals(1, triggeredCount)
        assertFalse(watchdog.isArmActive)
    }

    @Test
    fun testWatchdogDisarmCancelsTimeout() = runBlocking {
        var triggeredCount = 0
        val scope = CoroutineScope(Dispatchers.Default)

        val watchdog = ReadAloudWatchdog(scope) {
            triggeredCount++
        }

        watchdog.armFixed(120L)
        delay(40L)

        // Callback arrives early:
        watchdog.disarm()
        assertFalse(watchdog.isArmActive)

        // Wait well beyond original timeout
        delay(160L)
        assertEquals(0, triggeredCount)
    }

    @Test
    fun testWatchdogRearmResetsTimeout() = runBlocking {
        var triggeredCount = 0
        val scope = CoroutineScope(Dispatchers.Default)

        val watchdog = ReadAloudWatchdog(scope) {
            triggeredCount++
        }

        // Arm with 120ms
        watchdog.armFixed(120L)
        delay(70L)
        assertEquals(0, triggeredCount)

        // Rearm for another 120ms:
        watchdog.armFixed(120L)
        delay(70L) // Total 140ms from start, but only 70ms since rearm -> not triggered yet
        assertEquals(0, triggeredCount)

        // Wait remaining 70ms -> total 140ms since rearm -> must trigger
        delay(70L)
        assertEquals(1, triggeredCount)
    }
}
