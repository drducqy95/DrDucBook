package io.legado.app.data.repository.ai

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class AiSingleflightTest {

    @Test
    fun testCoalescesDuplicateCalls() = runBlocking {
        val singleflight = AiSingleflightCoalescer()
        val executionCounter = AtomicInteger(0)

        // Launch 10 concurrent requests for the same key
        val deferreds = (1..10).map { id ->
            async {
                singleflight.execute("shared_translation_paragraph_key") {
                    executionCounter.incrementAndGet()
                    delay(50) // simulate network latency
                    "translated_text_result"
                }
            }
        }

        val results = deferreds.awaitAll()

        // All 10 requests should receive the exact same result
        assertEquals(10, results.size)
        results.forEach { result ->
            assertEquals("translated_text_result", result)
        }

        // The actual block should only be executed once!
        assertEquals(1, executionCounter.get())
        assertEquals(10L, singleflight.totalRequests)
        assertEquals(9L, singleflight.coalescedRequests)
    }

    @Test
    fun testIndependentKeysExecuteSeparately() = runBlocking {
        val singleflight = AiSingleflightCoalescer()
        val counterA = AtomicInteger(0)
        val counterB = AtomicInteger(0)

        val deferredA = async {
            singleflight.execute("key_A") {
                counterA.incrementAndGet()
                "result_A"
            }
        }

        val deferredB = async {
            singleflight.execute("key_B") {
                counterB.incrementAndGet()
                "result_B"
            }
        }

        assertEquals("result_A", deferredA.await())
        assertEquals("result_B", deferredB.await())
        assertEquals(1, counterA.get())
        assertEquals(1, counterB.get())
    }
}
