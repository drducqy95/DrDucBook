package io.legado.app.help.media.subtitle

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import io.legado.app.constant.AppLog
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.coroutineContext

class VideoAudioExtractor(private val context: Context) {

    companion object {
        const val TARGET_SAMPLE_RATE = 16000
        const val TARGET_CHANNELS = 1
        private const val TIMEOUT_US = 10000L

        fun buildWavHeader(
            pcmDataSize: Int,
            sampleRate: Int = TARGET_SAMPLE_RATE,
            channels: Int = TARGET_CHANNELS,
        ): ByteArray {
            val totalDataLen = pcmDataSize + 36
            val byteRate = sampleRate * channels * 2

            val header = ByteArray(44)
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            header[4] = (totalDataLen and 0xff).toByte()
            header[5] = ((totalDataLen shr 8) and 0xff).toByte()
            header[6] = ((totalDataLen shr 16) and 0xff).toByte()
            header[7] = ((totalDataLen shr 24) and 0xff).toByte()
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            header[16] = 16 // Subchunk1Size for PCM
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // AudioFormat 1 = PCM
            header[21] = 0
            header[22] = channels.toByte()
            header[23] = 0
            header[24] = (sampleRate and 0xff).toByte()
            header[25] = ((sampleRate shr 8) and 0xff).toByte()
            header[26] = ((sampleRate shr 16) and 0xff).toByte()
            header[27] = ((sampleRate shr 24) and 0xff).toByte()
            header[28] = (byteRate and 0xff).toByte()
            header[29] = ((byteRate shr 8) and 0xff).toByte()
            header[30] = ((byteRate shr 16) and 0xff).toByte()
            header[31] = ((byteRate shr 24) and 0xff).toByte()
            header[32] = (channels * 2).toByte() // BlockAlign
            header[33] = 0
            header[34] = 16 // BitsPerSample
            header[35] = 0
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            header[40] = (pcmDataSize and 0xff).toByte()
            header[41] = ((pcmDataSize shr 8) and 0xff).toByte()
            header[42] = ((pcmDataSize shr 16) and 0xff).toByte()
            header[43] = ((pcmDataSize shr 24) and 0xff).toByte()
            return header
        }
    }

    suspend fun extractPcmSamples(
        videoUri: Uri,
        headers: Map<String, String> = emptyMap(),
        maxDurationMs: Long? = null,
        onProgress: (Float) -> Unit = {},
    ): FloatArray = withContext(Dispatchers.IO) {
        val rawPcm = decodeAudioToPcm(videoUri, headers, maxDurationMs, onProgress)
        if (rawPcm.isEmpty()) return@withContext FloatArray(0)

        // Convert 16-bit PCM (little endian) to FloatArray (-1.0f to 1.0f)
        val shortBuffer = ByteBuffer.wrap(rawPcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val floatSamples = FloatArray(shortBuffer.remaining())
        for (i in floatSamples.indices) {
            floatSamples[i] = (shortBuffer.get(i) / 32768.0f).coerceIn(-1.0f, 1.0f)
        }
        floatSamples
    }

    suspend fun extractToWavFile(
        videoUri: Uri,
        outputFile: File,
        headers: Map<String, String> = emptyMap(),
        maxDurationMs: Long? = null,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val rawPcm = decodeAudioToPcm(videoUri, headers, maxDurationMs, onProgress)
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            writeWavHeader(fos, rawPcm.size, TARGET_SAMPLE_RATE, TARGET_CHANNELS)
            fos.write(rawPcm)
            fos.flush()
        }
        outputFile
    }

    private suspend fun decodeAudioToPcm(
        videoUri: Uri,
        headers: Map<String, String>,
        maxDurationMs: Long?,
        onProgress: (Float) -> Unit,
    ): ByteArray {
        var tempHlsTsFile: File? = null
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        return try {
            if (isHls(videoUri)) {
                onProgress(0.02f)
                tempHlsTsFile = downloadAndDecryptHlsToTs(videoUri, headers, maxDurationMs) { p ->
                    onProgress(0.02f + p * 0.38f) // 2% -> 40%
                }
                if (tempHlsTsFile == null || !tempHlsTsFile.exists() || tempHlsTsFile.length() == 0L) {
                    AppLog.put("VideoAudioExtractor: Không thể tải và giải mã các phân đoạn HLS từ $videoUri")
                    return ByteArray(0)
                }
                extractor.setDataSource(tempHlsTsFile.absolutePath)
            } else if (videoUri.scheme == "http" || videoUri.scheme == "https") {
                try {
                    extractor.setDataSource(context, videoUri, if (headers.isNotEmpty()) headers else null)
                } catch (e: Exception) {
                    AppLog.put("VideoAudioExtractor: Remote setDataSource direct failed (${e.message}), fallback downloading stream...", e)
                    tempHlsTsFile = downloadRemoteMediaToTempFile(videoUri, headers) { p ->
                        onProgress(0.02f + p * 0.38f)
                    }
                    extractor.setDataSource(tempHlsTsFile.absolutePath)
                }
            } else {
                extractor.setDataSource(context, videoUri, null)
            }

            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = format
                    break
                }
            }

            if (audioTrackIndex == -1 || inputFormat == null) {
                AppLog.put("VideoAudioExtractor: Không tìm thấy luồng âm thanh trong video $videoUri")
                return ByteArray(0)
            }

            extractor.selectTrack(audioTrackIndex)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return ByteArray(0)
            val sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2
            val totalDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var isEos = false
            val maxUs = maxDurationMs?.times(1000L) ?: Long.MAX_VALUE

            while (coroutineContext.isActive && !isEos) {
                val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inputIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputIndex)
                    if (inputBuffer != null) {
                        inputBuffer.clear()
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        val sampleTimeUs = extractor.sampleTime

                        if (sampleSize < 0 || sampleTimeUs >= maxUs) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isEos = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, sampleSize, sampleTimeUs, 0)
                            extractor.advance()
                            if (totalDurationUs > 0) {
                                val progress = (sampleTimeUs.toFloat() / totalDurationUs.toFloat()).coerceIn(0f, 1f)
                                onProgress(0.40f + progress * 0.10f) // 40-50% for extraction
                            }
                        }
                    }
                }

                var outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                while (outputIndex >= 0) {
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val chunk = ByteArray(bufferInfo.size)
                        outputBuffer.get(chunk)
                        pcmOut.write(chunk)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isEos = true
                        break
                    }
                    outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                }
            }

            val decodedBytes = pcmOut.toByteArray()
            pcmOut.close()

            // Downmix to mono and resample to 16kHz
            resampleAndDownmixTo16kMono(decodedBytes, sampleRate, channelCount)
        } catch (e: Throwable) {
            AppLog.put("VideoAudioExtractor error: ${e.message}", e)
            ByteArray(0)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
            runCatching { tempHlsTsFile?.delete() }
        }
    }

    private suspend fun downloadAndDecryptHlsToTs(
        uri: Uri,
        headers: Map<String, String>,
        maxDurationMs: Long?,
        onProgress: (Float) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val manifestText = runCatching { readManifestText(uri, headers) }.getOrNull()
        if (manifestText.isNullOrBlank()) {
            AppLog.put("VideoAudioExtractor: Không thể đọc playlist HLS từ $uri")
            return@withContext null
        }

        val baseUri = if (uri.scheme == "file") {
            uri.toString()
        } else {
            val s = uri.toString()
            s.substringBeforeLast('/') + '/'
        }

        val lines = manifestText.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()

        // Check for Master Playlist
        val streamInfIndex = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
        if (streamInfIndex >= 0 && streamInfIndex + 1 < lines.size) {
            val targetUri = resolveUri(baseUri, lines[streamInfIndex + 1])
            return@withContext downloadAndDecryptHlsToTs(Uri.parse(targetUri), headers, maxDurationMs, onProgress)
        }

        // Parse Media Playlist
        val segments = mutableListOf<HlsSegment>()
        var currentKeyBytes: ByteArray? = null
        var currentKeyIv: ByteArray? = null
        val keyCache = ConcurrentHashMap<String, ByteArray>()

        var currentDurationSec = 0.0
        var currentByteRangeLength: Long? = null
        var currentByteRangeOffset: Long? = null
        var lastByteRangeEnd: Long = 0L
        var mediaSequence = 0L
        var totalParsedDurationSec = 0.0

        for (line in lines) {
            if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                mediaSequence = line.removePrefix("#EXT-X-MEDIA-SEQUENCE:").trim().toLongOrNull() ?: 0L
            } else if (line.startsWith("#EXT-X-KEY:")) {
                val keyAttrs = parseHlsAttributes(line.removePrefix("#EXT-X-KEY:"))
                val method = keyAttrs["METHOD"]?.uppercase() ?: "NONE"
                if (method == "AES-128") {
                    val keyUriRaw = keyAttrs["URI"].orEmpty()
                    val keyUrl = resolveUri(baseUri, keyUriRaw)
                    currentKeyIv = keyAttrs["IV"]?.let { hexToBytes(it) }
                    currentKeyBytes = keyCache[keyUrl] ?: runCatching {
                        downloadBytes(keyUrl, headers)
                    }.getOrNull()?.also { keyCache[keyUrl] = it }
                } else {
                    currentKeyBytes = null
                    currentKeyIv = null
                }
            } else if (line.startsWith("#EXTINF:")) {
                val durStr = line.removePrefix("#EXTINF:").substringBefore(',').trim()
                currentDurationSec = durStr.toDoubleOrNull() ?: 0.0
            } else if (line.startsWith("#EXT-X-BYTERANGE:")) {
                val rangeStr = line.removePrefix("#EXT-X-BYTERANGE:").trim()
                if (rangeStr.contains('@')) {
                    val parts = rangeStr.split('@')
                    currentByteRangeLength = parts[0].toLongOrNull()
                    currentByteRangeOffset = parts[1].toLongOrNull()
                } else {
                    currentByteRangeLength = rangeStr.toLongOrNull()
                    currentByteRangeOffset = lastByteRangeEnd
                }
                if (currentByteRangeLength != null && currentByteRangeOffset != null) {
                    lastByteRangeEnd = currentByteRangeOffset + currentByteRangeLength
                }
            } else if (!line.startsWith("#")) {
                val segUrl = resolveUri(baseUri, line)
                val seq = mediaSequence
                mediaSequence++
                val segIv = currentKeyIv ?: sequenceNumberToIv(seq)
                segments.add(
                    HlsSegment(
                        url = segUrl,
                        durationSec = currentDurationSec,
                        byteRangeOffset = currentByteRangeOffset,
                        byteRangeLength = currentByteRangeLength,
                        keyBytes = currentKeyBytes,
                        ivBytes = segIv,
                    )
                )
                totalParsedDurationSec += currentDurationSec
                currentByteRangeLength = null
                currentByteRangeOffset = null

                if (maxDurationMs != null && (totalParsedDurationSec * 1000.0) >= maxDurationMs) {
                    break
                }
            }
        }

        if (segments.isEmpty()) {
            AppLog.put("VideoAudioExtractor: Không tìm thấy phân đoạn media nào trong playlist")
            return@withContext null
        }

        val tempDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
        val tempTsFile = File(tempDir, "hls_stream_${UUID.randomUUID()}.ts")

        // Download & decrypt segments with parallel coroutines
        val semaphore = Semaphore(4)
        var downloadedCount = 0
        val totalSegments = segments.size

        val downloadedChunks: List<ByteArray> = coroutineScope {
            segments.mapIndexed { index, segment ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val raw = runCatching {
                            downloadSegmentBytes(segment, headers)
                        }.getOrElse { error ->
                            AppLog.put("VideoAudioExtractor: Lỗi tải segment $index (${segment.url}): ${error.message}")
                            ByteArray(0)
                        }
                        val decrypted = if (raw.isNotEmpty() && segment.keyBytes != null && segment.ivBytes != null) {
                            decryptAes128(raw, segment.keyBytes, segment.ivBytes)
                        } else {
                            raw
                        }
                        synchronized(segments) {
                            downloadedCount++
                            onProgress(downloadedCount.toFloat() / totalSegments.toFloat())
                        }
                        decrypted
                    }
                }
            }.awaitAll()
        }

        FileOutputStream(tempTsFile).use { fos ->
            for (chunk in downloadedChunks) {
                if (chunk.isNotEmpty()) {
                    fos.write(chunk)
                }
            }
            fos.flush()
        }

        if (tempTsFile.length() == 0L) {
            tempTsFile.delete()
            return@withContext null
        }

        tempTsFile
    }

    private suspend fun downloadRemoteMediaToTempFile(
        videoUri: Uri,
        headers: Map<String, String>,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
        val tempFile = File(tempDir, "temp_video_${UUID.randomUUID()}.mp4")
        val reqBuilder = Request.Builder().url(videoUri.toString())
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }
        val response = okHttpClient.newCall(reqBuilder.build()).execute()
        val body = response.body ?: throw java.io.IOException("Empty response body from $videoUri")
        val contentLength = body.contentLength()
        FileOutputStream(tempFile).use { fos ->
            body.byteStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                var totalRead = 0L
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    fos.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    if (contentLength > 0) {
                        onProgress((totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
        }
        tempFile
    }

    private data class HlsSegment(
        val url: String,
        val durationSec: Double,
        val byteRangeOffset: Long?,
        val byteRangeLength: Long?,
        val keyBytes: ByteArray?,
        val ivBytes: ByteArray?,
    )

    private fun parseHlsAttributes(line: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = Regex("""([A-Z0-9\-]+)=(?:"([^"]*)"|([^,]*))""")
        for (match in regex.findAll(line)) {
            val key = match.groupValues[1]
            val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
            result[key] = value
        }
        return result
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.removePrefix("0x").removePrefix("0X")
        val padded = if (clean.length % 2 != 0) "0$clean" else clean
        val bytes = ByteArray(padded.length / 2)
        for (i in bytes.indices) {
            val idx = i * 2
            bytes[i] = padded.substring(idx, idx + 2).toInt(16).toByte()
        }
        return bytes
    }

    private fun sequenceNumberToIv(seq: Long): ByteArray {
        val iv = ByteArray(16)
        for (i in 0..7) {
            iv[15 - i] = ((seq shr (i * 8)) and 0xFF).toByte()
        }
        return iv
    }

    private fun decryptAes128(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        return runCatching {
            val cipher = try {
                Cipher.getInstance("AES/CBC/PKCS7Padding")
            } catch (e: Exception) {
                Cipher.getInstance("AES/CBC/PKCS5Padding")
            }
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
            cipher.doFinal(data)
        }.getOrElse {
            runCatching {
                val noPad = Cipher.getInstance("AES/CBC/NoPadding")
                noPad.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
                noPad.doFinal(data)
            }.getOrDefault(data)
        }
    }

    private fun downloadBytes(url: String, headers: Map<String, String>): ByteArray {
        val request = Request.Builder().url(url)
        headers.forEach { (k, v) -> request.header(k, v) }
        val response = okHttpClient.newCall(request.build()).execute()
        return response.body?.bytes() ?: ByteArray(0)
    }

    private fun downloadSegmentBytes(segment: HlsSegment, headers: Map<String, String>): ByteArray {
        if (segment.url.startsWith("data:", ignoreCase = true)) {
            val comma = segment.url.indexOf(',')
            if (comma >= 0) {
                val meta = segment.url.substring(5, comma)
                val data = segment.url.substring(comma + 1)
                return if (meta.contains(";base64", ignoreCase = true)) {
                    runCatching {
                        android.util.Base64.decode(data, android.util.Base64.DEFAULT)
                    }.getOrElse {
                        java.util.Base64.getDecoder().decode(data)
                    }
                } else {
                    var decodedStr = data
                    while (decodedStr.contains("%25") || decodedStr.contains("%23EXT", ignoreCase = true)) {
                        val next = runCatching {
                            val protected = decodedStr.replace("+", "%2B")
                            java.net.URLDecoder.decode(protected, "UTF-8")
                        }.getOrNull()
                        if (next == null || next == decodedStr) break
                        decodedStr = next
                    }
                    val protected = decodedStr.replace("+", "%2B")
                    java.net.URLDecoder.decode(protected, "UTF-8").toByteArray(Charsets.UTF_8)
                }
            }
            return ByteArray(0)
        }
        val request = Request.Builder().url(segment.url)
        headers.forEach { (k, v) -> request.header(k, v) }
        if (segment.byteRangeOffset != null && segment.byteRangeLength != null) {
            val start = segment.byteRangeOffset
            val end = segment.byteRangeOffset + segment.byteRangeLength - 1
            request.header("Range", "bytes=$start-$end")
        }
        val response = okHttpClient.newCall(request.build()).execute()
        return response.body?.bytes() ?: ByteArray(0)
    }

    private fun resolveUri(base: String, relative: String): String {
        if (relative.startsWith("http://") || relative.startsWith("https://") || relative.startsWith("data:")) return relative
        return try {
            URI(base).resolve(relative).toString()
        } catch (e: Exception) {
            val prefix = base.substringBeforeLast('/') + '/'
            prefix + relative.removePrefix("/")
        }
    }

    private fun readManifestText(uri: Uri, headers: Map<String, String>): String {
        if (uri.scheme == "file") {
            return File(uri.path.orEmpty()).readText(Charsets.UTF_8)
        }
        val request = Request.Builder().url(uri.toString())
        headers.forEach { (k, v) -> request.header(k, v) }
        val response = okHttpClient.newCall(request.build()).execute()
        return response.body?.string().orEmpty()
    }

    private fun isHls(uri: Uri): Boolean {
        val path = uri.path?.lowercase().orEmpty()
        if (path.endsWith(".m3u8") || path.endsWith(".m3u")) return true
        if (uri.scheme == "file") {
            val f = File(uri.path.orEmpty())
            if (f.isFile && f.length() < 2_000_000) {
                val head = runCatching {
                    f.inputStream().use { String(it.readNBytes(20), Charsets.UTF_8) }
                }.getOrNull().orEmpty()
                if (head.startsWith("#EXTM3U", ignoreCase = true)) return true
            }
        }
        return false
    }

    private fun resampleAndDownmixTo16kMono(
        inputPcm: ByteArray,
        inSampleRate: Int,
        inChannels: Int,
    ): ByteArray {
        if (inputPcm.isEmpty()) return inputPcm

        // 1. Convert input bytes to 16-bit shorts
        val inShorts = ByteBuffer.wrap(inputPcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val totalFrames = inShorts.remaining() / inChannels
        if (totalFrames <= 0) return ByteArray(0)

        // 2. Downmix to Mono (ShortArray)
        val monoShorts = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            var sum = 0
            for (ch in 0 until inChannels) {
                sum += inShorts.get(i * inChannels + ch)
            }
            monoShorts[i] = (sum / inChannels).coerceIn(-32768, 32767).toShort()
        }

        // 3. Resample to 16,000 Hz if needed
        val outShorts = if (inSampleRate == TARGET_SAMPLE_RATE) {
            monoShorts
        } else {
            val ratio = TARGET_SAMPLE_RATE.toDouble() / inSampleRate.toDouble()
            val outLength = (totalFrames * ratio).toInt()
            val resampled = ShortArray(outLength)
            for (i in 0 until outLength) {
                val srcPos = i / ratio
                val srcIndex = srcPos.toInt()
                val frac = srcPos - srcIndex
                if (srcIndex + 1 < monoShorts.size) {
                    val s1 = monoShorts[srcIndex]
                    val s2 = monoShorts[srcIndex + 1]
                    resampled[i] = (s1 + frac * (s2 - s1)).toInt().coerceIn(-32768, 32767).toShort()
                } else if (srcIndex < monoShorts.size) {
                    resampled[i] = monoShorts[srcIndex]
                }
            }
            resampled
        }

        // 4. Convert back to ByteArray (Little Endian)
        val outBytes = ByteArray(outShorts.size * 2)
        ByteBuffer.wrap(outBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(outShorts)
        return outBytes
    }

    private fun writeWavHeader(
        out: FileOutputStream,
        pcmDataSize: Int,
        sampleRate: Int,
        channels: Int,
    ) {
        val header = buildWavHeader(pcmDataSize, sampleRate, channels)
        out.write(header, 0, 44)
    }
}
