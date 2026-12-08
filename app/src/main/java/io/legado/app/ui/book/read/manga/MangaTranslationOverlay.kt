package io.legado.app.ui.book.read.manga

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.ImageView
import io.legado.app.domain.manga.MangaOverlayPage
import io.legado.app.domain.manga.MangaRect
import io.legado.app.domain.manga.MangaTranslationResult
import io.legado.app.domain.manga.MangaTranslationStage
import io.legado.app.ui.book.manga.recyclerview.WebtoonRecyclerView
import kotlin.math.hypot
import kotlin.math.max

class MangaTranslationOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    var imageView: ImageView? = null
    var onManualRegionSelected: ((RectF) -> Unit)? = null
    var onTranslationMoved: ((MangaTranslationResult, MangaRect) -> Unit)? = null

    var isCropSelectionMode: Boolean = false
        set(value) {
            field = value
            if (!value) {
                selectionRect = null
                isDraggingCrop = false
            }
            isClickable = value || onTranslationClick != null
            invalidate()
        }

    private var cropStartX = 0f
    private var cropStartY = 0f
    private var isDraggingCrop = false
    private var selectionRect: RectF? = null

    private var isDraggingBubble = false
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var initialBubbleBox: MangaRect? = null
    private var activeDragBox: MangaRect? = null

    private var downEmptyX = 0f
    private var downEmptyY = 0f
    private var longPressRunnable: Runnable? = null
    private var isLongPressTriggered = false

    private val scaledTouchSlop by lazy {
        ViewConfiguration.get(context).scaledTouchSlop
    }

    private val cropBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1976D2")
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * resources.displayMetrics.density
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val cropFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#332196F3")
        style = Paint.Style.FILL
    }

    private val cropHandlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1565C0")
        style = Paint.Style.FILL
    }

    private val dragHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E88E5")
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * resources.displayMetrics.density
        pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        longPressRunnable?.let { removeCallbacks(it) }
        longPressRunnable = null
    }

    override fun onDetachedFromWindow() {
        cancelLongPress()
        super.onDetachedFromWindow()
    }

    private fun findWebtoonRecyclerView(): WebtoonRecyclerView? {
        var current: android.view.ViewParent? = parent
        while (current != null) {
            if (current is WebtoonRecyclerView) {
                return current
            }
            current = current.parent
        }
        return null
    }

    private fun getImageScales(): Pair<Float, Float> {
        val targetImage = imageView ?: return 1f to 1f
        val currentPage = page ?: return 1f to 1f
        val drawMatrix = getDrawMatrix(targetImage, currentPage)
        val matrixValues = FloatArray(9)
        drawMatrix.getValues(matrixValues)
        val sx = matrixValues[Matrix.MSCALE_X].takeIf { it > 0.001f } ?: 1.0f
        val sy = matrixValues[Matrix.MSCALE_Y].takeIf { it > 0.001f } ?: 1.0f
        return sx to sy
    }

    fun mapScreenRectToImageRect(screenRect: RectF): MangaRect? {
        val targetImage = imageView ?: return null
        val currentPage = page ?: return null
        val drawMatrix = getDrawMatrix(targetImage, currentPage)
        val inverse = Matrix()
        if (!drawMatrix.invert(inverse)) return null
        val offsetLeft = (targetImage.left + targetImage.paddingLeft).toFloat()
        val offsetTop = (targetImage.top + targetImage.paddingTop).toFloat()
        val relativeRect = RectF(
            screenRect.left - offsetLeft,
            screenRect.top - offsetTop,
            screenRect.right - offsetLeft,
            screenRect.bottom - offsetTop
        )
        val mapped = RectF()
        inverse.mapRect(mapped, relativeRect)
        val dWidth = targetImage.drawable?.intrinsicWidth?.takeIf { it > 0 } ?: currentPage.width
        val dHeight = targetImage.drawable?.intrinsicHeight?.takeIf { it > 0 } ?: currentPage.height
        val left = mapped.left.toInt().coerceIn(0, dWidth)
        val top = mapped.top.toInt().coerceIn(0, dHeight)
        val right = mapped.right.toInt().coerceIn(left + 1, dWidth)
        val bottom = mapped.bottom.toInt().coerceIn(top + 1, dHeight)
        return MangaRect(left, top, right, bottom)
    }

    var onTranslationClick: ((MangaTranslationResult) -> Unit)? = null
        set(value) {
            field = value
            isClickable = value != null
        }
    private var page: MangaOverlayPage? = null
    private var progressText: String? = null
    private var errorText: String? = null

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(17, 17, 17)
        textAlign = Paint.Align.CENTER
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.CENTER
    }

    init {
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun showProgress(stage: MangaTranslationStage, current: Int, total: Int) {
        progressText = if (total > 0) "${stage.name.lowercase()} ${current.coerceAtMost(total)}/$total" else {
            stage.name.lowercase()
        }
        errorText = null
        invalidate()
    }

    fun showPage(value: MangaOverlayPage) {
        page = value
        progressText = null
        errorText = null
        invalidate()
    }

    fun showError(message: String) {
        progressText = null
        errorText = message
        invalidate()
    }

    fun clearPage() {
        page = null
        progressText = null
        errorText = null
        invalidate()
    }

    private fun getDrawMatrix(targetImage: ImageView, page: MangaOverlayPage): Matrix {
        val matrix = Matrix()
        val drawable = targetImage.drawable
        val dWidth = drawable?.intrinsicWidth?.takeIf { it > 0 } ?: page.width
        val dHeight = drawable?.intrinsicHeight?.takeIf { it > 0 } ?: page.height
        val vWidth = targetImage.width - targetImage.paddingLeft - targetImage.paddingRight
        val vHeight = targetImage.height - targetImage.paddingTop - targetImage.paddingBottom

        if (dWidth <= 0 || dHeight <= 0 || vWidth <= 0 || vHeight <= 0) {
            matrix.set(targetImage.imageMatrix)
            return matrix
        }

        when (targetImage.scaleType) {
            ImageView.ScaleType.FIT_XY -> {
                matrix.setScale(vWidth.toFloat() / dWidth, vHeight.toFloat() / dHeight)
            }
            else -> {
                val currentMatrix = targetImage.imageMatrix
                if (currentMatrix != null && !currentMatrix.isIdentity) {
                    matrix.set(currentMatrix)
                } else {
                    val scale = minOf(vWidth.toFloat() / dWidth, vHeight.toFloat() / dHeight)
                    val dx = (vWidth - dWidth * scale) * 0.5f
                    val dy = (vHeight - dHeight * scale) * 0.5f
                    matrix.setScale(scale, scale)
                    matrix.postTranslate(dx, dy)
                }
            }
        }
        return matrix
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentPage = page
        val targetImage = imageView
        if (currentPage != null && targetImage != null) {
            val drawMatrix = getDrawMatrix(targetImage, currentPage)
            canvas.save()
            canvas.translate(
                (targetImage.left + targetImage.paddingLeft).toFloat(),
                (targetImage.top + targetImage.paddingTop).toFloat(),
            )
            canvas.concat(drawMatrix)

            val matrixValues = FloatArray(9)
            drawMatrix.getValues(matrixValues)
            val scaleX = matrixValues[Matrix.MSCALE_X].takeIf { it > 0.001f } ?: 1.0f

            drawPageTranslations(canvas, currentPage, scaleX)
            canvas.restore()
        }
        val sel = selectionRect
        if (isCropSelectionMode && sel != null && sel.width() > 4f && sel.height() > 4f) {
            canvas.drawRect(sel, cropFillPaint)
            canvas.drawRect(sel, cropBorderPaint)
            val handleRadius = 4f * resources.displayMetrics.density
            canvas.drawCircle(sel.left, sel.top, handleRadius, cropHandlePaint)
            canvas.drawCircle(sel.right, sel.top, handleRadius, cropHandlePaint)
            canvas.drawCircle(sel.left, sel.bottom, handleRadius, cropHandlePaint)
            canvas.drawCircle(sel.right, sel.bottom, handleRadius, cropHandlePaint)
        }
        val err = errorText
        if (!err.isNullOrBlank()) drawStatus(canvas, err, true)
    }

    private data class RenderBubble(
        val translation: MangaTranslationResult,
        val rect: RectF,
        val lines: List<String>,
        val textSize: Float,
    )

    private fun computeBubbleRect(
        box: io.legado.app.domain.manga.MangaRect,
        pageW: Float,
        pageH: Float,
    ): RectF {
        var bLeft = box.left.toFloat()
        var bTop = box.top.toFloat()
        var bRight = box.right.toFloat()
        var bBottom = box.bottom.toFloat()

        val rawWidth = (bRight - bLeft).coerceAtLeast(1f)
        val rawHeight = (bBottom - bTop).coerceAtLeast(1f)

        val minWidthForHorizontal = if (rawWidth < rawHeight * 0.85f) {
            maxOf(rawWidth * 1.8f, rawHeight * 0.70f).coerceAtLeast(100f)
        } else {
            rawWidth
        }

        if (minWidthForHorizontal > rawWidth) {
            val expandX = (minWidthForHorizontal - rawWidth) / 2f
            bLeft -= expandX
            bRight += expandX
        }

        val padX = max(10f, (bRight - bLeft) * 0.12f)
        val padY = max(8f, (bBottom - bTop) * 0.10f)

        val rect = RectF(
            bLeft - padX,
            bTop - padY,
            bRight + padX,
            bBottom + padY,
        )

        if (rect.left < 0f) {
            val shift = -rect.left
            rect.left = 0f
            rect.right = minOf(pageW, rect.right + shift)
        }
        if (rect.top < 0f) {
            val shift = -rect.top
            rect.top = 0f
            rect.bottom = minOf(pageH, rect.bottom + shift)
        }
        if (rect.right > pageW) {
            val shift = rect.right - pageW
            rect.right = pageW
            rect.left = maxOf(0f, rect.left - shift)
        }
        if (rect.bottom > pageH) {
            val shift = rect.bottom - pageH
            rect.bottom = pageH
            rect.top = maxOf(0f, rect.top - shift)
        }

        rect.left = rect.left.coerceIn(0f, pageW)
        rect.right = rect.right.coerceIn(rect.left, pageW)
        rect.top = rect.top.coerceIn(0f, pageH)
        rect.bottom = rect.bottom.coerceIn(rect.top, pageH)

        return rect
    }

    private var touchedTranslation: MangaTranslationResult? = null

    private fun findTranslationAt(x: Float, y: Float): MangaTranslationResult? {
        val targetImage = imageView ?: return null
        val currentPage = page ?: return null
        val drawMatrix = getDrawMatrix(targetImage, currentPage)
        val inverse = Matrix()
        if (!drawMatrix.invert(inverse)) return null
        val point = floatArrayOf(
            x - targetImage.left - targetImage.paddingLeft,
            y - targetImage.top - targetImage.paddingTop,
        )
        inverse.mapPoints(point)
        val pageW = currentPage.width.toFloat().coerceAtLeast(100f)
        val pageH = currentPage.height.toFloat().coerceAtLeast(100f)
        return currentPage.translations.lastOrNull { translation ->
            val rect = computeBubbleRect(translation.region.boundingBox, pageW, pageH)
            rect.contains(point[0], point[1])
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isCropSelectionMode) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cropStartX = event.x
                    cropStartY = event.y
                    selectionRect = RectF(event.x, event.y, event.x, event.y)
                    isDraggingCrop = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isDraggingCrop) {
                        val left = minOf(cropStartX, event.x)
                        val top = minOf(cropStartY, event.y)
                        val right = maxOf(cropStartX, event.x)
                        val bottom = maxOf(cropStartY, event.y)
                        selectionRect = RectF(left, top, right, bottom)
                        parent?.requestDisallowInterceptTouchEvent(true)
                        invalidate()
                        return true
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (isDraggingCrop) {
                        isDraggingCrop = false
                        parent?.requestDisallowInterceptTouchEvent(false)
                        val rect = selectionRect
                        val minDim = 16f * resources.displayMetrics.density
                        if (rect != null && rect.width() >= minDim && rect.height() >= minDim) {
                            val finalRect = RectF(rect)
                            selectionRect = null
                            isCropSelectionMode = false
                            invalidate()
                            onManualRegionSelected?.invoke(finalRect)
                            return true
                        }
                        selectionRect = null
                        isCropSelectionMode = false
                        invalidate()
                        return true
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    isDraggingCrop = false
                    selectionRect = null
                    isCropSelectionMode = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    invalidate()
                    return false
                }
            }
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelLongPress()
                isLongPressTriggered = false
                val hit = findTranslationAt(event.x, event.y)
                if (hit != null) {
                    touchedTranslation = hit
                    touchStartX = event.x
                    touchStartY = event.y
                    initialBubbleBox = hit.region.boundingBox
                    isDraggingBubble = false
                    activeDragBox = null
                    return true
                } else {
                    touchedTranslation = null
                    downEmptyX = event.x
                    downEmptyY = event.y
                    val runnable = Runnable {
                        cancelLongPress()
                        if (!isCropSelectionMode && parent != null) {
                            isLongPressTriggered = true
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            isCropSelectionMode = true
                            cropStartX = downEmptyX
                            cropStartY = downEmptyY
                            selectionRect = RectF(downEmptyX, downEmptyY, downEmptyX, downEmptyY)
                            isDraggingCrop = true
                            parent?.requestDisallowInterceptTouchEvent(true)
                            invalidate()
                        }
                    }
                    longPressRunnable = runnable
                    postDelayed(runnable, 850L)
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (touchedTranslation != null) {
                    val dx = event.x - touchStartX
                    val dy = event.y - touchStartY
                    val dist = hypot(dx, dy)
                    if (!isDraggingBubble && dist > scaledTouchSlop) {
                        isDraggingBubble = true
                        parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    if (isDraggingBubble) {
                        val initBox = initialBubbleBox ?: touchedTranslation!!.region.boundingBox
                        val (scaleX, scaleY) = getImageScales()
                        val imgDx = (dx / scaleX).toInt()
                        val imgDy = (dy / scaleY).toInt()
                        val curPage = page
                        val pageW = curPage?.width ?: 2000
                        val pageH = curPage?.height ?: 3000
                        val boxW = initBox.width
                        val boxH = initBox.height
                        val newLeft = (initBox.left + imgDx).coerceIn(0, (pageW - boxW).coerceAtLeast(0))
                        val newTop = (initBox.top + imgDy).coerceIn(0, (pageH - boxH).coerceAtLeast(0))
                        activeDragBox = MangaRect(newLeft, newTop, newLeft + boxW, newTop + boxH)
                        invalidate()
                        return true
                    }
                    return true
                } else if (longPressRunnable != null) {
                    val dx = event.x - downEmptyX
                    val dy = event.y - downEmptyY
                    val dist = hypot(dx, dy)
                    if (dist > scaledTouchSlop) {
                        cancelLongPress()
                        return false
                    }
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP -> {
                if (isDraggingBubble) {
                    isDraggingBubble = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    val finalBox = activeDragBox
                    val target = touchedTranslation
                    activeDragBox = null
                    touchedTranslation = null
                    if (target != null && finalBox != null && finalBox != initialBubbleBox) {
                        onTranslationMoved?.invoke(target, finalBox)
                    }
                    invalidate()
                    return true
                } else if (touchedTranslation != null) {
                    val hit = touchedTranslation
                    touchedTranslation = null
                    val currentHit = findTranslationAt(event.x, event.y)
                    if (hit != null && currentHit != null && currentHit.region.id == hit.region.id) {
                        onTranslationClick?.invoke(currentHit)
                        performClick()
                        return true
                    }
                    return false
                } else {
                    val wasPending = longPressRunnable != null
                    cancelLongPress()
                    if (wasPending && !isLongPressTriggered) {
                        findWebtoonRecyclerView()?.tapListener?.invoke(event) ?: performClick()
                        return true
                    }
                    return false
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                cancelLongPress()
                isLongPressTriggered = false
                if (isDraggingBubble) {
                    isDraggingBubble = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    activeDragBox = null
                    invalidate()
                }
                touchedTranslation = null
                return false
            }
            else -> return touchedTranslation != null
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun drawPageTranslations(canvas: Canvas, currentPage: MangaOverlayPage, scaleX: Float) {
        if (currentPage.translations.isEmpty()) return
        val pageW = currentPage.width.toFloat().coerceAtLeast(100f)
        val pageH = currentPage.height.toFloat().coerceAtLeast(100f)
        val displayScaledDensity = resources.displayMetrics.scaledDensity

        val activeDrag = activeDragBox
        val activeId = touchedTranslation?.region?.id

        val prepared = currentPage.translations.map { translation ->
            val box = if (translation.region.id == activeId && activeDrag != null) activeDrag else translation.region.boundingBox
            val bubbleRect = computeBubbleRect(box, pageW, pageH)
            val padding = max(6f, minOf(bubbleRect.width(), bubbleRect.height()) * 0.08f)
            val availableWidth = (bubbleRect.width() - padding * 2).coerceAtLeast(16f)
            val availableHeight = (bubbleRect.height() - padding * 2).coerceAtLeast(16f)
            val targetSizeInImage = (translation.style.textSizeSp * displayScaledDensity) / scaleX

            val (lines, fittedSize) = fitLines(
                text = translation.translatedText,
                width = availableWidth,
                height = availableHeight,
                preferredSize = targetSizeInImage,
            )
            RenderBubble(
                translation = translation,
                rect = bubbleRect,
                lines = lines,
                textSize = fittedSize,
            )
        }.toMutableList()

        for (i in 0 until prepared.size) {
            for (j in (i + 1) until prepared.size) {
                val a = prepared[i].rect
                val b = prepared[j].rect
                if (RectF.intersects(a, b)) {
                    val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
                    val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
                    if (overlapX > 0f && overlapY > 0f) {
                        if (overlapY < overlapX) {
                            val pushY = overlapY * 0.45f
                            if (a.centerY() < b.centerY()) {
                                a.top = maxOf(0f, a.top - pushY)
                                a.bottom = maxOf(a.top, a.bottom - pushY)
                                b.top = minOf(pageH, b.top + pushY)
                                b.bottom = minOf(pageH, b.bottom + pushY)
                            } else {
                                b.top = maxOf(0f, b.top - pushY)
                                b.bottom = maxOf(b.top, b.bottom - pushY)
                                a.top = minOf(pageH, a.top + pushY)
                                a.bottom = minOf(pageH, a.bottom + pushY)
                            }
                        } else {
                            val pushX = overlapX * 0.45f
                            if (a.centerX() < b.centerX()) {
                                a.left = maxOf(0f, a.left - pushX)
                                a.right = maxOf(a.left, a.right - pushX)
                                b.left = minOf(pageW, b.left + pushX)
                                b.right = minOf(pageW, b.right + pushX)
                            } else {
                                b.left = maxOf(0f, b.left - pushX)
                                b.right = maxOf(b.left, b.right - pushX)
                                a.left = minOf(pageW, a.left + pushX)
                                a.right = minOf(pageW, a.right + pushX)
                            }
                        }
                    }
                }
            }
        }

        prepared.forEach { item ->
            drawBubble(canvas, item)
        }
    }

    private fun drawBubble(canvas: Canvas, item: RenderBubble) {
        val bubbleRect = item.rect
        val translation = item.translation
        val lines = item.lines

        canvas.save()
        canvas.clipRect(bubbleRect)

        val rx = minOf(bubbleRect.width(), bubbleRect.height()) * 0.42f
        backgroundPaint.color = 0xFFFFFFFF.toInt()
        backgroundPaint.alpha = 255
        canvas.drawRoundRect(bubbleRect, rx, rx, backgroundPaint)

        val textColor = translation.style.textColor.toInt()
        textPaint.color = textColor
        textPaint.isFakeBoldText = true
        textPaint.textSize = item.textSize

        val lineHeight = textPaint.fontSpacing
        var baseline = bubbleRect.centerY() - (lines.size - 1) * lineHeight / 2f -
            (textPaint.ascent() + textPaint.descent()) / 2f

        lines.forEach { line ->
            canvas.drawText(line, bubbleRect.centerX(), baseline, textPaint)
            baseline += lineHeight
        }

        if (activeDragBox != null && item.translation.region.id == touchedTranslation?.region?.id) {
            val insetRect = RectF(bubbleRect).apply { inset(2f, 2f) }
            canvas.drawRoundRect(insetRect, rx, rx, dragHighlightPaint)
        }

        canvas.restore()
    }

    private fun fitLines(
        text: String,
        width: Float,
        height: Float,
        preferredSize: Float,
    ): Pair<List<String>, Float> {
        val safeWidth = width.coerceAtLeast(24f)
        val safeHeight = height.coerceAtLeast(24f)
        val minSize = (preferredSize * 0.40f).coerceAtLeast(12f)
        val maxSize = (preferredSize * 1.35f).coerceAtLeast(minSize)

        textPaint.textSize = minSize
        var bestLines = wrapElliptical(text, safeWidth)
        var bestSize = minSize

        val floorSize = (preferredSize * 0.25f).coerceAtLeast(8f)

        if (bestLines.size * textPaint.fontSpacing > safeHeight) {
            var stepSize = minSize - 1.5f
            while (stepSize >= floorSize) {
                textPaint.textSize = stepSize
                val lines = wrapElliptical(text, safeWidth)
                bestLines = lines
                bestSize = stepSize
                if (lines.size * textPaint.fontSpacing <= safeHeight) {
                    break
                }
                stepSize -= 1.5f
            }
        } else {
            var low = minSize
            var high = maxSize
            repeat(8) {
                val mid = (low + high) / 2f
                textPaint.textSize = mid
                val lines = wrapElliptical(text, safeWidth)
                if (lines.size * textPaint.fontSpacing <= safeHeight) {
                    bestLines = lines
                    bestSize = mid
                    low = mid
                } else {
                    high = mid
                }
            }
        }
        textPaint.textSize = bestSize
        return bestLines to bestSize
    }

    private fun wrapElliptical(text: String, maxWidth: Float): List<String> {
        val safeMaxWidth = maxWidth.coerceAtLeast(24f)
        val words = text.trim().split(Regex("\\s+")).filter(String::isNotBlank)
            .flatMap { word -> splitWordToWidth(word, safeMaxWidth) }
        if (words.isEmpty()) return emptyList()

        val totalTextWidth = textPaint.measureText(text)
        val estimatedLines = max(1, (totalTextWidth / (safeMaxWidth * 0.85f)).toInt() + 1)

        val lines = mutableListOf<String>()
        var current = ""
        var lineIndex = 0

        fun lineWidthLimit(idx: Int): Float {
            if (estimatedLines <= 1) return safeMaxWidth
            val half = (estimatedLines - 1) / 2.0f
            val dy = if (half > 0) kotlin.math.abs(idx - half) / (estimatedLines / 2.0f) else 0f
            val factor = kotlin.math.sqrt((1f - 0.40f * dy * dy).coerceIn(0.60f, 1.0f))
            return safeMaxWidth * factor
        }

        words.forEach { word ->
            val limit = lineWidthLimit(lineIndex)
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && textPaint.measureText(candidate) > limit) {
                lines += current
                current = word
                lineIndex++
            } else {
                current = candidate
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }

    private fun splitWordToWidth(word: String, width: Float): List<String> {
        if (textPaint.measureText(word) <= width) return listOf(word)
        val parts = mutableListOf<String>()
        var start = 0
        while (start < word.length) {
            val count = textPaint.breakText(word, start, word.length, true, width, null)
                .coerceAtLeast(1)
            parts += word.substring(start, (start + count).coerceAtMost(word.length))
            start += count
        }
        return parts
    }

    private fun drawStatus(canvas: Canvas, text: String, error: Boolean) {
        textPaint.textSize = resources.displayMetrics.scaledDensity * 14f
        textPaint.color = Color.WHITE
        val padding = resources.displayMetrics.density * 10f
        val width = textPaint.measureText(text) + padding * 2
        val height = textPaint.fontSpacing + padding
        val rect = RectF(
            (canvas.width - width) / 2f,
            padding,
            (canvas.width + width) / 2f,
            padding + height,
        )
        backgroundPaint.color = if (error) 0xDD9B1C1C.toInt() else 0xCC202020.toInt()
        canvas.drawRoundRect(rect, 6f, 6f, backgroundPaint)
        val baseline = rect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(text.take(120), rect.centerX(), baseline, textPaint)
    }
}
