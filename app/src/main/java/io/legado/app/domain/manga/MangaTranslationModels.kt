package io.legado.app.domain.manga

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.TranslationConstants
import java.security.MessageDigest

enum class MangaOcrScript { LATIN, CHINESE, JAPANESE, KOREAN }

fun String.toMangaOcrScript(): MangaOcrScript = runCatching {
    MangaOcrScript.valueOf(uppercase())
}.getOrDefault(MangaOcrScript.CHINESE)

enum class MangaTextOrientation { HORIZONTAL, VERTICAL }

enum class MangaTranslationStage { HASHING, OCR, ORDERING, TRANSLATING, COMPLETE }

@Stable
data class MangaPoint(val x: Int, val y: Int)

@Stable
data class MangaRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val centerX: Int get() = left + width / 2
    val centerY: Int get() = top + height / 2

    fun union(other: MangaRect): MangaRect = MangaRect(
        minOf(left, other.left),
        minOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )
}

@Stable
data class MangaTextBlock(
    val id: String,
    val text: String,
    val polygon: List<MangaPoint>,
    val boundingBox: MangaRect,
    val confidence: Float,
    val orientation: MangaTextOrientation,
    val readingOrder: Int = 0,
    val script: MangaOcrScript,
)

@Stable
data class MangaBubbleRegion(
    val id: String,
    val blockIds: List<String>,
    val sourceText: String,
    val boundingBox: MangaRect,
    val readingOrder: Int,
    val userAdjustedOrder: Int? = null,
)

@Stable
data class MangaOverlayStyle(
    val textColor: Long = 0xFF111111,
    val backgroundColor: Long = 0xEFFFFFFF,
    val textSizeSp: Float = 16f,
    val alignment: String = "center",
)

@Stable
data class MangaTranslationResult(
    val region: MangaBubbleRegion,
    val translatedText: String,
    val style: MangaOverlayStyle = MangaOverlayStyle(),
    val userEdited: Boolean = false,
    val dependencyHash: String = "",
)

@Stable
data class MangaOverlayPage(
    val imageId: String,
    val imageHash: String,
    val cacheKey: String,
    val width: Int,
    val height: Int,
    val blocks: List<MangaTextBlock>,
    val translations: List<MangaTranslationResult>,
    val createdAt: Long = System.currentTimeMillis(),
)

@Stable
data class MangaExportManifest(
    val schemaVersion: Int = 1,
    val sourceHashes: List<String>,
    val ocrVersion: String,
    val providerModelPromptRevision: String,
    val targetLanguage: String,
    val exportedAt: Long = System.currentTimeMillis(),
)

enum class MangaExportFormat { IMAGE_SET, CBZ, PDF }

data class MangaExportPage(
    val page: MangaOverlayPage,
    val sourceBytes: ByteArray,
)

data class MangaExportPlan(
    val baseName: String,
    val pages: List<MangaExportPage>,
    val format: MangaExportFormat,
    val manifest: MangaExportManifest,
) {
    fun validate() {
        require(baseName.isNotBlank()) { "Manga export name is empty" }
        require(pages.isNotEmpty()) { "Manga export has no pages" }
        require(pages.map { it.page.imageHash }.distinct().size == pages.size) {
            "Manga export contains duplicate source pages"
        }
        pages.forEach { item ->
            require(item.sourceBytes.isNotEmpty()) { "Manga source image is empty" }
            require(mangaImageHash(item.sourceBytes) == item.page.imageHash) {
                "Manga source image changed after translation"
            }
        }
        require(manifest.sourceHashes == pages.map { it.page.imageHash }) {
            "Manga export manifest does not match source pages"
        }
    }

    fun outputFileName(): String = safeMangaExportName(baseName) + when (format) {
        MangaExportFormat.IMAGE_SET -> ""
        MangaExportFormat.CBZ -> ".cbz"
        MangaExportFormat.PDF -> ".pdf"
    }
}

fun safeMangaExportName(value: String): String = value.trim()
    .replace(Regex("[\\\\/:*?\"<>|]+"), "_")
    .trim('.', ' ')
    .ifBlank { "manga-translation" }

data class MangaTranslationRequest(
    val imageId: String,
    val imageBytes: ByteArray,
    val script: MangaOcrScript,
    val verticalReading: Boolean,
    val provider: String,
    val targetLanguage: String,
    val ocrVersion: String,
    val providerModelPromptRevision: String,
    val book: Book? = null,
    val aiModelId: String? = null,
    val promptPresetId: String? = null,
    val customPrompt: String? = null,
)

fun mangaImageHash(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
    .digest(bytes)
    .joinToString("") { "%02x".format(it) }

fun mangaTranslationCacheKey(
    imageHash: String,
    script: MangaOcrScript,
    ocrVersion: String,
    provider: String,
    providerModelPromptRevision: String,
    targetLanguage: String,
): String = MessageDigest.getInstance("SHA-256")
    .digest(
        listOf(
            imageHash,
            script.name,
            ocrVersion,
            provider,
            providerModelPromptRevision.takeUnless {
                provider == TranslationConstants.PROVIDER_APP_AI
            }.orEmpty(),
            targetLanguage,
        ).joinToString("\u0000").toByteArray()
    )
    .joinToString("") { "%02x".format(it) }

object MangaReadingOrder {
    fun order(
        blocks: List<MangaTextBlock>,
        verticalReading: Boolean,
    ): List<MangaTextBlock> {
        if (blocks.size <= 1) return blocks.mapIndexed { index, block ->
            block.copy(readingOrder = index)
        }
        val medianHeight = blocks.map { it.boundingBox.height.coerceAtLeast(1) }
            .sorted()
            .let { it[it.size / 2] }
        val rowTolerance = (medianHeight * 0.6f).toInt().coerceAtLeast(8)
        val comparator = if (verticalReading) {
            compareByDescending<MangaTextBlock> { it.boundingBox.centerX / rowTolerance }
                .thenBy { it.boundingBox.top }
                .thenByDescending { it.boundingBox.right }
        } else {
            compareBy<MangaTextBlock> { it.boundingBox.centerY / rowTolerance }
                .thenBy { it.boundingBox.left }
                .thenBy { it.boundingBox.top }
        }
        return blocks.sortedWith(comparator).mapIndexed { index, block ->
            block.copy(readingOrder = index)
        }
    }

    fun groupIntoBubbles(blocks: List<MangaTextBlock>): List<MangaBubbleRegion> {
        if (blocks.isEmpty()) return emptyList()
        val n = blocks.size
        val parent = IntArray(n) { it }

        fun find(i: Int): Int {
            var root = i
            while (root != parent[root]) {
                root = parent[root]
            }
            var curr = i
            while (curr != root) {
                val next = parent[curr]
                parent[curr] = root
                curr = next
            }
            return root
        }

        fun union(i: Int, j: Int) {
            val rootI = find(i)
            val rootJ = find(j)
            if (rootI != rootJ) {
                parent[rootI] = rootJ
            }
        }

        // Connect lines that spatially belong to the same speech bubble
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                if (belongsToSameBubble(
                        blocks[i].boundingBox,
                        blocks[j].boundingBox,
                        blocks[i].orientation,
                        blocks[j].orientation,
                    )
                ) {
                    union(i, j)
                }
            }
        }

        val components = mutableMapOf<Int, MutableList<MangaTextBlock>>()
        for (i in 0 until n) {
            val root = find(i)
            components.getOrPut(root) { mutableListOf() }.add(blocks[i])
        }

        val sortedComponents = components.values.sortedBy { group ->
            group.minOfOrNull { it.readingOrder } ?: 0
        }

        return sortedComponents.mapIndexed { index, group ->
            // For Japanese/vertical text in Manga, lines inside a speech bubble are read right-to-left
            val sortedGroup = if (group.any { it.orientation == MangaTextOrientation.VERTICAL }) {
                group.sortedWith(
                    compareByDescending<MangaTextBlock> { it.boundingBox.right }
                        .thenBy { it.boundingBox.top }
                )
            } else {
                group.sortedWith(
                    compareBy<MangaTextBlock> { it.boundingBox.top }
                        .thenBy { it.boundingBox.left }
                )
            }

            val combinedText = buildString {
                var lastLine = ""
                sortedGroup.forEach { b ->
                    val clean = deduplicateConsecutiveWords(b.text.trim())
                    if (clean.isNotBlank() && clean != lastLine) {
                        if (isNotEmpty()) append(" ")
                        append(clean)
                        lastLine = clean
                    }
                }
            }.trim()

            val unionBounds = sortedGroup.drop(1).fold(sortedGroup.first().boundingBox) { bounds, block ->
                bounds.union(block.boundingBox)
            }

            MangaBubbleRegion(
                id = "bubble-$index-${group.first().id}",
                blockIds = sortedGroup.map(MangaTextBlock::id),
                sourceText = combinedText,
                boundingBox = unionBounds,
                readingOrder = index,
            )
        }
    }

    private fun deduplicateConsecutiveWords(raw: String): String {
        if (raw.length < 4) return raw
        val trimmed = raw.trim()
        val mid = trimmed.length / 2
        if (trimmed.length % 2 == 0 && trimmed.substring(0, mid) == trimmed.substring(mid)) {
            return trimmed.substring(0, mid)
        }
        return trimmed.replace(Regex("""(.{2,10})\1+"""), "$1")
    }

    private fun belongsToSameBubble(
        first: MangaRect,
        second: MangaRect,
        firstOri: MangaTextOrientation = MangaTextOrientation.HORIZONTAL,
        secondOri: MangaTextOrientation = MangaTextOrientation.HORIZONTAL,
    ): Boolean {
        // Vertical text handling (Japanese tate-gaki columns placed side-by-side)
        if (firstOri == MangaTextOrientation.VERTICAL && secondOri == MangaTextOrientation.VERTICAL) {
            val verticalOverlap = minOf(first.bottom, second.bottom) - maxOf(first.top, second.top)
            val minHeight = minOf(first.height, second.height).coerceAtLeast(1)
            val maxHeight = maxOf(first.height, second.height).coerceAtLeast(1)

            val centerDeltaY = kotlin.math.abs(first.centerY - second.centerY)
            val isAlignedY = centerDeltaY <= (maxHeight * 0.70f)
            val vOverlapRatio = if (verticalOverlap > 0) verticalOverlap.toFloat() / minHeight else 0f
            val hasAcceptableVerticalOverlap = vOverlapRatio >= 0.15f || isAlignedY

            val horizontalGap = maxOf(0, maxOf(first.left, second.left) - minOf(first.right, second.right))
            val minWidth = minOf(first.width, second.width).coerceAtLeast(1)
            val isHorizontallyAdjacent = horizontalGap <= minOf(28, (minWidth * 0.95f).toInt() + 2).coerceAtLeast(10)

            return hasAcceptableVerticalOverlap && isHorizontallyAdjacent
        }

        if (firstOri != secondOri) {
            // Mixed orientation or 1-character box misclassified
            val gapX = maxOf(0, maxOf(first.left, second.left) - minOf(first.right, second.right))
            val gapY = maxOf(0, maxOf(first.top, second.top) - minOf(first.bottom, second.bottom))
            return gapX <= 28 && gapY <= 28
        }

        // Standard Horizontal text handling (Connected components in speech balloon)
        val horizontalOverlap = minOf(first.right, second.right) - maxOf(first.left, second.left)
        val minWidth = minOf(first.width, second.width).coerceAtLeast(1)
        val maxWidth = maxOf(first.width, second.width).coerceAtLeast(1)
        val verticalGap = maxOf(0, maxOf(first.top, second.top) - minOf(first.bottom, second.bottom))
        val minHeight = minOf(first.height, second.height).coerceAtLeast(1)

        // Lines must be vertically adjacent inside speech bubble (gap should not exceed font height or 24px)
        val isVerticallyAdjacent = verticalGap <= maxOf(24, (minHeight * 0.95f).toInt())
        if (!isVerticallyAdjacent) return false

        // Horizontal alignment within the bubble:
        // 1. Partial horizontal overlap
        val overlapRatio = if (horizontalOverlap > 0) horizontalOverlap.toFloat() / minWidth else 0f
        // 2. Centers are aligned within balloon
        val centerDeltaX = kotlin.math.abs(first.centerX - second.centerX)
        val isAlignedX = centerDeltaX <= (maxWidth * 0.65f)
        // 3. Short word (e.g. "Ordermaids", "20XX") within the horizontal span of the longer line
        val marginX = (minHeight * 0.8f).toInt().coerceAtLeast(16)
        val isWithinSpan = (first.left >= second.left - marginX && first.right <= second.right + marginX) ||
                (second.left >= first.left - marginX && second.right <= first.right + marginX)

        return (overlapRatio >= 0.15f || isAlignedX || isWithinSpan)
    }
}
