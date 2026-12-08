package io.legado.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class PrecisionPitchAndSpeedTest {

    @Test
    fun testSpeechRateFormulaAndRoundTrip() {
        // Int rate to float multiplier: (rate + 5) / 10f
        assertEquals(0.5f, (0 + 5) / 10f, 0.001f)
        assertEquals(1.0f, (5 + 5) / 10f, 0.001f)
        assertEquals(1.5f, (10 + 5) / 10f, 0.001f)
        assertEquals(2.0f, (15 + 5) / 10f, 0.001f)
        assertEquals(8.5f, (80 + 5) / 10f, 0.001f)

        // Float multiplier to int rate: ((multiplier * 10f) - 5f).roundToInt().coerceIn(0, 80)
        val testMultipliers = listOf(0.5f, 0.8f, 1.0f, 1.2f, 1.5f, 2.0f, 3.0f, 8.5f)
        for (mult in testMultipliers) {
            val rate = ((mult * 10f) - 5f).roundToInt().coerceIn(0, 80)
            val convertedBack = (rate + 5) / 10f
            assertEquals(mult, convertedBack, 0.001f)
        }

        // Out of bound clamping
        val underflow = ((-1.0f * 10f) - 5f).roundToInt().coerceIn(0, 80)
        assertEquals(0, underflow)

        val overflow = ((10.0f * 10f) - 5f).roundToInt().coerceIn(0, 80)
        assertEquals(80, overflow)
    }

    @Test
    fun testPitchFormulaAndRoundTrip() {
        // Int pitch to float multiplier: pitch / 10f (default 10 -> 1.0f, range 5..20 -> 0.5f..2.0f)
        assertEquals(0.5f, 5 / 10f, 0.001f)
        assertEquals(1.0f, 10 / 10f, 0.001f)
        assertEquals(1.5f, 15 / 10f, 0.001f)
        assertEquals(2.0f, 20 / 10f, 0.001f)

        // Float multiplier to int pitch: (multiplier * 10f).roundToInt().coerceIn(5, 20)
        val testPitches = listOf(0.5f, 0.7f, 1.0f, 1.2f, 1.5f, 1.8f, 2.0f)
        for (pitch in testPitches) {
            val pitchInt = (pitch * 10f).roundToInt().coerceIn(5, 20)
            val convertedBack = pitchInt / 10f
            assertEquals(pitch, convertedBack, 0.001f)
        }

        // Clamping check
        val underflow = (0.2f * 10f).roundToInt().coerceIn(5, 20)
        assertEquals(5, underflow)

        val overflow = (3.5f * 10f).roundToInt().coerceIn(5, 20)
        assertEquals(20, overflow)
    }

    @Test
    fun testSteppingArithmeticPrecision() {
        // Test stepper addition and subtraction without IEEE-754 drift
        var value = 1.0f
        val stepSize = 0.1f
        val valueRange = 0.5f..2.0f

        // Step up 3 times
        repeat(3) {
            val roundedCurrent = (value * 10f).roundToInt()
            val stepInt = (stepSize * 10f).roundToInt().coerceAtLeast(1)
            value = ((roundedCurrent + stepInt) / 10f).coerceIn(valueRange)
        }
        assertEquals(1.3f, value, 0.0001f)

        // Step down 5 times
        repeat(5) {
            val roundedCurrent = (value * 10f).roundToInt()
            val stepInt = (stepSize * 10f).roundToInt().coerceAtLeast(1)
            value = ((roundedCurrent - stepInt) / 10f).coerceIn(valueRange)
        }
        assertEquals(0.8f, value, 0.0001f)
    }
}
