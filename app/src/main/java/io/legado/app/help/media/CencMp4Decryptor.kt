package io.legado.app.help.media

import android.content.Context
import io.legado.app.constant.AppLog
import io.legado.app.constant.FeatureFlags
import io.legado.app.domain.model.MediaProtocol
import io.legado.app.domain.model.ResolvedMediaVariant
import io.legado.app.help.http.okHttpClient
import io.legado.app.nativecore.DrDucNativeBridge
import io.legado.app.utils.MD5Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Arrays
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Universal Native Decryptor for CENC (Common Encryption - ISO/IEC 23001-7) MP4 videos.
 * Resolves progressive MP4 files encrypted with ClearKey/AES-128-CTR (e.g. ByteDance short dramas)
 * which AndroidX Media3 / ExoPlayer Mp4Extractor cannot parse directly without throwing
 * "Invalid NAL length" parser errors.
 */
object CencMp4Decryptor {

    private const val CACHE_DIR_NAME = "vbook_media_cache"
    private const val MAX_CACHE_FILES = 30
    private const val MAX_FILE_SIZE_BYTES = 1024L * 1024L * 1024L // 1 GB limit

    fun isCandidate(variant: ResolvedMediaVariant): Boolean {
        if (!variant.drmScheme.equals("clearkey", ignoreCase = true)) return false
        if (variant.drmKeys.isNullOrBlank()) return false
        val uri = variant.uri.lowercase()
        if (uri.contains(".m3u8") || uri.contains(".mpd")) {
            // HLS and DASH are handled natively by ExoPlayer ClearKey session
            return false
        }
        return uri.contains(".mp4") ||
                uri.contains("mime_type=video_mp4") ||
                variant.mimeType.contains("mp4", ignoreCase = true) ||
                variant.protocol == MediaProtocol.DIRECT
    }

    fun buildCacheKey(url: String, drmKeys: String): String {
        val cleanKeys = drmKeys.trim()
        val canonicalPath = when {
            url.contains("/video/") -> "video/" + url.substringAfter("/video/").substringBefore("?")
            url.contains("/tos/") -> "tos/" + url.substringAfter("/tos/").substringBefore("?")
            else -> url.substringBefore("?")
        }
        return if (cleanKeys.isNotBlank()) {
            "$canonicalPath#$cleanKeys"
        } else {
            canonicalPath
        }
    }

    fun decryptUrlToCache(
        context: Context,
        url: String,
        headers: Map<String, String>,
        drmKeys: String,
    ): File {
        val cacheDir = File(context.externalCacheDir ?: context.cacheDir, CACHE_DIR_NAME)
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val cacheKey = buildCacheKey(url, drmKeys)
        val fileHash = MD5Utils.md5Encode(cacheKey)
        val targetFile = File(cacheDir, "$fileHash.mp4")

        if (targetFile.exists() && targetFile.length() > 0) {
            AppLog.put("CencMp4Decryptor: Cache hit for ${targetFile.name} (${targetFile.length()} bytes)")
            return targetFile
        }

        val partFile = File(cacheDir, "$fileHash.part")
        val tmpFile = File(cacheDir, "$fileHash.tmp")

        try {
            AppLog.put("CencMp4Decryptor: Downloading CENC MP4 from $url...")
            downloadFile(url, headers, partFile)

            if (!partFile.exists() || partFile.length() == 0L) {
                throw IOException("Downloaded MP4 file is empty")
            }
            if (partFile.length() > MAX_FILE_SIZE_BYTES) {
                throw IOException("MP4 file exceeds max supported size: ${partFile.length()} bytes")
            }

            AppLog.put("CencMp4Decryptor: Decrypting ${partFile.length()} bytes...")
            val success = decryptFile(partFile, tmpFile, drmKeys)
            if (success && tmpFile.exists() && tmpFile.length() > 0) {
                if (tmpFile.renameTo(targetFile) || copyFile(tmpFile, targetFile)) {
                    AppLog.put("CencMp4Decryptor: Decryption successful -> ${targetFile.name}")
                    pruneCache(cacheDir)
                    return targetFile
                }
            }
            throw IOException("Decryption failed to produce valid output")
        } finally {
            partFile.delete()
            tmpFile.delete()
        }
    }

    suspend fun resolveDecryptedLocalMedia(
        context: Context,
        variant: ResolvedMediaVariant,
    ): ResolvedMediaVariant = withContext(Dispatchers.IO) {
        if (!isCandidate(variant)) return@withContext variant
        val drmKeys = variant.drmKeys ?: return@withContext variant

        try {
            val targetFile = decryptUrlToCache(context, variant.uri, variant.headers, drmKeys)
            variant.copy(
                uri = targetFile.toURI().toString(),
                protocol = MediaProtocol.DIRECT,
                mimeType = "video/mp4",
                drmScheme = null,
                drmKeys = null,
                downloadSupported = true,
            )
        } catch (error: Throwable) {
            AppLog.put("CencMp4Decryptor: Error resolving decrypted media", error)
            variant
        }
    }

    private val cencDownloadClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .callTimeout(0, TimeUnit.SECONDS)
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun downloadFile(url: String, headers: Map<String, String>, outputFile: File) {
        val maxAttempts = 3
        var lastError: Throwable? = null

        for (attempt in 1..maxAttempts) {
            try {
                val existingLength = if (outputFile.exists()) outputFile.length() else 0L
                val requestBuilder = Request.Builder().url(url)
                headers.forEach { (k, v) ->
                    if (v.isNotBlank()) requestBuilder.header(k, v)
                }

                if (existingLength > 0L) {
                    requestBuilder.header("Range", "bytes=$existingLength-")
                }

                val response = cencDownloadClient.newCall(requestBuilder.build()).execute()
                val responseCode = response.code
                val isPartial = responseCode == 206
                val isOk = responseCode == 200

                if (!isOk && !isPartial) {
                    if (responseCode == 416) {
                        // Range Not Satisfiable: file might already be complete
                        AppLog.put("CencMp4Decryptor: HTTP 416 Range Not Satisfiable, assuming existing file complete (${existingLength} bytes)")
                        return
                    }
                    throw IOException("Download failed with HTTP $responseCode: ${response.message}")
                }

                val body = response.body ?: throw IOException("Empty response body from media server")
                val append = isPartial && existingLength > 0L
                FileOutputStream(outputFile, append).use { out ->
                    body.byteStream().use { input ->
                        input.copyTo(out)
                    }
                }

                if (outputFile.exists() && outputFile.length() > 0L) {
                    AppLog.put("CencMp4Decryptor: Successfully downloaded ${outputFile.length()} bytes (attempt $attempt)")
                    return
                }
            } catch (e: Throwable) {
                lastError = e
                AppLog.put("CencMp4Decryptor: Download attempt $attempt failed for $url: ${e.message}")
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(1000L * attempt)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw IOException("Download interrupted", e)
                    }
                }
            }
        }

        throw IOException("Failed to download CENC MP4 after $maxAttempts attempts: ${lastError?.message}", lastError)
    }

    fun decryptFile(inputFile: File, outputFile: File, drmKeys: String): Boolean {
        if (!inputFile.isFile || inputFile.length() <= 0L || drmKeys.isBlank()) return false

        if (isRustNativeEnabled()) {
            val nativeOk = DrDucNativeBridge.decryptCencMp4File(
                inputPath = inputFile.absolutePath,
                outputPath = outputFile.absolutePath,
                drmKeysSpec = drmKeys,
            )
            if (nativeOk && outputFile.isFile && outputFile.length() > 0L) {
                return true
            }
        }

        return decryptFileKotlin(inputFile, outputFile, drmKeys)
    }

    internal fun decryptFileKotlin(inputFile: File, outputFile: File, drmKeys: String): Boolean {
        Files.copy(inputFile.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)

        RandomAccessFile(outputFile, "rw").use { raf ->
            val channel = raf.channel
            val fileSize = channel.size()
            if (fileSize > Int.MAX_VALUE) return false
            val buffer = channel.map(FileChannel.MapMode.READ_WRITE, 0, fileSize)
            val result = decryptMappedBuffer(buffer, drmKeys)
            buffer.force()
            return result
        }
    }

    private fun isRustNativeEnabled(): Boolean {
        return runCatching { FeatureFlags.rustNativeCore }.getOrDefault(true) &&
            DrDucNativeBridge.isAvailable
    }

    private fun decryptMappedBuffer(buffer: MappedByteBuffer, drmKeys: String): Boolean {
        val length = buffer.capacity()
        val moovOffset = findBox(buffer, 0, length, "moov")
        if (moovOffset < 0) {
            AppLog.put("CencMp4Decryptor: 'moov' box not found")
            return false
        }
        val moovSize = buffer.getInt(moovOffset)
        var curr = moovOffset + 8
        val moovEnd = (moovOffset + moovSize).coerceAtMost(length)

        var decryptedAnyTrack = false

        while (curr < moovEnd - 8) {
            val boxSize = buffer.getInt(curr)
            if (boxSize <= 0 || curr + boxSize > moovEnd) break
            val tag = readTag(buffer, curr + 4)
            if ("trak" == tag) {
                if (processTrak(buffer, curr + 8, curr + boxSize, drmKeys)) {
                    decryptedAnyTrack = true
                }
            }
            curr += boxSize
        }

        return decryptedAnyTrack
    }

    private fun processTrak(buffer: MappedByteBuffer, trakStart: Int, trakEnd: Int, drmKeys: String): Boolean {
        val mdiaOffset = findBox(buffer, trakStart, trakEnd, "mdia")
        if (mdiaOffset < 0) return false
        val minfOffset = findBox(buffer, mdiaOffset + 8, mdiaOffset + buffer.getInt(mdiaOffset), "minf")
        if (minfOffset < 0) return false
        val stblOffset = findBox(buffer, minfOffset + 8, minfOffset + buffer.getInt(minfOffset), "stbl")
        if (stblOffset < 0) return false
        val stblEnd = (stblOffset + buffer.getInt(stblOffset)).coerceAtMost(trakEnd)

        val stsdOffset = findBox(buffer, stblOffset + 8, stblEnd, "stsd")
        val stszOffset = findBox(buffer, stblOffset + 8, stblEnd, "stsz")
        val stscOffset = findBox(buffer, stblOffset + 8, stblEnd, "stsc")
        val stcoOffset = findBox(buffer, stblOffset + 8, stblEnd, "stco")
        val co64Offset = findBox(buffer, stblOffset + 8, stblEnd, "co64")
        val sencOffset = findBox(buffer, stblOffset + 8, stblEnd, "senc")

        if (stsdOffset < 0 || sencOffset < 0 || stszOffset < 0) {
            return false // Track is not CENC encrypted
        }

        // Parse default KID and IV size from tenc if present (stsd child or sinf -> schi -> tenc)
        var defaultKidHex: String? = null
        var defaultIvSize = 8
        val stsdEnd = (stsdOffset + buffer.getInt(stsdOffset)).coerceAtMost(stblEnd)
        val stsdCount = buffer.getInt(stsdOffset + 12)
        var entryOffset = stsdOffset + 16
        for (i in 0 until stsdCount) {
            val entrySize = buffer.getInt(entryOffset)
            if (entrySize <= 0 || entryOffset + entrySize > stsdEnd) break
            val fmt = readTag(buffer, entryOffset + 4)
            if ("encv" == fmt || "enca" == fmt) {
                val fixedBodyOffset = if (fmt == "encv") entryOffset + 86 else entryOffset + 36
                val sinfOffset = findBoxOrFallback(buffer, fixedBodyOffset, entryOffset + 8, entryOffset + entrySize, "sinf")
                if (sinfOffset > 0) {
                    val sinfEnd = (sinfOffset + buffer.getInt(sinfOffset)).coerceAtMost(entryOffset + entrySize)
                    val frmaOffset = findBox(buffer, sinfOffset + 8, sinfEnd, "frma")
                    if (frmaOffset > 0) {
                        val origFmt = ByteArray(4)
                        buffer.position(frmaOffset + 8)
                        buffer.get(origFmt)
                        buffer.position(entryOffset + 4)
                        buffer.put(origFmt)
                        AppLog.put("CencMp4Decryptor: Restored format $fmt -> ${String(origFmt, Charsets.ISO_8859_1)}")
                    }
                    val schiOffset = findBox(buffer, sinfOffset + 8, sinfEnd, "schi")
                    if (schiOffset > 0) {
                        val schiEnd = (schiOffset + buffer.getInt(schiOffset)).coerceAtMost(sinfEnd)
                        val tencInSchi = findBox(buffer, schiOffset + 8, schiEnd, "tenc")
                        if (tencInSchi > 0 && schiEnd >= tencInSchi + 32) {
                            val ivSize = buffer.get(tencInSchi + 15).toInt() and 0xFF
                            if (ivSize == 8 || ivSize == 16) {
                                defaultIvSize = ivSize
                            }
                            val kidBytes = ByteArray(16)
                            buffer.position(tencInSchi + 16)
                            buffer.get(kidBytes)
                            defaultKidHex = bytesToHex(kidBytes)
                        }
                    }
                }
            }
            entryOffset += entrySize
        }

        if (defaultKidHex == null) {
            val tencOffset = findBox(buffer, stsdOffset + 8, stsdEnd, "tenc")
            if (tencOffset > 0 && stsdEnd >= tencOffset + 28) {
                val ivSize = buffer.get(tencOffset + 11).toInt() and 0xFF
                if (ivSize == 8 || ivSize == 16) {
                    defaultIvSize = ivSize
                }
                val kidBytes = ByteArray(16)
                buffer.position(tencOffset + 12)
                buffer.get(kidBytes)
                defaultKidHex = bytesToHex(kidBytes)
            }
        }

        val key = extractKey(drmKeys, defaultKidHex)
        if (key == null || key.size != 16) {
            AppLog.put("CencMp4Decryptor: Invalid ClearKey key length for keys=$drmKeys")
            return false
        }

        // Parse chunk offsets
        val chunkOffsets: LongArray = if (stcoOffset > 0) {
            val count = buffer.getInt(stcoOffset + 12)
            LongArray(count) { idx ->
                buffer.getInt(stcoOffset + 16 + idx * 4).toLong() and 0xFFFFFFFFL
            }
        } else if (co64Offset > 0) {
            val count = buffer.getInt(co64Offset + 12)
            LongArray(count) { idx ->
                buffer.getLong(co64Offset + 16 + idx * 8)
            }
        } else {
            return false
        }

        // Parse stsc (sample to chunk)
        val stscCount = buffer.getInt(stscOffset + 12)
        val firstChunk = IntArray(stscCount)
        val samplesPerChunk = IntArray(stscCount)
        for (i in 0 until stscCount) {
            firstChunk[i] = buffer.getInt(stscOffset + 16 + i * 12)
            samplesPerChunk[i] = buffer.getInt(stscOffset + 20 + i * 12)
        }

        // Parse stsz (sample sizes)
        val uniformSize = buffer.getInt(stszOffset + 12)
        val sampleCount = buffer.getInt(stszOffset + 16)
        val sampleSizes = IntArray(sampleCount)
        if (uniformSize != 0) {
            sampleSizes.fill(uniformSize)
        } else {
            for (i in 0 until sampleCount) {
                sampleSizes[i] = buffer.getInt(stszOffset + 20 + i * 4)
            }
        }

        // Parse senc (sample encryption box)
        val sencFlags = buffer.getInt(sencOffset + 8) and 0x00FFFFFF
        val sencCount = buffer.getInt(sencOffset + 12)
        val hasSubSamples = (sencFlags and 0x02) != 0
        var sencPos = sencOffset + 16

        // Compute sample offsets
        val sampleOffsets = LongArray(sampleCount)
        var currentChunk = 0
        var stscIdx = 0
        var samplesInCurrentChunk = 0
        var currentOffset = 0L

        for (i in 0 until sampleCount) {
            if (samplesInCurrentChunk == 0) {
                while (stscIdx + 1 < stscCount && currentChunk + 1 >= firstChunk[stscIdx + 1]) {
                    stscIdx++
                }
                samplesInCurrentChunk = samplesPerChunk[stscIdx]
                currentOffset = chunkOffsets[currentChunk]
                currentChunk++
            }
            sampleOffsets[i] = currentOffset
            currentOffset += sampleSizes[i]
            samplesInCurrentChunk--
        }

        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        val keySpec = SecretKeySpec(key, "AES")
        val iv = ByteArray(16)
        var sampleBuf = ByteArray(65536)

        val totalSamples = minOf(sampleCount, sencCount)
        for (i in 0 until totalSamples) {
            iv.fill(0)
            buffer.position(sencPos)
            buffer.get(iv, 0, defaultIvSize)
            sencPos += defaultIvSize

            val sOffset = sampleOffsets[i].toInt()
            val sSize = sampleSizes[i]

            if (sampleBuf.size < sSize) {
                sampleBuf = ByteArray(sSize + 4096)
            }

            cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv))
            if (hasSubSamples) {
                val subCount = buffer.getShort(sencPos).toInt() and 0xFFFF
                sencPos += 2
                var subOffset = sOffset
                for (s in 0 until subCount) {
                    val clearBytes = buffer.getShort(sencPos).toInt() and 0xFFFF
                    val encBytes = buffer.getInt(sencPos + 2)
                    sencPos += 6
                    subOffset += clearBytes
                    if (encBytes > 0) {
                        if (sampleBuf.size < encBytes) sampleBuf = ByteArray(encBytes + 4096)
                        buffer.position(subOffset)
                        buffer.get(sampleBuf, 0, encBytes)
                        val written = cipher.update(sampleBuf, 0, encBytes, sampleBuf, 0)
                        if (written > 0) {
                            buffer.position(subOffset)
                            buffer.put(sampleBuf, 0, written)
                        }
                        subOffset += encBytes
                    }
                }
            } else {
                buffer.position(sOffset)
                buffer.get(sampleBuf, 0, sSize)
                cipher.doFinal(sampleBuf, 0, sSize, sampleBuf, 0)
                buffer.position(sOffset)
                buffer.put(sampleBuf, 0, sSize)
            }
        }

        AppLog.put("CencMp4Decryptor: Successfully decrypted $totalSamples samples for track")
        return true
    }

    private fun findBoxOrFallback(
        buffer: ByteBuffer,
        primaryStart: Int,
        fallbackStart: Int,
        end: Int,
        tag: String,
    ): Int {
        if (primaryStart < end - 8) {
            val found = findBox(buffer, primaryStart, end, tag)
            if (found >= 0) return found
        }
        return findBox(buffer, fallbackStart, end, tag)
    }

    private fun findBox(buffer: ByteBuffer, start: Int, end: Int, tag: String): Int {
        var pos = start
        val target = tag.toByteArray(Charsets.ISO_8859_1)
        val tagBytes = ByteArray(4)
        while (pos < end - 8) {
            val size = buffer.getInt(pos)
            if (size <= 0) break
            buffer.position(pos + 4)
            buffer.get(tagBytes)
            if (Arrays.equals(tagBytes, target)) return pos
            pos += size
        }
        return -1
    }

    private fun readTag(buffer: ByteBuffer, pos: Int): String {
        val tagBytes = ByteArray(4)
        buffer.position(pos)
        buffer.get(tagBytes)
        return String(tagBytes, Charsets.ISO_8859_1)
    }

    fun extractKey(drmKeys: String?, defaultKidHex: String? = null): ByteArray? = runCatching {
        if (drmKeys.isNullOrBlank()) return@runCatching null
        val pairs = drmKeys.split(',', ';').mapNotNull { pair ->
            val parts = pair.trim().split(':')
            if (parts.size >= 2) {
                val kid = parts[0].trim().replace("-", "").lowercase()
                val key = parts[1].trim().replace("-", "").lowercase()
                kid to key
            } else if (parts.size == 1 && parts[0].trim().length == 32) {
                "" to parts[0].trim().lowercase()
            } else null
        }
        if (pairs.isEmpty()) return@runCatching null

        val selectedKeyHex = if (!defaultKidHex.isNullOrBlank()) {
            val cleanKid = defaultKidHex.replace("-", "").lowercase()
            pairs.firstOrNull { it.first == cleanKid }?.second ?: pairs.first().second
        } else {
            pairs.first().second
        }

        hexToBytes(selectedKeyHex)
    }.getOrNull()

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim().replace("-", "")
        val bytes = ByteArray(clean.length / 2)
        for (i in bytes.indices) {
            val idx = i * 2
            bytes[i] = clean.substring(idx, idx + 2).toInt(16).toByte()
        }
        return bytes
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }

    private fun copyFile(src: File, dst: File): Boolean = runCatching {
        src.inputStream().use { input ->
            dst.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        true
    }.getOrDefault(false)

    private fun pruneCache(cacheDir: File) {
        runCatching {
            val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".mp4") } ?: return
            if (files.size > MAX_CACHE_FILES) {
                files.sortBy { it.lastModified() }
                val toDelete = files.size - MAX_CACHE_FILES
                for (i in 0 until toDelete) {
                    files[i].delete()
                }
            }
        }
    }
}
