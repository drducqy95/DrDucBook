package io.legado.app.model.tts

import androidx.annotation.Keep
import java.io.File

/**
 * Direct JNI bridge to original Sea-G2P Rust native engine (libsea_g2p_rs.so).
 * Reads the official 62.8MB sea_g2p.bin dictionary for 100% native G2P conversion.
 */
@Keep
object SeaG2PNative {

    @Volatile
    private var loaded = false

    @Volatile
    private var nativeHandle: Long = 0L

    init {
        try {
            System.loadLibrary("sea_g2p_rs")
            System.loadLibrary("legado_vieneu_tts")
            loaded = true
        } catch (e: Throwable) {
            try {
                android.util.Log.w("SeaG2PNative", "Native libraries sea_g2p_rs / legado_vieneu_tts not loaded: ${e.message}")
            } catch (_: Throwable) {}
        }
    }

    external fun isAvailable(): Boolean
    external fun init(dictPath: String): Long
    external fun phonemize(handle: Long, text: String, puncNorm: Boolean): String?
    external fun normalize(handle: Long, text: String, puncNorm: Boolean): String?
    external fun close(handle: Long)

    @Synchronized
    fun ensureInitialized(dictFile: File): Boolean {
        if (!loaded) return false
        if (nativeHandle != 0L) return true
        if (!dictFile.isFile) return false

        return try {
            val handle = init(dictFile.absolutePath)
            if (handle != 0L) {
                nativeHandle = handle
                try {
                    android.util.Log.i("SeaG2PNative", "Initialized Sea-G2P Native Engine successfully with dictionary: ${dictFile.absolutePath}")
                } catch (_: Throwable) {}
                true
            } else {
                try {
                    android.util.Log.e("SeaG2PNative", "Failed to initialize Sea-G2P Native Engine")
                } catch (_: Throwable) {}
                false
            }
        } catch (e: Throwable) {
            try {
                android.util.Log.e("SeaG2PNative", "Error initializing Sea-G2P: ${e.message}", e)
            } catch (_: Throwable) {}
            false
        }
    }

    fun phonemizeText(text: String): String? {
        val handle = nativeHandle
        if (handle == 0L) return null
        return runCatching { phonemize(handle, text, false) }.getOrNull()
    }

    @Synchronized
    fun release() {
        val handle = nativeHandle
        if (handle != 0L) {
            nativeHandle = 0L
            runCatching { close(handle) }
        }
    }
}
