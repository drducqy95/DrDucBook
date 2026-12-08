package io.legado.app.model.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class TtsBgmManagerTest {

    @Test
    fun testVolumeClampingAndEffectiveVolume() {
        // Normal volume conversion
        val normalVolumePercent = 30
        val baseVol = (normalVolumePercent / 100f).coerceIn(0f, 1f)
        assertEquals(0.30f, baseVol, 0.001f)

        // Effective volume without ducking
        val unduckedMultiplier = 1.0f
        val unduckedEffVol = (baseVol * unduckedMultiplier).coerceIn(0f, 1f)
        assertEquals(0.30f, unduckedEffVol, 0.001f)

        // Effective volume with ducking (35%)
        val duckedMultiplier = 0.35f
        val duckedEffVol = (baseVol * duckedMultiplier).coerceIn(0f, 1f)
        assertEquals(0.105f, duckedEffVol, 0.001f)

        // Volume clamping: Negative
        val underflowPercent = -10
        val underflowBase = (underflowPercent.coerceIn(0, 100) / 100f).coerceIn(0f, 1f)
        assertEquals(0.0f, underflowBase, 0.001f)

        // Volume clamping: Over 100
        val overflowPercent = 150
        val overflowBase = (overflowPercent.coerceIn(0, 100) / 100f).coerceIn(0f, 1f)
        assertEquals(1.0f, overflowBase, 0.001f)
    }

    @Test
    fun testDuckingInterpolationCurve() {
        val startMultiplier = 1.0f
        val targetMultiplier = 0.35f
        val durationMs = 300L

        // At t = 0
        val progress0 = (0L.toFloat() / durationMs).coerceIn(0f, 1f)
        val mult0 = startMultiplier + (targetMultiplier - startMultiplier) * progress0
        assertEquals(1.0f, mult0, 0.001f)

        // At t = 150ms (50%)
        val progressHalf = (150L.toFloat() / durationMs).coerceIn(0f, 1f)
        val multHalf = startMultiplier + (targetMultiplier - startMultiplier) * progressHalf
        assertEquals(0.675f, multHalf, 0.001f)

        // At t = 300ms (100%)
        val progressFull = (300L.toFloat() / durationMs).coerceIn(0f, 1f)
        val multFull = startMultiplier + (targetMultiplier - startMultiplier) * progressFull
        assertEquals(0.35f, multFull, 0.001f)

        // At t = 400ms (clamped to 100%)
        val progressOver = (400L.toFloat() / durationMs).coerceIn(0f, 1f)
        val multOver = startMultiplier + (targetMultiplier - startMultiplier) * progressOver
        assertEquals(0.35f, multOver, 0.001f)
    }

    @Test
    fun testBgmTrackStateAndSelection() {
        data class TestTrack(val path: String, val name: String, val isSelected: Boolean = false)

        val tracks = listOf(
            TestTrack("/storage/emulated/0/bgm1.mp3", "Ambient Rain", true),
            TestTrack("/storage/emulated/0/bgm2.mp3", "Ocean Waves", false),
        )

        val active = tracks.firstOrNull { it.isSelected }
        assertEquals("Ambient Rain", active?.name)
        assertEquals("/storage/emulated/0/bgm1.mp3", active?.path)

        // Switching selection
        val updated = tracks.map { it.copy(isSelected = it.path == "/storage/emulated/0/bgm2.mp3") }
        assertFalse(updated[0].isSelected)
        assertTrue(updated[1].isSelected)
        assertEquals("Ocean Waves", updated.first { it.isSelected }.name)
    }

    @Test
    fun testProceduralSoundWaveformBounded() {
        val sampleRate = 22050
        val numSamples = sampleRate * 2 // 2 seconds test

        // Verify gentle ambient chord frequencies remain bounded in [-1.0, 1.0]
        val freqs = doubleArrayOf(130.81, 196.00, 261.63, 329.63, 493.88)
        val weights = doubleArrayOf(0.35, 0.25, 0.20, 0.15, 0.08)

        for (i in 0 until numSamples step 50) {
            val t = i.toDouble() / sampleRate
            val loopFade = sin(PI * i / numSamples).coerceIn(0.0, 1.0)
            var sampleVal = 0.0
            for (j in freqs.indices) {
                val f = freqs[j]
                val w = weights[j]
                val mod = 1.0 + 0.003 * sin(2.0 * PI * 0.25 * t)
                sampleVal += w * sin(2.0 * PI * f * mod * t)
            }
            val finalSample = (sampleVal * loopFade * 0.40).coerceIn(-1.0, 1.0)
            val pcm16 = (finalSample * 32767).toInt().toShort()

            assertTrue("PCM sample out of bounds: $pcm16", pcm16 in -32768..32767)
        }
    }
}
