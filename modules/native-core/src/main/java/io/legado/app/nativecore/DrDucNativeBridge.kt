package io.legado.app.nativecore

import androidx.annotation.Keep
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coarse-grained JNI bridge to the unified Rust native core (`libdrduc_native.so`).
 *
 * All public and `external` entrypoints are protected by `@Keep` and consumer ProGuard rules so
 * R8 release shrinking never renames or strips native bindings (`ERR_0006`).
 *
 * When running inside pure JVM unit tests or environments where native binaries have not been
 * built yet, [isAvailable] safely evaluates to `false` so callers fall back to pure Kotlin.
 */
@Keep
object DrDucNativeBridge {

    private val loadAttempted = AtomicBoolean(false)

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var loadError: Throwable? = null

    val isAvailable: Boolean
        get() = ensureLoaded()

    fun lastLoadError(): Throwable? = loadError

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        if (loadAttempted.compareAndSet(false, true)) {
            loaded = try {
                System.loadLibrary("drduc_native")
                loadError = null
                true
            } catch (t: UnsatisfiedLinkError) {
                loadError = t
                false
            } catch (t: SecurityException) {
                loadError = t
                false
            }
        }
        return loaded
    }

    fun pingVersionOrNull(): String? {
        if (!ensureLoaded()) return null
        return runCatching { nativePingVersion() }.getOrNull()
    }

    @Keep
    @JvmStatic
    external fun nativePingVersion(): String?
}
