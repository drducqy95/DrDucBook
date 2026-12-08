package io.legado.app.data.repository.ai

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong

/**
 * In-memory singleflight request coalescer for coroutines.
 * Guarantees that for any given key, only one in-flight execution of [block] is active.
 * Duplicate concurrent requests await and share the single result.
 */
class AiSingleflightCoalescer {

    private val mutex = Mutex()
    private val inFlight = mutableMapOf<String, CompletableDeferred<Any?>>()

    private val totalRequestsCount = AtomicLong(0L)
    private val coalescedRequestsCount = AtomicLong(0L)

    val totalRequests: Long get() = totalRequestsCount.get()
    val coalescedRequests: Long get() = coalescedRequestsCount.get()

    /**
     * Executes [block] for [key], or awaits an existing in-flight execution for the same [key].
     */
    suspend fun <T> execute(key: String, block: suspend () -> T): T {
        totalRequestsCount.incrementAndGet()

        var isLeader = false
        val deferred: CompletableDeferred<Any?>

        mutex.withLock {
            val existing = inFlight[key]
            if (existing != null) {
                coalescedRequestsCount.incrementAndGet()
                deferred = existing
            } else {
                isLeader = true
                val newDeferred = CompletableDeferred<Any?>()
                inFlight[key] = newDeferred
                deferred = newDeferred
            }
        }

        if (isLeader) {
            try {
                val result = block()
                deferred.complete(result)
                @Suppress("UNCHECKED_CAST")
                return result
            } catch (t: Throwable) {
                deferred.completeExceptionally(t)
                throw t
            } finally {
                mutex.withLock {
                    inFlight.remove(key)
                }
            }
        } else {
            @Suppress("UNCHECKED_CAST")
            return deferred.await() as T
        }
    }

    suspend fun inFlightCount(): Int = mutex.withLock { inFlight.size }

    suspend fun clear() {
        mutex.withLock {
            inFlight.clear()
        }
    }
}
