package io.legado.app.help.media.subtitle

import java.io.InputStream
import java.util.Locale
import java.util.regex.Pattern

object VideoSubtitleParser {

    private val HTML_TAG_PATTERN = Pattern.compile("""<[^>]+>""")
    private val TIMECODE_ARROW_PATTERN = Pattern.compile("""-->""")
    private val WEBVTT_HEADER_PATTERN = Pattern.compile("""^WEBVTT.*""", Pattern.CASE_INSENSITIVE)

    fun parse(content: String, format: SubtitleFormat = SubtitleFormat.AUTO): List<SubtitleCue> {
        val unFenced = content.removePrefix("\uFEFF")
            .replace(Regex("""^```[a-zA-Z]*\r?\n?""", RegexOption.MULTILINE), "")
            .replace(Regex("""\r?\n?```\s*$$""", RegexOption.MULTILINE), "")
            .trim()
        val cleanContent = unFenced.replace("\r\n", "\n").replace('\r', '\n')
        val detectedFormat = if (format == SubtitleFormat.AUTO) detectFormat(cleanContent) else format

        return when (detectedFormat) {
            SubtitleFormat.WEBVTT -> parseWebVtt(cleanContent)
            SubtitleFormat.SRT, SubtitleFormat.AUTO -> parseSrt(cleanContent)
        }
    }

    fun parseFromStream(inputStream: InputStream, format: SubtitleFormat = SubtitleFormat.AUTO): List<SubtitleCue> {
        val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parse(content, format)
    }

    private fun detectFormat(content: String): SubtitleFormat {
        val firstLines = content.lineSequence().take(5).joinToString("\n")
        return if (WEBVTT_HEADER_PATTERN.matcher(firstLines.trim()).find()) {
            SubtitleFormat.WEBVTT
        } else {
            SubtitleFormat.SRT
        }
    }

    private val SRT_BLOCK_DELIMITER = Regex("""\n\s*\n+""")

    private fun parseSrt(content: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val blocks = content.split(SRT_BLOCK_DELIMITER)
        var currentIndex = 1

        for (block in blocks) {
            val lines = block.trim().lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) continue

            var timeLineIndex = -1
            for (i in lines.indices) {
                if (lines[i].contains("-->")) {
                    timeLineIndex = i
                    break
                }
            }
            if (timeLineIndex == -1) continue

            val timeLine = lines[timeLineIndex]
            val (startTimeMs, endTimeMs) = parseTimeInterval(timeLine) ?: continue
            val textLines = lines.drop(timeLineIndex + 1)
            val text = cleanSubtitleText(textLines.joinToString("\n"))
            if (text.isNotBlank()) {
                val index = lines.getOrNull(0)?.toIntOrNull() ?: currentIndex
                cues.add(SubtitleCue(index = index, startTimeMs = startTimeMs, endTimeMs = endTimeMs, originalText = text))
                currentIndex++
            }
        }
        return cues
    }

    private fun parseWebVtt(content: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val lines = content.lines()
        var i = 0
        var currentIndex = 1

        // Skip WEBVTT header and metadata comments
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty() || line.startsWith("WEBVTT", ignoreCase = true) || line.startsWith("NOTE") ||
                line.startsWith("STYLE") || line.startsWith("REGION")
            ) {
                // If it's a multi-line NOTE/STYLE block, advance until next blank line
                if (line.startsWith("NOTE") || line.startsWith("STYLE") || line.startsWith("REGION")) {
                    while (i < lines.size && lines[i].isNotBlank()) {
                        i++
                    }
                } else {
                    i++
                }
            } else {
                break
            }
        }

        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) {
                i++
                continue
            }

            var parsedIndex: Int? = null
            var timeLine: String? = null

            if (line.contains("-->")) {
                timeLine = line
            } else {
                parsedIndex = line.toIntOrNull()
                i++
                if (i < lines.size && lines[i].contains("-->")) {
                    timeLine = lines[i].trim()
                }
            }

            if (timeLine == null) {
                i++
                continue
            }

            val (startTimeMs, endTimeMs) = parseTimeInterval(timeLine) ?: run {
                i++
                return@run null
            } ?: run {
                i++
                continue
            }

            i++
            val textBuilder = StringBuilder()
            while (i < lines.size && lines[i].isNotBlank()) {
                if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                textBuilder.append(lines[i].trim())
                i++
            }

            val text = cleanSubtitleText(textBuilder.toString())
            if (text.isNotBlank()) {
                cues.add(
                    SubtitleCue(
                        index = parsedIndex ?: currentIndex,
                        startTimeMs = startTimeMs,
                        endTimeMs = endTimeMs,
                        originalText = text,
                    )
                )
                currentIndex++
            }
        }
        return cues
    }

    private fun parseTimeInterval(timeLine: String): Pair<Long, Long>? {
        val parts = TIMECODE_ARROW_PATTERN.split(timeLine)
        if (parts.size != 2) return null
        val startToken = parts[0].trim().split(Pattern.compile("""\s+"""))[0]
        val endToken = parts[1].trim().split(Pattern.compile("""\s+"""))[0]

        val startMs = parseTimestamp(startToken)
        val endMs = parseTimestamp(endToken)
        if (startMs < 0 || endMs < 0 || endMs < startMs) return null
        return startMs to endMs
    }

    fun parseTimestamp(timeStr: String): Long {
        val clean = timeStr.trim().replace(',', '.')
        val parts = clean.split(':')
        if (parts.isEmpty()) return -1L

        return runCatching {
            when (parts.size) {
                3 -> {
                    val hours = parts[0].toLong()
                    val minutes = parts[1].toLong()
                    val secParts = parts[2].split('.')
                    val seconds = secParts[0].toLong()
                    val millis = parseMillis(secParts.getOrNull(1))
                    hours * 3600000L + minutes * 60000L + seconds * 1000L + millis
                }
                2 -> {
                    val minutes = parts[0].toLong()
                    val secParts = parts[1].split('.')
                    val seconds = secParts[0].toLong()
                    val millis = parseMillis(secParts.getOrNull(1))
                    minutes * 60000L + seconds * 1000L + millis
                }
                1 -> {
                    val secParts = parts[0].split('.')
                    val seconds = secParts[0].toLong()
                    val millis = parseMillis(secParts.getOrNull(1))
                    seconds * 1000L + millis
                }
                else -> -1L
            }
        }.getOrDefault(-1L)
    }

    private fun parseMillis(subStr: String?): Long {
        if (subStr.isNullOrEmpty()) return 0L
        val digits = subStr.take(3).padEnd(3, '0')
        return digits.toLongOrNull() ?: 0L
    }

    fun formatTimestampVtt(timeMs: Long): String {
        val totalMs = timeMs.coerceAtLeast(0L)
        val hours = totalMs / 3600000L
        val minutes = (totalMs % 3600000L) / 60000L
        val seconds = (totalMs % 60000L) / 1000L
        val millis = totalMs % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", hours, minutes, seconds, millis)
    }

    fun toWebVttString(
        cues: List<SubtitleCue>,
        mode: SubtitleDisplayMode = SubtitleDisplayMode.VIETNAMESE_ONLY,
        offsetMs: Long = 0L,
    ): String {
        val sb = StringBuilder("WEBVTT\n\n")
        var count = 1
        for (cue in cues) {
            val shifted = cue.withOffset(offsetMs)
            if (shifted.endTimeMs <= 0L) continue // Offset shifted cue completely before 0:00

            val text = when (mode) {
                SubtitleDisplayMode.VIETNAMESE_ONLY -> {
                    shifted.translatedText?.takeIf { it.isNotBlank() } ?: shifted.originalText
                }
                SubtitleDisplayMode.BILINGUAL -> {
                    val trans = shifted.translatedText?.takeIf { it.isNotBlank() }
                    if (trans != null && trans != shifted.originalText) {
                        "${shifted.originalText}\n$trans"
                    } else {
                        shifted.originalText
                    }
                }
                SubtitleDisplayMode.ORIGINAL_ONLY -> shifted.originalText
            }
            if (text.isBlank()) continue

            sb.append(count).append("\n")
            sb.append(formatTimestampVtt(shifted.startTimeMs))
                .append(" --> ")
                .append(formatTimestampVtt(shifted.endTimeMs))
                .append("\n")
            sb.append(text).append("\n\n")
            count++
        }
        return sb.toString()
    }

    fun cleanSubtitleText(raw: String): String {
        var text = HTML_TAG_PATTERN.matcher(raw).replaceAll("")
        text = text.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
        return text.trim()
    }
}
