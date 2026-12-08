package io.legado.app.ui.widget.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import io.legado.app.domain.usecase.TranslateDynamicUiTextUseCase
import io.legado.app.domain.usecase.containsCjk
import org.koin.core.context.GlobalContext
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Oriental Thread-Bound Book Cover Renderer.
 * Renders vertical calligraphy title and author inside designated boxes on a classical thread-bound book background.
 * Uses 2D Proportional Auto-Fit with Safe Insets to guarantee text never overflows borders
 * and maintains optimal classical optical proportions (not too big, not too small).
 */
object OrientalCoverRenderer {

    // Relative bounding box coordinates based on 659 x 1024 template image
    // Inner Safe Box (Title): X in [414, 538] / 659, Y in [116, 608] / 1024
    const val TITLE_BOX_LEFT_RATIO = 414f / 659f
    const val TITLE_BOX_RIGHT_RATIO = 538f / 659f
    const val TITLE_BOX_TOP_RATIO = 116f / 1024f
    const val TITLE_BOX_BOTTOM_RATIO = 608f / 1024f

    // Inner Safe Box (Author): X in [573, 620] / 659, Y in [548, 814] / 1024
    const val AUTHOR_BOX_LEFT_RATIO = 573f / 659f
    const val AUTHOR_BOX_RIGHT_RATIO = 620f / 659f
    const val AUTHOR_BOX_TOP_RATIO = 548f / 1024f
    const val AUTHOR_BOX_BOTTOM_RATIO = 814f / 1024f

    private const val FONT_VIETNAMESE = "font/Charm-Bold.ttf"
    private const val FONT_CHINESE = "font/MaShanZheng-Regular.ttf"
    private const val COVER_TEMPLATE_ASSET = "covers/cover_oriental_thread_bound.jpg"

    @Volatile
    private var cachedVietnameseTypeface: Typeface? = null

    @Volatile
    private var cachedChineseTypeface: Typeface? = null

    @Volatile
    private var cachedBackgroundBitmap: Bitmap? = null

    private fun getVietnameseTypeface(context: Context): Typeface {
        cachedVietnameseTypeface?.let { return it }
        val tf = runCatching {
            Typeface.createFromAsset(context.assets, FONT_VIETNAMESE)
        }.getOrElse { Typeface.SERIF }
        cachedVietnameseTypeface = tf
        return tf
    }

    private fun getChineseTypeface(context: Context): Typeface {
        cachedChineseTypeface?.let { return it }
        val tf = runCatching {
            Typeface.createFromAsset(context.assets, FONT_CHINESE)
        }.getOrElse { Typeface.SERIF }
        cachedChineseTypeface = tf
        return tf
    }

    fun getBackgroundBitmap(context: Context): Bitmap? {
        cachedBackgroundBitmap?.let { if (!it.isRecycled) return it }
        val bmp = runCatching {
            context.assets.open(COVER_TEMPLATE_ASSET).use { input: InputStream ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull()
        cachedBackgroundBitmap = bmp
        return bmp
    }

    /**
     * Resolves the effective title for cover display, checking UI translation memory cache if the raw name has CJK.
     */
    fun getEffectiveDisplayName(rawName: String?): String {
        if (rawName.isNullOrBlank()) return ""
        val trimmed = rawName.trim()
        if (trimmed.containsCjk()) {
            val useCase = runCatching { GlobalContext.get().get<TranslateDynamicUiTextUseCase>() }.getOrNull()
            val cached = useCase?.peekCachedTranslation(trimmed)
            if (!cached.isNullOrBlank()) return cached
        }
        return trimmed
    }

    /**
     * Resolves the effective author for cover display, checking UI translation memory cache if author has CJK.
     */
    fun getEffectiveDisplayAuthor(rawAuthor: String?): String {
        if (rawAuthor.isNullOrBlank()) return ""
        val trimmed = rawAuthor.trim()
        if (trimmed.containsCjk()) {
            val useCase = runCatching { GlobalContext.get().get<TranslateDynamicUiTextUseCase>() }.getOrNull()
            val cached = useCase?.peekCachedTranslation(trimmed)
            if (!cached.isNullOrBlank()) return cached
        }
        return trimmed
    }

    /**
     * Draw vertical calligraphy text for title and author on top of the given canvas.
     */
    fun draw(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        rawName: String?,
        rawAuthor: String?,
    ) {
        val title = getEffectiveDisplayName(rawName)
        val author = getEffectiveDisplayAuthor(rawAuthor)

        if (title.isBlank() && author.isBlank()) return

        // 1. Draw Title in Big Box
        if (title.isNotBlank()) {
            drawTitleInBigBox(context, canvas, width, height, title)
        }

        // 2. Draw Author in Small Box
        if (author.isNotBlank()) {
            drawAuthorInSmallBox(context, canvas, width, height, author)
        }
    }

    private fun drawTitleInBigBox(
        context: Context,
        canvas: Canvas,
        viewWidth: Float,
        viewHeight: Float,
        title: String,
    ) {
        val isCjk = title.containsCjk()
        val typeface = if (isCjk) getChineseTypeface(context) else getVietnameseTypeface(context)

        val innerLeft = viewWidth * TITLE_BOX_LEFT_RATIO
        val innerRight = viewWidth * TITLE_BOX_RIGHT_RATIO
        val innerTop = viewHeight * TITLE_BOX_TOP_RATIO
        val innerBottom = viewHeight * TITLE_BOX_BOTTOM_RATIO
        val innerWidth = innerRight - innerLeft
        val innerHeight = innerBottom - innerTop

        // Split tokens
        val tokens = if (isCjk) {
            title.map { it.toString() }
        } else {
            title.split(Regex("\\s+")).filter { it.isNotBlank() }
        }

        if (tokens.isEmpty()) return

        // Single column vs Two columns
        // For titles <= 4 words: 1 single column looks prominent, elegant and commanding
        // For titles > 4 words: 2 columns in traditional RTL order (column 0 right, column 1 left)
        val useTwoColumns = tokens.size > 4
        val columns: List<List<String>> = if (useTwoColumns) {
            val half = (tokens.size + 1) / 2
            listOf(tokens.take(half), tokens.drop(half))
        } else {
            listOf(tokens)
        }

        val colCount = columns.size
        val gutter = if (colCount > 1) innerWidth * 0.12f else 0f
        val colWidth = (innerWidth - gutter * (colCount - 1)) / colCount

        val maxAllowedWordWidth = colWidth * 0.78f
        val maxAllowedBlockHeight = innerHeight * 0.75f

        // Initial search size scaled to viewHeight
        val startSize = if (colCount == 1) viewHeight * (50f / 1024f) else viewHeight * (26f / 1024f)
        val minSize = viewHeight * (10f / 1024f)

        val paint = TextPaint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
            color = Color.rgb(245, 238, 220) // Warm ivory
            setShadowLayer(3f, 1.5f, 1.5f, Color.argb(160, 0, 0, 0))
        }

        // 2D Fitting search: find maximum size that satisfies width and height constraints
        var chosenSize = minSize
        var testSize = startSize
        while (testSize >= minSize) {
            paint.textSize = testSize
            var fits = true
            for (col in columns) {
                for (token in col) {
                    if (paint.measureText(token) > maxAllowedWordWidth) {
                        fits = false
                        break
                    }
                }
                if (!fits) break
                val minColHeight = col.size * testSize * 1.15f
                if (minColHeight > maxAllowedBlockHeight) {
                    fits = false
                    break
                }
            }
            if (fits) {
                chosenSize = testSize
                break
            }
            testSize -= 1.0f
        }
        paint.textSize = chosenSize

        // Vertical step spacing for balanced optical proportion (filling ~65% of inner height)
        val tallestCount = columns.maxOf { it.size }
        val stepY = if (tallestCount <= 1) {
            0f
        } else {
            val idealSpan = innerHeight * 0.65f
            val rawStep = idealSpan / (tallestCount - 1)
            rawStep.coerceIn(chosenSize * 1.35f, chosenSize * 2.30f)
        }

        val titleCenterY = innerTop + innerHeight * 0.5f

        val fontMetrics = paint.fontMetrics
        val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) / 2f

        for (colIdx in columns.indices) {
            val col = columns[colIdx]
            if (col.isEmpty()) continue

            val colCenterX = if (colCount == 1) {
                innerLeft + innerWidth * 0.5f
            } else if (colIdx == 0) {
                innerRight - colWidth * 0.5f // Right column
            } else {
                innerLeft + colWidth * 0.5f  // Left column
            }

            val colSpanHeight = if (col.size > 1) (col.size - 1) * stepY else 0f
            val colStartY = if (col.size > 1) titleCenterY - colSpanHeight * 0.5f else titleCenterY

            for (i in col.indices) {
                val token = col[i]
                val curY = if (col.size > 1) colStartY + i * stepY else titleCenterY
                canvas.drawText(token, colCenterX, curY + baselineOffset, paint)
            }
        }
    }

    private fun drawAuthorInSmallBox(
        context: Context,
        canvas: Canvas,
        viewWidth: Float,
        viewHeight: Float,
        author: String,
    ) {
        val isCjk = author.containsCjk()
        val typeface = if (isCjk) getChineseTypeface(context) else getVietnameseTypeface(context)

        val innerLeft = viewWidth * AUTHOR_BOX_LEFT_RATIO
        val innerRight = viewWidth * AUTHOR_BOX_RIGHT_RATIO
        val innerTop = viewHeight * AUTHOR_BOX_TOP_RATIO
        val innerBottom = viewHeight * AUTHOR_BOX_BOTTOM_RATIO
        val innerWidth = innerRight - innerLeft
        val innerHeight = innerBottom - innerTop

        val tokens = if (isCjk) {
            author.map { it.toString() }
        } else {
            author.split(Regex("\\s+")).filter { it.isNotBlank() }
        }

        if (tokens.isEmpty()) return

        val maxAllowedWordWidth = innerWidth * 0.78f
        val maxAllowedBlockHeight = innerHeight * 0.72f

        val startSize = viewHeight * (22f / 1024f)
        val minSize = viewHeight * (9f / 1024f)

        val paint = TextPaint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
            color = Color.rgb(245, 238, 220) // Warm ivory
            setShadowLayer(2f, 1f, 1f, Color.argb(160, 0, 0, 0))
        }

        var chosenSize = minSize
        var testSize = startSize
        while (testSize >= minSize) {
            paint.textSize = testSize
            var fits = true
            for (token in tokens) {
                if (paint.measureText(token) > maxAllowedWordWidth) {
                    fits = false
                    break
                }
            }
            if (fits && (tokens.size * testSize * 1.15f <= maxAllowedBlockHeight)) {
                chosenSize = testSize
                break
            }
            testSize -= 1.0f
        }
        paint.textSize = chosenSize

        val authorCount = tokens.size
        val stepY = if (authorCount <= 1) {
            0f
        } else {
            val idealSpan = innerHeight * 0.65f
            val rawStep = idealSpan / (authorCount - 1)
            rawStep.coerceIn(chosenSize * 1.30f, chosenSize * 2.20f)
        }

        val authorCenterX = innerLeft + innerWidth * 0.5f
        val authorCenterY = innerTop + innerHeight * 0.5f
        val spanHeight = if (authorCount > 1) (authorCount - 1) * stepY else 0f
        val startY = if (authorCount > 1) authorCenterY - spanHeight * 0.5f else authorCenterY

        val fontMetrics = paint.fontMetrics
        val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) / 2f

        for (i in tokens.indices) {
            val token = tokens[i]
            val curY = if (authorCount > 1) startY + i * stepY else authorCenterY
            canvas.drawText(token, authorCenterX, curY + baselineOffset, paint)
        }
    }
}
