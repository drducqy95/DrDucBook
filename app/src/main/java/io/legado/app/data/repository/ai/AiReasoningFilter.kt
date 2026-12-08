package io.legado.app.data.repository.ai

/**
 * Filter that strips Chain-of-Thought reasoning blocks (e.g. `<think>...</think>`)
 * from streaming AI outputs so that reader and TTS only receive clean translated text.
 * Reasoning content is preserved separately for inspector/metadata inspection.
 */
class AiReasoningFilter {

    private var inThinking = false
    private val buffer = StringBuilder()
    private val reasoningAccumulator = StringBuilder()

    data class FilterResult(
        val cleanText: String,
        val reasoningDelta: String = "",
    )

    /**
     * Processes an incoming streaming chunk and returns clean text along with any extracted reasoning delta.
     */
    @Synchronized
    fun processChunk(chunk: String): FilterResult {
        if (chunk.isEmpty()) return FilterResult("")

        buffer.append(chunk)
        val cleanOutput = StringBuilder()
        val reasoningOutput = StringBuilder()

        while (buffer.isNotEmpty()) {
            if (!inThinking) {
                val thinkStart = buffer.indexOf("<think>")
                if (thinkStart == -1) {
                    // Check if the buffer ends with a partial "<think" prefix
                    val partialIndex = findPartialTagStart(buffer.toString(), "<think>")
                    if (partialIndex != -1) {
                        val emitText = buffer.substring(0, partialIndex)
                        cleanOutput.append(emitText)
                        buffer.delete(0, partialIndex)
                        break
                    } else {
                        cleanOutput.append(buffer.toString())
                        buffer.setLength(0)
                    }
                } else {
                    cleanOutput.append(buffer.substring(0, thinkStart))
                    buffer.delete(0, thinkStart + 7) // 7 = "<think>".length
                    inThinking = true
                }
            } else {
                val thinkEnd = buffer.indexOf("</think>")
                if (thinkEnd == -1) {
                    val partialIndex = findPartialTagStart(buffer.toString(), "</think>")
                    if (partialIndex != -1) {
                        val thinkText = buffer.substring(0, partialIndex)
                        reasoningOutput.append(thinkText)
                        reasoningAccumulator.append(thinkText)
                        buffer.delete(0, partialIndex)
                        break
                    } else {
                        val thinkText = buffer.toString()
                        reasoningOutput.append(thinkText)
                        reasoningAccumulator.append(thinkText)
                        buffer.setLength(0)
                    }
                } else {
                    val thinkText = buffer.substring(0, thinkEnd)
                    reasoningOutput.append(thinkText)
                    reasoningAccumulator.append(thinkText)
                    buffer.delete(0, thinkEnd + 8) // 8 = "</think>".length
                    inThinking = false
                }
            }
        }

        return FilterResult(
            cleanText = cleanOutput.toString(),
            reasoningDelta = reasoningOutput.toString()
        )
    }

    /**
     * Flush any remaining buffered characters at the end of the stream.
     */
    @Synchronized
    fun flush(): FilterResult {
        val remaining = buffer.toString()
        buffer.setLength(0)
        return if (inThinking) {
            reasoningAccumulator.append(remaining)
            FilterResult(cleanText = "", reasoningDelta = remaining)
        } else {
            FilterResult(cleanText = remaining, reasoningDelta = "")
        }
    }

    fun getFullReasoning(): String = reasoningAccumulator.toString()

    companion object {
        /**
         * Checks if the end of [text] matches a non-empty prefix of [tag].
         * Returns the index where the partial tag starts, or -1 if no match.
         */
        private fun findPartialTagStart(text: String, tag: String): Int {
            val maxCheck = minOf(text.length, tag.length - 1)
            for (len in maxCheck downTo 1) {
                if (text.endsWith(tag.substring(0, len))) {
                    return text.length - len
                }
            }
            return -1
        }

        /**
         * Utility to strip `<think>...</think>` from complete text.
         * Returns Pair(cleanText, reasoningContent).
         */
        fun stripReasoning(text: String): Pair<String, String> {
            val thinkRegex = Regex("""<think>([\s\S]*?)(?:</think>|$)""", RegexOption.IGNORE_CASE)
            val reasoning = StringBuilder()
            val clean = thinkRegex.replace(text) { matchResult ->
                reasoning.append(matchResult.groupValues[1])
                ""
            }.trim()
            return Pair(clean, reasoning.toString().trim())
        }
    }
}
