package io.legado.app.model.translation

import io.legado.app.ui.config.translation.TranslationConfig
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicLong

internal object HachimiOnnxRuntimeCoordinator {
    val accessMutex = Mutex()

    private val modelGeneration = AtomicLong(0L)
    @Volatile private var activeModelId: String? = null

    fun currentGeneration(): Long = modelGeneration.get()

    fun currentModelId(): String {
        val configured = runCatching { TranslationConfig.nmtActiveModelId }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: HachimiOnnxModelRegistry.DEFAULT_MODEL_ID
        val current = activeModelId
        if (current == null || current != configured) {
            activeModelId = configured
            markModelChanged()
            return configured
        }
        return current
    }

    fun setActiveModelId(modelId: String) {
        if (activeModelId != modelId) {
            activeModelId = modelId
            runCatching { TranslationConfig.nmtActiveModelId = modelId }
            markModelChanged()
        }
    }

    /** A successful reinstall invalidates existing sessions even when the model id is unchanged. */
    fun activateInstalledModel(modelId: String) {
        activeModelId = modelId
        runCatching { TranslationConfig.nmtActiveModelId = modelId }
        markModelChanged()
    }

    fun markModelChanged(): Long = modelGeneration.incrementAndGet()
}
