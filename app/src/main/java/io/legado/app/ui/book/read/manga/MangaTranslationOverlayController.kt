package io.legado.app.ui.book.read.manga

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.children
import io.legado.app.data.entities.Book
import io.legado.app.domain.gateway.QuickTranslationGateway
import android.graphics.RectF
import io.legado.app.domain.gateway.MangaOcrGateway
import io.legado.app.domain.gateway.MangaTextTranslationGateway
import io.legado.app.domain.manga.MangaBubbleRegion
import io.legado.app.domain.manga.MangaRect
import io.legado.app.domain.gateway.MangaTranslationCacheGateway
import io.legado.app.domain.manga.MangaOcrScript
import io.legado.app.domain.manga.MangaExportFormat
import io.legado.app.domain.manga.MangaExportManifest
import io.legado.app.domain.manga.MangaExportPage
import io.legado.app.domain.manga.MangaExportPlan
import io.legado.app.domain.manga.MangaTranslationRequest
import io.legado.app.domain.manga.MangaOverlayPage
import io.legado.app.domain.manga.MangaTranslationResult
import io.legado.app.domain.manga.MangaTranslationStage
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.domain.usecase.TranslateMangaPageUseCase
import io.legado.app.constant.FeatureFlags
import io.legado.app.ui.config.readMangaConfig.ReadMangaConfig
import io.legado.app.ui.config.translation.TranslationConfig
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.util.LinkedHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class MangaTranslationOverlayController(
    private val scope: CoroutineScope,
    private val translateMangaPage: TranslateMangaPageUseCase,
    private val quickTranslationGateway: QuickTranslationGateway,
    private val cacheGateway: MangaTranslationCacheGateway,
    private val onEditRequest: (String, MangaTranslationResult) -> Unit,
    private val bookProvider: () -> Book? = { null },
    private val ocrGateway: MangaOcrGateway? = null,
    private val translationGateway: MangaTextTranslationGateway? = null,
) {
    private val jobs = mutableMapOf<String, Job>()
    private val concurrency = Semaphore(2)
    private val overlays = mutableMapOf<String, WeakReference<MangaTranslationOverlay>>()
    private val pageOrder = linkedMapOf<String, Long>()
    private var nextPageOrder = 0L
    private val pages = object : LinkedHashMap<String, MangaOverlayPage>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, MangaOverlayPage>?,
        ): Boolean = size > 64
    }
    private val exportPages = object : LinkedHashMap<String, MangaExportPage>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, MangaExportPage>?,
        ): Boolean = size > 16
    }

    fun onImageReady(
        imageUrl: String,
        drawable: Drawable,
        imageView: ImageView,
        forceRetranslate: Boolean = false,
    ) {
        synchronized(pageOrder) {
            if (imageUrl !in pageOrder) pageOrder[imageUrl] = nextPageOrder++
        }
        val root = imageView.parent as? FrameLayout ?: return
        val overlay = root.children.filterIsInstance<MangaTranslationOverlay>().firstOrNull()
            ?: MangaTranslationOverlay(root.context).also { child ->
                root.addView(
                    child,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                )
            }
        overlay.imageView = imageView
        if (overlay.tag != imageUrl) {
            overlay.clearPage()
            overlay.tag = imageUrl
        }
        imageView.tag = imageUrl
        overlay.onTranslationClick = { result -> onEditRequest(imageUrl, result) }
        overlay.onTranslationMoved = { result, newBox -> updateTranslationBounds(imageUrl, result.region.id, newBox) }
        overlay.onManualRegionSelected = { screenRect -> processManualRegion(imageUrl, screenRect) }
        overlays[imageUrl] = WeakReference(overlay)
        val currentBook = bookProvider()
        val bookConfig = currentBook?.bookUrl?.let { ReadMangaConfig.getBookTranslationConfig(it) }
        val isTranslationActive = if (bookConfig != null) bookConfig.enabled else ReadMangaConfig.mangaTranslationEnabled

        if (!FeatureFlags.mangaTranslation || !isTranslationActive) {
            jobs.remove(imageUrl)?.cancel()
            overlay.clearPage()
            return
        }

        if (forceRetranslate) {
            synchronized(pages) { pages.remove(imageUrl) }
            synchronized(exportPages) { exportPages.remove(imageUrl) }
            overlay.clearPage()
        }

        val cachedPage = synchronized(pages) { pages[imageUrl] }
        if (cachedPage != null) {
            overlay.showPage(cachedPage)
            return
        } else {
            overlay.clearPage()
        }

        if (jobs[imageUrl]?.isActive == true) return
        jobs[imageUrl] = scope.launch {
            concurrency.withPermit {
                runCatching {
                    val bytes = withContext(Dispatchers.Default) { drawable.toOcrBytes() }
                    val script = bookConfig?.ocrScript ?: ReadMangaConfig.mangaTranslationScript.toOcrScript()
                    val targetLang = bookConfig?.targetLanguage
                        ?: TranslationConfig.llmTargetLanguage.takeIf { it.isNotBlank() && it != "zh" }
                        ?: TranslationConstants.TARGET_VIETNAMESE
                    val provider = bookConfig?.provider
                        ?: ReadMangaConfig.mangaTranslationProvider.takeIf { it.isNotBlank() }
                        ?: if (script == MangaOcrScript.CHINESE) TranslationConstants.PROVIDER_QUICK_TRANSLATOR else TranslationConfig.llmProvider
                    val verticalReading = bookConfig?.verticalReading ?: ReadMangaConfig.mangaTranslationVerticalReading
                    val promptHash = (bookConfig?.promptPresetId.orEmpty() + ":" + (bookConfig?.customPrompt?.hashCode() ?: 0))
                    val revision = providerRevision(provider, bookConfig?.aiModelId, promptHash)
                    val translatedPage = translateMangaPage.execute(
                        request = MangaTranslationRequest(
                            imageId = imageUrl,
                            imageBytes = bytes,
                            script = script,
                            verticalReading = verticalReading,
                            provider = provider,
                            targetLanguage = targetLang,
                            ocrVersion = OCR_VERSION,
                            providerModelPromptRevision = revision,
                            book = currentBook,
                            aiModelId = bookConfig?.aiModelId,
                            promptPresetId = bookConfig?.promptPresetId,
                            customPrompt = bookConfig?.customPrompt,
                        ),
                        force = forceRetranslate,
                        onProgress = { stage, current, total ->
                            overlay.post {
                                if (overlay.tag == imageUrl && imageView.tag == imageUrl) {
                                    overlay.showProgress(stage, current, total)
                                }
                            }
                        },
                        onPartialPage = { partialPage ->
                            synchronized(pages) { pages[imageUrl] = partialPage }
                            synchronized(exportPages) {
                                exportPages[imageUrl] = MangaExportPage(
                                    page = partialPage,
                                    sourceBytes = bytes,
                                )
                            }
                            overlay.post {
                                if (overlay.tag == imageUrl && imageView.tag == imageUrl &&
                                    FeatureFlags.mangaTranslation && isTranslationActive
                                ) {
                                    overlay.showPage(partialPage)
                                }
                            }
                        },
                    )
                    val page = withContext(Dispatchers.Default) {
                        translatedPage.withEstimatedBubbleStyles(bytes)
                    }
                    if (page != translatedPage) cacheGateway.write(page)
                    page to bytes
                }.onSuccess { (page, bytes) ->
                    synchronized(pages) { pages[imageUrl] = page }
                    synchronized(exportPages) {
                        exportPages[imageUrl] = MangaExportPage(page = page, sourceBytes = bytes)
                    }
                    overlay.post {
                        if (overlay.tag == imageUrl &&
                            imageView.tag == imageUrl &&
                            FeatureFlags.mangaTranslation &&
                            isTranslationActive
                        ) {
                            overlay.showPage(page)
                        }
                    }
                }.onFailure { error ->
                    overlay.post {
                        if (overlay.tag == imageUrl && imageView.tag == imageUrl) {
                            overlay.showError(error.localizedMessage ?: "Manga translation failed")
                        }
                    }
                }
            }
            jobs.remove(imageUrl)
        }
    }

    fun onImageRecycled(imageUrl: String, imageView: ImageView) {
        val root = imageView.parent as? FrameLayout
        root?.children?.filterIsInstance<MangaTranslationOverlay>()?.forEach { child ->
            child.clearPage()
            child.tag = null
        }
        overlays.remove(imageUrl)
    }

    fun cancelAll() {
        jobs.values.forEach(Job::cancel)
        jobs.clear()
    }

    fun clearPages() {
        cancelAll()
        synchronized(pages) { pages.clear() }
        synchronized(exportPages) { exportPages.clear() }
        overlays.values.forEach { it.get()?.clearPage() }
    }

    fun retranslatePage(imageUrl: String) {
        jobs.remove(imageUrl)?.cancel()
        synchronized(pages) { pages.remove(imageUrl) }
        synchronized(exportPages) { exportPages.remove(imageUrl) }
        val overlay = overlays[imageUrl]?.get()
        overlay?.clearPage()
        val imageView = overlay?.imageView ?: return
        val drawable = imageView.drawable ?: return
        onImageReady(imageUrl, drawable, imageView, forceRetranslate = true)
    }

    fun updateTranslation(imageUrl: String, updated: MangaTranslationResult) {
        val page = synchronized(pages) {
            val current = pages[imageUrl] ?: return
            current.copy(
                translations = current.translations.map { translation ->
                    if (translation.region.id == updated.region.id) updated else translation
                }.sortedBy { it.region.userAdjustedOrder ?: it.region.readingOrder },
            ).also { pages[imageUrl] = it }
        }
        overlays[imageUrl]?.get()?.showPage(page)
        synchronized(exportPages) {
            exportPages[imageUrl]?.let { current ->
                exportPages[imageUrl] = current.copy(page = page)
            }
        }
        scope.launch(Dispatchers.IO) { cacheGateway.write(page) }
    }

    fun deleteTranslation(imageUrl: String, regionId: String) {
        val page = synchronized(pages) {
            val current = pages[imageUrl] ?: return
            current.copy(
                translations = current.translations.filterNot { it.region.id == regionId }
            ).also { pages[imageUrl] = it }
        }
        overlays[imageUrl]?.get()?.showPage(page)
        synchronized(exportPages) {
            exportPages[imageUrl]?.let { current ->
                exportPages[imageUrl] = current.copy(page = page)
            }
        }
        scope.launch(Dispatchers.IO) { cacheGateway.write(page) }
    }

    fun updateTranslationBounds(imageUrl: String, regionId: String, newBoundingBox: MangaRect) {
        val page = synchronized(pages) {
            val current = pages[imageUrl] ?: return
            current.copy(
                translations = current.translations.map { translation ->
                    if (translation.region.id == regionId) {
                        translation.copy(
                            region = translation.region.copy(boundingBox = newBoundingBox),
                            userEdited = true,
                        )
                    } else translation
                }.sortedBy { it.region.userAdjustedOrder ?: it.region.readingOrder },
            ).also { pages[imageUrl] = it }
        }
        overlays[imageUrl]?.get()?.showPage(page)
        synchronized(exportPages) {
            exportPages[imageUrl]?.let { current ->
                exportPages[imageUrl] = current.copy(page = page)
            }
        }
        scope.launch(Dispatchers.IO) { cacheGateway.write(page) }
    }

    suspend fun buildExportPlan(baseName: String): MangaExportPlan {
        val items = synchronized(exportPages) {
            exportPages.entries
                .sortedBy { (imageUrl, _) ->
                    synchronized(pageOrder) { pageOrder[imageUrl] ?: Long.MAX_VALUE }
                }
                .map { it.value }
        }
        require(items.isNotEmpty()) { "No translated manga pages are ready to export" }
        val targetLang = TranslationConfig.llmTargetLanguage.takeIf { it.isNotBlank() && it != "zh" }
            ?: TranslationConstants.TARGET_VIETNAMESE
        val provider = ReadMangaConfig.mangaTranslationProvider.takeIf { it.isNotBlank() }
            ?: TranslationConfig.llmProvider
        return MangaExportPlan(
            baseName = baseName,
            pages = items,
            format = MangaExportFormat.CBZ,
            manifest = MangaExportManifest(
                sourceHashes = items.map { it.page.imageHash },
                ocrVersion = OCR_VERSION,
                providerModelPromptRevision = providerRevision(provider),
                targetLanguage = targetLang,
            ),
        )
    }

    private suspend fun providerRevision(provider: String, aiModelId: String? = null, promptHash: String = ""): String {
        return "$provider:${quickTranslationGateway.packVersion}:${aiModelId.orEmpty()}:$promptHash"
    }

    private fun Drawable.toOcrBytes(): ByteArray {
        val source = (this as? BitmapDrawable)?.bitmap ?: toBitmap()
        return ByteArrayOutputStream().use { output ->
            check(source.compress(Bitmap.CompressFormat.JPEG, 88, output)) {
                "Could not prepare manga image for OCR"
            }
            output.toByteArray()
        }
    }

    private fun MangaOverlayPage.withEstimatedBubbleStyles(sourceBytes: ByteArray): MangaOverlayPage {
        if (translations.isEmpty() || translations.all(MangaTranslationResult::userEdited)) return this
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return this
        var sampleSize = 1
        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 1_024) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            sourceBytes,
            0,
            sourceBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: return this
        return try {
            copy(
                translations = translations.map { translation ->
                    if (translation.userEdited) translation else {
                        val (bg, fg) = estimateBubbleStyle(
                            bitmap = bitmap,
                            left = translation.region.boundingBox.left / sampleSize,
                            top = translation.region.boundingBox.top / sampleSize,
                            right = translation.region.boundingBox.right / sampleSize,
                            bottom = translation.region.boundingBox.bottom / sampleSize,
                        )
                        translation.copy(
                            style = translation.style.copy(
                                backgroundColor = bg,
                                textColor = fg,
                            )
                        )
                    }
                }
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun estimateBubbleStyle(
        bitmap: Bitmap,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ): Pair<Long, Long> {
        val x0 = left.coerceIn(0, bitmap.width - 1)
        val y0 = top.coerceIn(0, bitmap.height - 1)
        val x1 = right.coerceIn(x0, bitmap.width - 1)
        val y1 = bottom.coerceIn(y0, bitmap.height - 1)

        val cornerPoints = listOf(
            Pair(x0, y0),
            Pair(x1, y0),
            Pair(x0, y1),
            Pair(x1, y1),
            Pair((x0 + x1) / 2, y0),
            Pair((x0 + x1) / 2, y1),
        )

        var darkCornerCount = 0
        for ((cx, cy) in cornerPoints) {
            val lum = Color.luminance(bitmap.getPixel(cx, cy))
            if (lum < 0.22f) {
                darkCornerCount++
            }
        }

        return if (darkCornerCount >= 5) {
            0xFF1E1E1EL to 0xFFF5F5F5L
        } else {
            0xFFFFFFFFL to 0xFF111111L
        }
    }

    private fun String.toOcrScript(): MangaOcrScript = runCatching {
        MangaOcrScript.valueOf(uppercase())
    }.getOrDefault(MangaOcrScript.CHINESE)

    private companion object {
        const val OCR_VERSION = "mnn-vbook-v2-spatial-bubble-2026-11"
        const val BORDER_SAMPLES = 12
    }

    fun startManualCrop(imageUrl: String? = null) {
        val targetUrl = imageUrl ?: synchronized(pageOrder) {
            overlays.entries.lastOrNull { it.value.get()?.isShown == true }?.key
                ?: overlays.keys.lastOrNull()
        } ?: return
        overlays[targetUrl]?.get()?.isCropSelectionMode = true
    }

    fun cancelManualCrop(imageUrl: String? = null) {
        val targetUrl = imageUrl ?: overlays.keys.lastOrNull() ?: return
        overlays[targetUrl]?.get()?.isCropSelectionMode = false
    }

    fun processManualRegion(
        imageUrl: String,
        screenRect: RectF,
    ) {
        val overlay = overlays[imageUrl]?.get() ?: return
        val imageView = overlay.imageView ?: return
        val drawable = imageView.drawable ?: return
        val currentPage = synchronized(pages) { pages[imageUrl] } ?: return
        val imageRect = overlay.mapScreenRectToImageRect(screenRect) ?: return
        if (imageRect.width < 8 || imageRect.height < 8) return

        val currentBook = bookProvider()
        val bookConfig = currentBook?.bookUrl?.let { ReadMangaConfig.getBookTranslationConfig(it) }
        val script = bookConfig?.ocrScript ?: ReadMangaConfig.mangaTranslationScript.toOcrScript()
        val provider = bookConfig?.provider
            ?: ReadMangaConfig.mangaTranslationProvider.takeIf { it.isNotBlank() }
            ?: if (script == MangaOcrScript.CHINESE) TranslationConstants.PROVIDER_QUICK_TRANSLATOR else TranslationConfig.llmProvider
        val targetLang = bookConfig?.targetLanguage
            ?: TranslationConfig.llmTargetLanguage.takeIf { it.isNotBlank() && it != "zh" }
            ?: TranslationConstants.TARGET_VIETNAMESE

        overlay.showProgress(MangaTranslationStage.OCR, 1, 1)

        scope.launch(Dispatchers.Default) {
            val fullBitmap = runCatching { drawable.toBitmap() }.getOrNull() ?: return@launch
            val cropW = imageRect.width.coerceAtMost(fullBitmap.width - imageRect.left)
            val cropH = imageRect.height.coerceAtMost(fullBitmap.height - imageRect.top)
            if (cropW <= 0 || cropH <= 0) return@launch

            val croppedBitmap = Bitmap.createBitmap(fullBitmap, imageRect.left, imageRect.top, cropW, cropH)
            val stream = ByteArrayOutputStream()
            croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val cropBytes = stream.toByteArray()
            croppedBitmap.recycle()

            val ocr = runCatching { ocrGateway?.recognize(cropBytes, script) }.getOrNull()
            val recognizedText = ocr?.blocks?.joinToString(" ") { it.text.trim() }?.trim().orEmpty()

            val translatedText = if (recognizedText.isNotBlank()) {
                withContext(Dispatchers.Main) {
                    overlay.showProgress(MangaTranslationStage.TRANSLATING, 1, 1)
                }
                runCatching {
                    translationGateway?.translate(
                        text = recognizedText,
                        provider = provider,
                        targetLanguage = targetLang,
                        book = currentBook,
                        aiModelId = bookConfig?.aiModelId,
                        customPrompt = bookConfig?.customPrompt,
                    )?.trim()
                }.getOrNull().orEmpty()
            } else ""

            val newRegionId = "manual-${System.currentTimeMillis()}"
            val newRegion = MangaBubbleRegion(
                id = newRegionId,
                blockIds = listOf(newRegionId),
                sourceText = recognizedText.ifBlank { "..." },
                boundingBox = imageRect,
                readingOrder = currentPage.translations.size,
                userAdjustedOrder = currentPage.translations.size,
            )
            val newResult = MangaTranslationResult(
                region = newRegion,
                translatedText = translatedText.ifBlank { recognizedText },
                userEdited = true,
                dependencyHash = "manual",
            )

            val updatedPage = synchronized(pages) {
                val current = pages[imageUrl] ?: currentPage
                current.copy(
                    translations = (current.translations.filterNot { it.region.id == newRegionId } + newResult)
                        .sortedBy { it.region.userAdjustedOrder ?: it.region.readingOrder }
                ).also { pages[imageUrl] = it }
            }

            withContext(Dispatchers.Main) {
                overlay.showPage(updatedPage)
                if (recognizedText.isBlank()) {
                    onEditRequest(imageUrl, newResult)
                }
            }

            scope.launch(Dispatchers.IO) {
                cacheGateway.write(updatedPage)
            }
        }
    }
}
