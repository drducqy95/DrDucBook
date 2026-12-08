package io.legado.app.model.audiobook

import android.os.Environment
import io.legado.app.domain.model.AudiobookBookManifest
import io.legado.app.domain.model.AudiobookChapterInfo
import io.legado.app.domain.model.AudiobookSummaryItem
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx
import java.io.File

object AudiobookStorage {

    private const val MANIFEST_FILE_NAME = "audiobook_manifest.json"
    private const val PLAYLIST_FILE_NAME = "playlist.m3u"

    fun audiobookRoot(): File {
        val externalStorage = Environment.getExternalStorageDirectory()
        val primaryDir = File(externalStorage, "DrDucBook/Audiobooks")
        if (primaryDir.exists() || primaryDir.mkdirs()) {
            return primaryDir
        }
        val appFilesDir = File(appCtx.getExternalFilesDir(null), "Audiobooks")
        if (appFilesDir.exists() || appFilesDir.mkdirs()) {
            return appFilesDir
        }
        return File(appCtx.filesDir, "Audiobooks").apply { mkdirs() }
    }

    fun getBookDir(bookName: String): File {
        val safeName = sanitizeFileName(bookName)
        return File(audiobookRoot(), safeName).apply { mkdirs() }
    }

    fun formatChapterFileName(index: Int, title: String, ext: String): String {
        val safeTitle = sanitizeFileName(title)
        val extension = ext.trimStart('.')
        return "Chương %03d - %s.%s".format(index + 1, safeTitle, extension)
    }

    fun isChapterCached(
        bookName: String,
        chapterIndex: Int,
        modelId: String,
        voiceId: Int,
    ): Boolean {
        val manifest = loadManifest(bookName) ?: return false
        val info = manifest.chapters.firstOrNull { it.index == chapterIndex } ?: return false
        if (info.ttsModelId.isNotBlank() && info.ttsModelId != modelId) return false
        if (info.voiceId != voiceId) return false
        val bookDir = getBookDir(bookName)
        val file = File(bookDir, info.fileName)
        return file.isFile && file.length() > 1024L
    }

    fun getValidChapterAudioFile(
        bookName: String,
        chapterIndex: Int,
        modelId: String,
        voiceId: Int,
    ): File? {
        val manifest = loadManifest(bookName) ?: return null
        val info = manifest.chapters.firstOrNull { it.index == chapterIndex } ?: return null
        if (info.ttsModelId.isNotBlank() && info.ttsModelId != modelId) return null
        if (info.voiceId != voiceId) return null
        val file = File(getBookDir(bookName), info.fileName)
        return if (file.isFile && file.length() > 1024L) file else null
    }

    fun getChapterAudioInfo(bookName: String, chapterIndex: Int): AudiobookChapterInfo? {
        val manifest = loadManifest(bookName) ?: return null
        return manifest.chapters.firstOrNull { it.index == chapterIndex }
    }

    fun deleteChapterAudio(bookName: String, chapterIndex: Int) {
        val manifest = loadManifest(bookName) ?: return
        val bookDir = getBookDir(bookName)
        val info = manifest.chapters.firstOrNull { it.index == chapterIndex }
        if (info != null) {
            File(bookDir, info.fileName).delete()
            val updated = manifest.chapters.filterNot { it.index == chapterIndex }
            saveManifest(manifest.copy(chapters = updated))
            updatePlaylist(bookName, updated)
        }
    }

    fun saveChapterAudio(
        bookName: String,
        bookAuthor: String = "",
        bookUrl: String = "",
        coverUrl: String = "",
        chapterIndex: Int,
        chapterTitle: String,
        pcmSamples: FloatArray,
        sampleRate: Int,
        modelId: String,
        voiceId: Int,
        voiceName: String,
        speed: Float = 1.0f,
        format: String = "mp3",
        bitrateKbps: Int = 128,
    ): File {
        val bookDir = getBookDir(bookName)
        val currentManifest = loadManifest(bookName)

        // Voice Invalidation: Check if an old chapter file exists with different voice/model
        val oldInfo = currentManifest?.chapters?.firstOrNull { it.index == chapterIndex }
        if (oldInfo != null && (oldInfo.voiceId != voiceId || oldInfo.ttsModelId != modelId)) {
            File(bookDir, oldInfo.fileName).delete()
        }

        val fileName = formatChapterFileName(chapterIndex, chapterTitle, format)
        val outputFile = File(bookDir, fileName)
        AudiobookEncoder.encode(pcmSamples, sampleRate, format, bitrateKbps, outputFile)

        val durationMs = (pcmSamples.size.toLong() * 1000L) / sampleRate
        val newInfo = AudiobookChapterInfo(
            index = chapterIndex,
            title = chapterTitle,
            fileName = fileName,
            durationMs = durationMs,
            sizeBytes = outputFile.length(),
            ttsModelId = modelId,
            voiceId = voiceId,
            format = format,
        )

        val existingChapters = currentManifest?.chapters.orEmpty().filterNot { it.index == chapterIndex }
        val updatedChapters = (existingChapters + newInfo).sortedBy { it.index }

        val newManifest = (currentManifest ?: AudiobookBookManifest(
            bookName = bookName,
            bookAuthor = bookAuthor,
            bookUrl = bookUrl,
            coverUrl = coverUrl,
            ttsModelId = modelId,
            voiceId = voiceId,
            voiceName = voiceName,
            speed = speed,
            format = format,
            bitrateKbps = bitrateKbps,
            totalChapters = updatedChapters.size,
        )).copy(
            voiceId = voiceId,
            voiceName = voiceName,
            ttsModelId = modelId,
            format = format,
            chapters = updatedChapters,
            totalChapters = maxOf(currentManifest?.totalChapters ?: 0, updatedChapters.size),
        )

        saveManifest(newManifest)
        updatePlaylist(bookName, updatedChapters)
        return outputFile
    }

    fun loadManifest(bookName: String): AudiobookBookManifest? {
        val file = File(getBookDir(bookName), MANIFEST_FILE_NAME)
        if (!file.isFile) return null
        return runCatching {
            val json = JSONObject(file.readText())
            val chaptersJson = json.optJSONArray("chapters") ?: JSONArray()
            val chapters = (0 until chaptersJson.length()).map { idx ->
                val obj = chaptersJson.getJSONObject(idx)
                AudiobookChapterInfo(
                    index = obj.getInt("index"),
                    title = obj.getString("title"),
                    fileName = obj.getString("fileName"),
                    durationMs = obj.optLong("durationMs", 0L),
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                    ttsModelId = obj.optString("ttsModelId", ""),
                    voiceId = obj.optInt("voiceId", 0),
                    format = obj.optString("format", "mp3"),
                )
            }
            AudiobookBookManifest(
                bookName = json.getString("bookName"),
                bookAuthor = json.optString("bookAuthor", ""),
                bookUrl = json.optString("bookUrl", ""),
                coverUrl = json.optString("coverUrl", ""),
                ttsModelId = json.optString("ttsModelId", ""),
                voiceId = json.optInt("voiceId", 0),
                voiceName = json.optString("voiceName", ""),
                speed = json.optDouble("speed", 1.0).toFloat(),
                format = json.optString("format", "mp3"),
                bitrateKbps = json.optInt("bitrateKbps", 128),
                totalChapters = json.optInt("totalChapters", chapters.size),
                generatedAtEpochMillis = json.optLong("generatedAt", System.currentTimeMillis()),
                chapters = chapters,
            )
        }.getOrNull()
    }

    fun saveManifest(manifest: AudiobookBookManifest) {
        val file = File(getBookDir(manifest.bookName), MANIFEST_FILE_NAME)
        val json = JSONObject().apply {
            put("bookName", manifest.bookName)
            put("bookAuthor", manifest.bookAuthor)
            put("bookUrl", manifest.bookUrl)
            put("coverUrl", manifest.coverUrl)
            put("ttsModelId", manifest.ttsModelId)
            put("voiceId", manifest.voiceId)
            put("voiceName", manifest.voiceName)
            put("speed", manifest.speed.toDouble())
            put("format", manifest.format)
            put("bitrateKbps", manifest.bitrateKbps)
            put("totalChapters", manifest.totalChapters)
            put("generatedAt", manifest.generatedAtEpochMillis)
            put("chapters", JSONArray().apply {
                manifest.chapters.forEach { c ->
                    put(JSONObject().apply {
                        put("index", c.index)
                        put("title", c.title)
                        put("fileName", c.fileName)
                        put("durationMs", c.durationMs)
                        put("sizeBytes", c.sizeBytes)
                        put("ttsModelId", c.ttsModelId)
                        put("voiceId", c.voiceId)
                        put("format", c.format)
                    })
                }
            })
        }
        file.writeText(json.toString(2))
    }

    fun updatePlaylist(bookName: String, chapters: List<AudiobookChapterInfo>) {
        val playlistFile = File(getBookDir(bookName), PLAYLIST_FILE_NAME)
        val sb = StringBuilder()
        sb.append("#EXTM3U\n")
        chapters.sortedBy { it.index }.forEach { ch ->
            val durationSec = (ch.durationMs / 1000).toInt()
            sb.append("#EXTINF:$durationSec,${ch.title}\n")
            sb.append("${ch.fileName}\n")
        }
        playlistFile.writeText(sb.toString())
    }

    fun listAllAudiobooks(): List<AudiobookSummaryItem> {
        val root = audiobookRoot()
        val dirs = root.listFiles()?.filter { it.isDirectory }.orEmpty()
        return dirs.mapNotNull { dir ->
            val manifest = loadManifest(dir.name) ?: return@mapNotNull null
            val totalBytes = manifest.chapters.sumOf { it.sizeBytes }
            AudiobookSummaryItem(
                bookName = manifest.bookName,
                bookAuthor = manifest.bookAuthor,
                bookUrl = manifest.bookUrl,
                coverUrl = manifest.coverUrl,
                completedChapters = manifest.chapters.size,
                totalChapters = manifest.totalChapters,
                totalSizeBytes = totalBytes,
                voiceName = manifest.voiceName,
                format = manifest.format,
                directoryPath = dir.absolutePath,
            )
        }.sortedBy { it.bookName.lowercase() }
    }

    fun deleteAudiobook(bookName: String): Boolean {
        val bookDir = getBookDir(bookName)
        return bookDir.deleteRecursively()
    }

    fun readWavSamplesAndRate(file: File): Pair<FloatArray, Int> {
        if (!file.isFile || file.length() <= 44) return FloatArray(0) to 24000
        val bytes = file.readBytes()
        val sampleRate = java.nio.ByteBuffer.wrap(bytes, 24, 4)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN).int.takeIf { it in 8000..96000 } ?: 24000
        val dataSize = bytes.size - 44
        val shorts = dataSize / 2
        val samples = FloatArray(shorts)
        val buf = java.nio.ByteBuffer.wrap(bytes, 44, dataSize).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until shorts) {
            samples[i] = buf.short.toFloat() / Short.MAX_VALUE
        }
        return samples to sampleRate
    }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
}
