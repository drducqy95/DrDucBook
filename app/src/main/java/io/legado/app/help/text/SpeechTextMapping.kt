package io.legado.app.help.text

/**
 * Bidirectional character index mapping between original (raw) text displayed in reader
 * and normalized compact speech text dispatched to TTS engine / audio synthesizer.
 *
 * Resolves highlight drift caused by:
 * 1. Whitespace collapsing (multiple spaces, newlines, tabs)
 * 2. Invisible / zero-width Unicode stripping (\u200B, \u200C, \u200D, \uFEFF)
 * 3. Special characters & punctuation adjustments
 */
class SpeechTextMapping(
    val rawText: String,
    val speechText: String,
    val baseOffset: Int = 0,
    private val speechToOriginal: IntArray,
    private val originalToSpeech: IntArray,
) {
    /**
     * Backward-compatible property for existing callers expecting `mapping.text`.
     */
    val text: String get() = speechText

    val isEmpty: Boolean get() = speechText.isEmpty()
    val length: Int get() = speechText.length
    val rawLength: Int get() = rawText.length

    /**
     * Returns the absolute character offset in the raw chapter text for a given speech text offset.
     * Guaranteed O(1) lookup with safe clamping.
     */
    fun originalOffsetFor(normalizedOffset: Int, fallback: Int = baseOffset + normalizedOffset): Int {
        if (speechToOriginal.isEmpty()) return fallback
        val clampedIndex = normalizedOffset.coerceIn(0, speechToOriginal.lastIndex)
        return speechToOriginal[clampedIndex]
    }

    /**
     * Returns the speech text character offset for a given raw character offset.
     * Guaranteed O(1) lookup with safe clamping.
     */
    fun speechOffsetFor(rawOffset: Int, fallback: Int = 0): Int {
        if (originalToSpeech.isEmpty()) return fallback
        val relativeOffset = rawOffset - baseOffset
        val clampedIndex = relativeOffset.coerceIn(0, originalToSpeech.lastIndex)
        return originalToSpeech[clampedIndex]
    }

    companion object {
        val EMPTY = SpeechTextMapping(
            rawText = "",
            speechText = "",
            baseOffset = 0,
            speechToOriginal = intArrayOf(0),
            originalToSpeech = intArrayOf(0),
        )

        /**
         * Builds a bidirectional SpeechTextMapping for the provided raw text and base offset.
         */
        fun build(value: String, baseOffset: Int = 0): SpeechTextMapping {
            if (value.isEmpty()) return EMPTY

            val speechSb = StringBuilder(value.length)
            val speechToOrigList = ArrayList<Int>(value.length + 1)
            val origToSpeechArray = IntArray(value.length + 1)

            var pendingWhitespaceRawOffset: Int? = null

            fun flushPendingWhitespace() {
                val rawOff = pendingWhitespaceRawOffset ?: return
                if (speechSb.isNotEmpty()) {
                    speechToOrigList.add(rawOff)
                    speechSb.append(' ')
                }
                pendingWhitespaceRawOffset = null
            }

            for (index in value.indices) {
                val character = value[index]
                val currentRawPos = baseOffset + index
                origToSpeechArray[index] = speechSb.length

                val mapped = when (character) {
                    '\u00A0' -> ' '
                    '\u200B', '\u200C', '\u200D', '\uFEFF' -> null
                    else -> character
                }

                if (mapped == null) {
                    // Stripped character maps to current speech position
                    continue
                }

                if (mapped.isWhitespace()) {
                    if (speechSb.isNotEmpty() && pendingWhitespaceRawOffset == null) {
                        pendingWhitespaceRawOffset = currentRawPos
                    }
                } else {
                    flushPendingWhitespace()
                    speechToOrigList.add(currentRawPos)
                    speechSb.append(mapped)
                    origToSpeechArray[index] = speechSb.length - 1
                }
            }

            // End-of-string boundary
            origToSpeechArray[value.length] = speechSb.length
            if (speechSb.isEmpty()) {
                speechToOrigList.clear()
                speechToOrigList.add(baseOffset)
            } else {
                val endRawPos = baseOffset + value.length
                speechToOrigList.add(endRawPos)
            }

            val speechResult = speechSb.toString()
            return SpeechTextMapping(
                rawText = value,
                speechText = speechResult,
                baseOffset = baseOffset,
                speechToOriginal = speechToOrigList.toIntArray(),
                originalToSpeech = origToSpeechArray,
            )
        }
    }
}

/**
 * Standard utility function used by read-aloud services to sanitize, replace words, and compact
 * text while preserving exact bidirectional character offsets.
 */
fun compactSpeechTextWithOffsets(
    value: String,
    baseOffset: Int = 0,
    scope: String? = null,
): SpeechTextMapping = TtsWordProcessor.processWithMapping(value, baseOffset, scope)
