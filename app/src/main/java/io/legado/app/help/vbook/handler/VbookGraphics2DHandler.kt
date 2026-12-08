package io.legado.app.help.vbook.handler

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Host handler for VBook Graphics2D API.
 * Used by manga extensions for image stitching and de-scrambling (e.g. Manhwa18, Kakao).
 */
class VbookGraphics2DHandler {
    private val idCounter = AtomicLong(0)

    data class CanvasHolder(
        val bitmap: Bitmap,
        val canvas: Canvas
    )

    private val canvasMap = ConcurrentHashMap<String, CanvasHolder>()
    private val imageMap = ConcurrentHashMap<String, Bitmap>()

    fun createCanvas(width: Int, height: Int): String {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val id = "canvas_${idCounter.incrementAndGet()}"
        canvasMap[id] = CanvasHolder(bitmap, canvas)
        return id
    }

    fun createImage(base64Str: String): String {
        val cleanBase64 = if (base64Str.contains(",")) {
            base64Str.substringAfter(",")
        } else {
            base64Str
        }
        val bitmap = runCatching {
            val bytes = Base64.decode(cleanBase64.trim(), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val id = "img_${idCounter.incrementAndGet()}"
        imageMap[id] = bitmap
        return id
    }

    fun imageWidth(imageId: String): Int {
        return imageMap[imageId]?.width ?: 0
    }

    fun imageHeight(imageId: String): Int {
        return imageMap[imageId]?.height ?: 0
    }

    /**
     * Handles variable arguments for Graphics2D_drawImage according to core.js:
     * - 4 args: (canvasId, imageId, x, y)
     * - 6 args: (canvasId, imageId, x, y, width, height)
     * - 7 args: (canvasId, imageId, sx, sy, sw, sh)
     * - 10 args: (canvasId, imageId, sx, sy, sw, sh, dx, dy, dw, dh)
     */
    fun drawImage(args: Array<Any?>) {
        val canvasId = args.getOrNull(0)?.toString().orEmpty()
        val imageId = args.getOrNull(1)?.toString().orEmpty()
        val holder = canvasMap[canvasId] ?: return
        val bitmap = imageMap[imageId] ?: return

        when (args.size) {
            4 -> { // canvas, image, x, y
                val x = (args[2] as? Number)?.toFloat() ?: 0f
                val y = (args[3] as? Number)?.toFloat() ?: 0f
                holder.canvas.drawBitmap(bitmap, x, y, null)
            }
            6 -> { // canvas, image, x, y, width, height
                val x = (args[2] as? Number)?.toInt() ?: 0
                val y = (args[3] as? Number)?.toInt() ?: 0
                val w = (args[4] as? Number)?.toInt() ?: bitmap.width
                val h = (args[5] as? Number)?.toInt() ?: bitmap.height
                val src = Rect(0, 0, bitmap.width, bitmap.height)
                val dst = Rect(x, y, x + w, y + h)
                holder.canvas.drawBitmap(bitmap, src, dst, null)
            }
            7 -> { // canvas, image, sx, sy, sw, sh
                val sx = (args[2] as? Number)?.toInt() ?: 0
                val sy = (args[3] as? Number)?.toInt() ?: 0
                val sw = (args[4] as? Number)?.toInt() ?: bitmap.width
                val sh = (args[5] as? Number)?.toInt() ?: bitmap.height
                val src = Rect(sx, sy, sx + sw, sy + sh)
                val dst = Rect(0, 0, sw, sh)
                holder.canvas.drawBitmap(bitmap, src, dst, null)
            }
            10 -> { // canvas, image, sx, sy, sw, sh, dx, dy, dw, dh
                val sx = (args[2] as? Number)?.toInt() ?: 0
                val sy = (args[3] as? Number)?.toInt() ?: 0
                val sw = (args[4] as? Number)?.toInt() ?: bitmap.width
                val sh = (args[5] as? Number)?.toInt() ?: bitmap.height
                val dx = (args[6] as? Number)?.toInt() ?: 0
                val dy = (args[7] as? Number)?.toInt() ?: 0
                val dw = (args[8] as? Number)?.toInt() ?: sw
                val dh = (args[9] as? Number)?.toInt() ?: sh
                val src = Rect(sx, sy, sx + sw, sy + sh)
                val dst = Rect(dx, dy, dx + dw, dy + dh)
                holder.canvas.drawBitmap(bitmap, src, dst, null)
            }
            else -> {
                val x = (args.getOrNull(2) as? Number)?.toFloat() ?: 0f
                val y = (args.getOrNull(3) as? Number)?.toFloat() ?: 0f
                holder.canvas.drawBitmap(bitmap, x, y, null)
            }
        }
    }

    /**
     * Compresses the canvas bitmap to a base64 Data URI string.
     * Defaults to JPEG quality 90.
     */
    fun capture(canvasId: String, format: String? = null, quality: Int? = null): String {
        val holder = canvasMap[canvasId] ?: return ""
        val isPng = format?.equals("png", ignoreCase = true) == true
        val compressFormat = if (isPng) {
            Bitmap.CompressFormat.PNG
        } else {
            Bitmap.CompressFormat.JPEG
        }
        val q = (quality ?: 90).coerceIn(1, 100)
        val baos = ByteArrayOutputStream()
        holder.bitmap.compress(compressFormat, q, baos)
        val bytes = baos.toByteArray()
        val mime = if (isPng) "image/png" else "image/jpeg"
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:$mime;base64,$base64"
    }

    fun cleanUp() {
        canvasMap.values.forEach {
            runCatching {
                if (!it.bitmap.isRecycled) it.bitmap.recycle()
            }
        }
        canvasMap.clear()

        imageMap.values.forEach {
            runCatching {
                if (!it.isRecycled) it.recycle()
            }
        }
        imageMap.clear()
    }
}
