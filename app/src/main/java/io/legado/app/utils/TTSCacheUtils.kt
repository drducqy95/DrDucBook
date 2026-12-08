package io.legado.app.utils

import io.legado.app.constant.IntentAction
import io.legado.app.model.tts.LocalTtsSynthesis
import splitties.init.appCtx
import java.io.File

object TTSCacheUtils {

    fun clearTtsCache() {
        val baseDir = appCtx.externalCacheDir ?: appCtx.cacheDir
        // 清理音频文件
        FileUtils.delete(baseDir.absolutePath + File.separator + "httpTTS")
        // 清理数据库索引
        FileUtils.delete(baseDir.absolutePath + File.separator + "httpTTS_cache")

        // 清理 Local TTS audio cache (cả internal private cacheDir và externalCacheDir)
        val internalDir = LocalTtsSynthesis.getCacheRoot(appCtx)
        if (internalDir.exists()) {
            internalDir.deleteRecursively()
            internalDir.mkdirs()
        }
        val externalBase = appCtx.externalCacheDir
        if (externalBase != null) {
            val externalLocalDir = File(externalBase, "local_tts_audio")
            if (externalLocalDir.exists()) {
                externalLocalDir.deleteRecursively()
            }
        }
        LocalTtsSynthesis.clearCache(appCtx)

        // Phát broadcast IPC để tiến trình :tts_onnx giải phóng bộ nhớ model/cache
        runCatching {
            val intent = android.content.Intent(IntentAction.localTtsReloadModels).apply {
                setPackage(appCtx.packageName)
            }
            appCtx.sendBroadcast(intent)
        }
    }

    fun getLocalTtsAudioCacheSizeBytes(): Long {
        val internalDir = LocalTtsSynthesis.getCacheRoot(appCtx)
        val internalSize = if (internalDir.isDirectory) {
            internalDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            0L
        }
        val externalBase = appCtx.externalCacheDir
        val externalSize = if (externalBase != null) {
            val externalDir = File(externalBase, "local_tts_audio")
            if (externalDir.isDirectory) {
                externalDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                0L
            }
        } else {
            0L
        }
        return internalSize + externalSize
    }
}
