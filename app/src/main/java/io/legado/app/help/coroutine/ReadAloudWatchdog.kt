package io.legado.app.help.coroutine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Watchdog timer for text-to-speech and audio playback.
 * Automatically triggers a fallback action if speech progress stalls or callbacks are dropped.
 */
class ReadAloudWatchdog(
    private val scope: CoroutineScope,
    private val defaultOnTimeout: (() -> Unit)? = null,
) {
    private var watchdogJob: Job? = null
    var isArmActive: Boolean = false
        private set

    /**
     * Arms the watchdog with an estimated duration based on text length and speed,
     * plus a safety grace margin.
     *
     * @param textLength number of characters in the speech segment
     * @param rateMultiplier speech rate multiplier (e.g. 1.0f for normal, 0.5f for slow)
     * @param extraGraceMs extra safety padding in milliseconds (default 4000ms)
     * @param minTimeoutMs minimum timeout in milliseconds (default 3500ms)
     * @param maxTimeoutMs maximum timeout in milliseconds (default 120000ms)
     * @param onTimeout optional callback override when this specific arm expires
     */
    fun arm(
        textLength: Int,
        rateMultiplier: Float = 1.0f,
        extraGraceMs: Long = 4000L,
        minTimeoutMs: Long = 3500L,
        maxTimeoutMs: Long = 120000L,
        onTimeout: (() -> Unit)? = null,
    ) {
        disarm()
        val callback = onTimeout ?: defaultOnTimeout ?: return
        val safeRate = rateMultiplier.coerceIn(0.25f, 3.0f)
        val estimatedMs = ((textLength.coerceAtLeast(1) / (12.0f * safeRate)) * 1000L).toLong()
        val timeoutMs = (estimatedMs + extraGraceMs).coerceIn(minTimeoutMs, maxTimeoutMs)

        isArmActive = true
        watchdogJob = scope.launch(Dispatchers.Default) {
            delay(timeoutMs)
            if (isArmActive) {
                isArmActive = false
                callback()
            }
        }
    }

    /**
     * Arms the watchdog with an explicit fixed timeout (e.g. for buffer stalls).
     */
    fun armFixed(
        timeoutMs: Long,
        onTimeout: (() -> Unit)? = null,
    ) {
        disarm()
        val callback = onTimeout ?: defaultOnTimeout ?: return
        isArmActive = true
        watchdogJob = scope.launch(Dispatchers.Default) {
            delay(timeoutMs)
            if (isArmActive) {
                isArmActive = false
                callback()
            }
        }
    }

    /**
     * Disarms the watchdog when an expected speech callback (onDone, onError) or state transition occurs.
     */
    fun disarm() {
        isArmActive = false
        watchdogJob?.cancel()
        watchdogJob = null
    }
}
