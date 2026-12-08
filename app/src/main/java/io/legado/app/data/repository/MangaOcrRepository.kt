package io.legado.app.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.paddle.ocr.PaddleOcrNative
import io.legado.app.constant.AppLog
import io.legado.app.domain.gateway.MangaOcrGateway
import io.legado.app.domain.gateway.MangaOcrResult
import io.legado.app.domain.manga.MangaOcrScript
import io.legado.app.domain.manga.MangaPoint
import io.legado.app.domain.manga.MangaRect
import io.legado.app.domain.manga.MangaTextBlock
import io.legado.app.domain.manga.MangaTextOrientation
import io.legado.app.help.media.subtitle.OfflineSubtitleModelManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

class MangaOcrRepository(
    private val offlineModelManager: OfflineSubtitleModelManager? = null,
) : MangaOcrGateway {

    private val nativeOcr = PaddleOcrNative()
    private var nativeHandle: Long = 0L
    private var currentLoadedScript: MangaOcrScript? = null
    private val nativeMutex = Mutex()

    suspend fun releaseNativeOcr() = nativeMutex.withLock {
        val handleToDestroy = nativeHandle
        if (handleToDestroy != 0L) {
            nativeHandle = 0L
            currentLoadedScript = null
            nativeOcr.nativeDestroy(handleToDestroy)
        }
    }

    override suspend fun recognize(
        imageBytes: ByteArray,
        script: MangaOcrScript,
    ): MangaOcrResult = withContext(Dispatchers.Default) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unreadable manga image" }

        // 1. Try Native PaddleOCR PP-OCRv6 MNN first for high performance (<100ms)
        val nativeResult = runCatching {
            recognizeViaPaddleMnn(imageBytes, bounds.outWidth, bounds.outHeight, script)
        }.onFailure { e ->
            AppLog.put("MangaOcrRepository: PaddleOCR MNN failed, falling back to ML Kit: ${e.message}")
        }.getOrNull()

        if (nativeResult != null && nativeResult.blocks.isNotEmpty()) {
            return@withContext nativeResult
        }

        // 2. Fallback to Google ML Kit
        recognizeViaMlKit(imageBytes, bounds.outWidth, bounds.outHeight, script)
    }

    private suspend fun recognizeViaPaddleMnn(
        imageBytes: ByteArray,
        originalWidth: Int,
        originalHeight: Int,
        script: MangaOcrScript,
    ): MangaOcrResult? {
        if (!PaddleOcrNative.isSupported()) return null
        val manager = offlineModelManager ?: return null

        // Ensure models are unpacked
        manager.ensureOcrModel(script)
        if (!manager.isMnnOcrAvailable(script)) return null

        val detPath = manager.getDetMnnFile(script).absolutePath
        val recPath = manager.getRecMnnFile(script).absolutePath
        val keysPath = manager.getKeysFile(script).absolutePath

        val (handle, jsonOutput, scaleX, scaleY) = nativeMutex.withLock {
            if (nativeHandle != 0L && (currentLoadedScript != script || !nativeOcr.nativeIsLoaded(nativeHandle))) {
                val oldHandle = nativeHandle
                nativeHandle = 0L
                currentLoadedScript = null
                nativeOcr.nativeDestroy(oldHandle)
            }
            if (nativeHandle == 0L) {
                nativeHandle = nativeOcr.nativeCreate(
                    detModel = detPath,
                    clsModel = "",
                    recModel = recPath,
                    keysPath = keysPath,
                    numThreads = 4,
                    useGpu = 0,
                )
                if (nativeHandle != 0L) {
                    currentLoadedScript = script
                    nativeOcr.nativeSetOptions(
                        handle = nativeHandle,
                        maxSideLen = MAX_PADDLE_SIDE_LEN,
                        binThreshold = 0f,
                        boxThreshold = 0f,
                        unclipRatio = 0f,
                        recThreshold = 0f,
                    )
                }
            }
            if (nativeHandle == 0L) return@withLock null

            // Scale image if larger than MAX_PADDLE_SIDE_LEN to match Vbook standard
            val maxSide = maxOf(originalWidth, originalHeight)
            val scale = if (maxSide > MAX_PADDLE_SIDE_LEN) {
                MAX_PADDLE_SIDE_LEN.toFloat() / maxSide
            } else {
                1.0f
            }

            val targetWidth = (originalWidth * scale).toInt().coerceAtLeast(1)
            val targetHeight = (originalHeight * scale).toInt().coerceAtLeast(1)

            val rawBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return@withLock null
            val bitmap = if (scale < 1.0f) {
                Bitmap.createScaledBitmap(rawBitmap, targetWidth, targetHeight, true).also {
                    if (it != rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val argb = IntArray(targetWidth * targetHeight)
            bitmap.getPixels(argb, 0, targetWidth, 0, 0, targetWidth, targetHeight)
            val json = nativeOcr.nativeDetect(nativeHandle, argb, targetWidth, targetHeight)
            bitmap.recycle()

            val ratioX = originalWidth.toFloat() / targetWidth.toFloat()
            val ratioY = originalHeight.toFloat() / targetHeight.toFloat()
            DetectionResult(nativeHandle, json, ratioX, ratioY)
        } ?: return null

        if (jsonOutput.isNullOrBlank()) return null

        return parsePaddleJson(jsonOutput, originalWidth, originalHeight, scaleX, scaleY, script)
    }

    private data class DetectionResult(
        val handle: Long,
        val json: String?,
        val scaleX: Float,
        val scaleY: Float,
    )

    internal fun parsePaddleJson(
        jsonString: String,
        originalWidth: Int,
        originalHeight: Int,
        scaleX: Float,
        scaleY: Float,
        script: MangaOcrScript,
    ): MangaOcrResult {
        val blocks = mutableListOf<MangaTextBlock>()
        val array = JSONArray(jsonString)

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val text = item.optString("text", "").trim()
            if (text.isEmpty()) continue

            val boxArray = item.optJSONArray("box") ?: continue
            if (boxArray.length() < 8) continue

            val points = mutableListOf<MangaPoint>()
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = Float.MIN_VALUE
            var maxY = Float.MIN_VALUE

            for (p in 0 until 4) {
                val px = (boxArray.optDouble(p * 2, 0.0).toFloat() * scaleX)
                val py = (boxArray.optDouble(p * 2 + 1, 0.0).toFloat() * scaleY)
                points.add(MangaPoint(px.toInt(), py.toInt()))
                minX = minOf(minX, px)
                minY = minOf(minY, py)
                maxX = maxOf(maxX, px)
                maxY = maxOf(maxY, py)
            }

            val width = (maxX - minX).coerceAtLeast(1f)
            val height = (maxY - minY).coerceAtLeast(1f)
            val isVertical = item.optBoolean("vertical", height > width * 1.35f)
            val score = item.optDouble("score", 0.5).toFloat()

            blocks.add(
                MangaTextBlock(
                    id = "paddle-$i",
                    text = text,
                    polygon = points,
                    boundingBox = MangaRect(
                        left = minX.toInt().coerceIn(0, originalWidth),
                        top = minY.toInt().coerceIn(0, originalHeight),
                        right = maxX.toInt().coerceIn(0, originalWidth),
                        bottom = maxY.toInt().coerceIn(0, originalHeight),
                    ),
                    confidence = score.coerceIn(0f, 1f),
                    orientation = if (isVertical) MangaTextOrientation.VERTICAL else MangaTextOrientation.HORIZONTAL,
                    script = script,
                )
            )
        }

        return MangaOcrResult(originalWidth, originalHeight, blocks)
    }

    private suspend fun recognizeViaMlKit(
        imageBytes: ByteArray,
        originalWidth: Int,
        originalHeight: Int,
        script: MangaOcrScript,
    ): MangaOcrResult {
        val sampleSize = sampleSize(originalWidth, originalHeight)
        val bitmap = BitmapFactory.decodeByteArray(
            imageBytes,
            0,
            imageBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: error("Could not decode manga image")
        val scaleX = originalWidth.toFloat() / bitmap.width.coerceAtLeast(1)
        val scaleY = originalHeight.toFloat() / bitmap.height.coerceAtLeast(1)
        val recognizer = recognizer(script)
        try {
            val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            val lines = result.textBlocks.flatMap { it.lines }
            val blocks = if (lines.isNotEmpty()) {
                lines.mapIndexedNotNull { index, line ->
                    val text = line.text.trim()
                    val boundsRect = line.boundingBox ?: return@mapIndexedNotNull null
                    if (text.isEmpty()) return@mapIndexedNotNull null
                    val confidence = line.confidence
                    MangaTextBlock(
                        id = "mlkit-$index",
                        text = text,
                        polygon = line.cornerPoints.orEmpty().map { point ->
                            MangaPoint((point.x * scaleX).toInt(), (point.y * scaleY).toInt())
                        },
                        boundingBox = MangaRect(
                            left = (boundsRect.left * scaleX).toInt(),
                            top = (boundsRect.top * scaleY).toInt(),
                            right = (boundsRect.right * scaleX).toInt(),
                            bottom = (boundsRect.bottom * scaleY).toInt(),
                        ),
                        confidence = confidence.coerceIn(0f, 1f),
                        orientation = if (boundsRect.height() > boundsRect.width() * 1.35f) {
                            MangaTextOrientation.VERTICAL
                        } else {
                            MangaTextOrientation.HORIZONTAL
                        },
                        script = script,
                    )
                }
            } else {
                result.textBlocks.mapIndexedNotNull { index, block ->
                    val text = block.text.trim()
                    val boundsRect = block.boundingBox ?: return@mapIndexedNotNull null
                    if (text.isEmpty()) return@mapIndexedNotNull null
                    MangaTextBlock(
                        id = "mlkit-$index",
                        text = text,
                        polygon = block.cornerPoints.orEmpty().map { point ->
                            MangaPoint((point.x * scaleX).toInt(), (point.y * scaleY).toInt())
                        },
                        boundingBox = MangaRect(
                            left = (boundsRect.left * scaleX).toInt(),
                            top = (boundsRect.top * scaleY).toInt(),
                            right = (boundsRect.right * scaleX).toInt(),
                            bottom = (boundsRect.bottom * scaleY).toInt(),
                        ),
                        confidence = 0.5f,
                        orientation = if (boundsRect.height() > boundsRect.width() * 1.35f) {
                            MangaTextOrientation.VERTICAL
                        } else {
                            MangaTextOrientation.HORIZONTAL
                        },
                        script = script,
                    )
                }
            }
            return MangaOcrResult(originalWidth, originalHeight, blocks)
        } finally {
            recognizer.close()
            bitmap.recycle()
        }
    }

    private fun recognizer(script: MangaOcrScript): TextRecognizer = when (script) {
        MangaOcrScript.LATIN -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        MangaOcrScript.CHINESE -> TextRecognition.getClient(
            ChineseTextRecognizerOptions.Builder().build()
        )
        MangaOcrScript.JAPANESE -> TextRecognition.getClient(
            JapaneseTextRecognizerOptions.Builder().build()
        )
        MangaOcrScript.KOREAN -> TextRecognition.getClient(
            KoreanTextRecognizerOptions.Builder().build()
        )
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width / sample, height / sample) > MAX_OCR_DIMENSION && (width / sample) >= 960) {
            sample *= 2
        }
        return sample
    }

    private suspend fun <T> Task<T>.await(): T = suspendCoroutine { continuation ->
        addOnSuccessListener(continuation::resume)
        addOnFailureListener(continuation::resumeWithException)
    }

    companion object {
        private const val MAX_OCR_DIMENSION = 4_096
        private const val MAX_PADDLE_SIDE_LEN = 1800
    }
}
