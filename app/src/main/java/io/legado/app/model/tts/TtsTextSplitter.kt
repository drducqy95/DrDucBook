package io.legado.app.model.tts

/**
 * Shared hierarchical text chunking for local TTS engines (Valtec, VieNeu, ZeroTTS, Piper).
 * Splits long paragraphs at natural sentence boundaries (.!?;\n), then clause boundaries (,:—–"“”«»()（），：),
 * ensuring each chunk preserves full syntactic and prosodic coherence without mid-phrase chopping.
 */
object TtsTextSplitter {
    const val DEFAULT_MAX_CHARS = 260
    const val DEFAULT_MAX_CLAUSE_WORDS = 24
    const val DEFAULT_MAX_CLAUSE_CHARS = 140
    const val MIN_NATURAL_CLAUSE_WORDS = 6
    const val COMMA_SPLIT_WORD_THRESHOLD = 16

    private val SENTENCE_REGEX = Regex("""(?:(?<=[.!?;\n…。！？；])|(?<=[.!?;\n…。！？；]["'”’»]))(?![.!?;\n…。！？；])\s+""")
    private val CLAUSE_REGEX = Regex("""(?<=[,:;—–，：；])\s+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    /**
     * Splits text into natural, linguistically coherent clause-level chunks.
     * Prevents Attention Shortcut and Latent Smearing in flow-matching ODE solvers (VieNeu)
     * while completely eliminating artificial intra-sentence stutters (chém đôi cụm từ tiếng Việt).
     *
     * Rules:
     * 1. Punctuation-first: Always splits at natural sentence terminators (.!?…\n).
     * 2. Clause punctuation: For compound sentences (> 18 words) containing commas, colons, or dashes,
     *    splits by clause punctuation and packs micro-clauses (< 6 words) into natural breath groups.
     * 3. Fluid phrasing: Clauses without punctuation stay intact up to [maxWords] (default 24 words / 140 chars).
     * 4. Whitespace fallback: Only splits at word boundaries if an unpunctuated sentence exceeds [maxWords].
     *    Such splits have no punctuation, signaling downstream stitchers to insert 0ms pause.
     */
    fun splitIntoClauses(
        text: String,
        maxWords: Int = DEFAULT_MAX_CLAUSE_WORDS,
        maxChars: Int = DEFAULT_MAX_CLAUSE_CHARS,
        commaSplitThreshold: Int = COMMA_SPLIT_WORD_THRESHOLD,
    ): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        val rawSentences = trimmed.split(SENTENCE_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
        if (rawSentences.isEmpty()) return emptyList()

        // Pack short consecutive sentences into natural breath groups up to commaSplitThreshold words / maxChars
        // Prevents choppy synthesis of short dialogues and exclamation pairs (e.g. "Đoán đúng! Lợi hại a!")
        val sentences = mutableListOf<String>()
        var curSent = ""
        var curSentWords = 0

        for (sent in rawSentences) {
            val words = sent.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
            if (curSent.isEmpty()) {
                curSent = sent
                curSentWords = words.size
            } else {
                val combinedWords = curSentWords + words.size
                val combinedLen = curSent.length + 1 + sent.length
                if (combinedWords <= commaSplitThreshold && combinedLen <= maxChars) {
                    curSent = "$curSent $sent"
                    curSentWords = combinedWords
                } else {
                    sentences.add(curSent)
                    curSent = sent
                    curSentWords = words.size
                }
            }
        }
        if (curSent.isNotEmpty()) {
            sentences.add(curSent)
        }

        val result = mutableListOf<String>()

        for (sent in sentences) {
            val sentWords = sent.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
            if (sentWords.size <= maxWords && sent.length <= maxChars) {
                // Sentences <= commaSplitThreshold words stay in 1 breath group, flowing with natural comma pitch inflection.
                // For compound sentences exceeding commaSplitThreshold words containing commas, colons, or dashes:
                // split by clause punctuation, then pack micro-clauses (< 6 words) to eliminate robotic stutters.
                val rawClauses = sent.split(CLAUSE_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
                if (rawClauses.size > 1 && sentWords.size > commaSplitThreshold) {
                    val packed = packClauses(rawClauses, MIN_NATURAL_CLAUSE_WORDS, maxWords, maxChars, commaSplitThreshold)
                    for (c in packed) {
                        val cWords = c.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
                        if (cWords.size <= maxWords && c.length <= maxChars) {
                            result.add(c)
                        } else {
                            splitWords(c, maxWords, maxChars, result)
                        }
                    }
                } else {
                    result.add(sent)
                }
            } else {
                // Sentence exceeds maxWords or maxChars: split by clause punctuation first, then pack
                val rawClauses = sent.split(CLAUSE_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
                if (rawClauses.size > 1) {
                    val packed = packClauses(rawClauses, MIN_NATURAL_CLAUSE_WORDS, maxWords, maxChars, commaSplitThreshold)
                    for (c in packed) {
                        val cWords = c.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
                        if (cWords.size <= maxWords && c.length <= maxChars) {
                            result.add(c)
                        } else {
                            splitWords(c, maxWords, maxChars, result)
                        }
                    }
                } else {
                    // True runaway sentence with no clause punctuation, split cleanly at word boundary
                    splitWords(sent, maxWords, maxChars, result)
                }
            }
        }

        return result
    }

    /**
     * Packs consecutive short sub-clauses (< minWords) into coherent breath groups.
     * Prevents isolated 2-word or 3-word chunks (like "Đương nhiên," or "Ngay sau đó,")
     * from triggering independent ONNX inferences, pitch drops, and awkward pause insertions.
     */
    fun packClauses(
        rawClauses: List<String>,
        minWords: Int = MIN_NATURAL_CLAUSE_WORDS,
        maxWords: Int = DEFAULT_MAX_CLAUSE_WORDS,
        maxChars: Int = DEFAULT_MAX_CLAUSE_CHARS,
        packWordThreshold: Int = COMMA_SPLIT_WORD_THRESHOLD,
    ): List<String> {
        if (rawClauses.size <= 1) return rawClauses

        val packed = mutableListOf<String>()
        var current = ""
        var currentWords = 0

        for (clause in rawClauses) {
            val cWords = clause.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
            if (current.isEmpty()) {
                current = clause
                currentWords = cWords.size
            } else {
                val combinedWords = currentWords + cWords.size
                val combinedLen = current.length + 1 + clause.length
                val shouldPack = (currentWords < minWords || cWords.size < minWords || combinedWords <= packWordThreshold) &&
                        combinedWords <= maxWords && combinedLen <= maxChars

                if (shouldPack) {
                    current = "$current $clause"
                    currentWords = combinedWords
                } else {
                    packed.add(current)
                    current = clause
                    currentWords = cWords.size
                }
            }
        }

        if (current.isNotEmpty()) {
            if (currentWords < minWords && packed.isNotEmpty()) {
                val last = packed.removeAt(packed.lastIndex)
                val lastWords = last.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }.size
                if (lastWords + currentWords <= maxWords && last.length + 1 + current.length <= maxChars) {
                    packed.add("$last $current")
                } else {
                    packed.add(last)
                    packed.add(current)
                }
            } else {
                packed.add(current)
            }
        }

        return packed
    }

    private fun splitWords(clause: String, maxWords: Int, maxChars: Int, out: MutableList<String>) {
        val words = clause.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        val curWords = mutableListOf<String>()
        var curLen = 0
        for (w in words) {
            val addLen = w.length + if (curWords.isNotEmpty()) 1 else 0
            if (curWords.isNotEmpty() && (curWords.size + 1 > maxWords || curLen + addLen > maxChars)) {
                out.add(curWords.joinToString(" "))
                curWords.clear()
                curWords.add(w)
                curLen = w.length
            } else {
                curWords.add(w)
                curLen += addLen
            }
        }
        if (curWords.isNotEmpty()) {
            out.add(curWords.joinToString(" "))
        }
    }

    fun splitIntoChunks(text: String, maxChars: Int = DEFAULT_MAX_CHARS): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxChars) return listOf(trimmed)

        // Phase 1: Split text into sentence pieces (preserving trailing sentence punctuation and closing quotes)
        val sentenceRegex = Regex("""(?:(?<=[.!?;\n…。！？；])|(?<=[.!?;\n…。！？；]["'”’»]))(?![.!?;\n…。！？；])\s+""")
        val rawSentences = trimmed.split(sentenceRegex).map { it.trim() }.filter { it.isNotEmpty() }

        // Phase 2: For any sentence > maxChars, split by clause punctuation (preserving clause punctuation, keeping quotes intact)
        val clauseRegex = Regex("""(?<=[,:;—–，：；])\s+""")
        val refinedPieces = mutableListOf<String>()

        for (sentence in rawSentences) {
            if (sentence.length <= maxChars) {
                refinedPieces.add(sentence)
            } else {
                val clauses = sentence.split(clauseRegex).map { it.trim() }.filter { it.isNotEmpty() }
                for (clause in clauses) {
                    if (clause.length <= maxChars) {
                        refinedPieces.add(clause)
                    } else {
                        // Phase 3: Split long clause by whitespace
                        val words = clause.split(Regex("""\s+""")).filter { it.isNotEmpty() }
                        val wordBuf = StringBuilder()
                        for (word in words) {
                            if (wordBuf.isNotEmpty() && wordBuf.length + 1 + word.length > maxChars) {
                                refinedPieces.add(wordBuf.toString())
                                wordBuf.clear()
                            }
                            if (word.length > maxChars) {
                                // Phase 4: Hard split if a single token exceeds maxChars
                                var start = 0
                                while (start < word.length) {
                                    val end = (start + maxChars).coerceAtMost(word.length)
                                    refinedPieces.add(word.substring(start, end))
                                    start = end
                                }
                            } else {
                                if (wordBuf.isNotEmpty()) wordBuf.append(' ')
                                wordBuf.append(word)
                            }
                        }
                        if (wordBuf.isNotEmpty()) {
                            refinedPieces.add(wordBuf.toString())
                        }
                    }
                }
            }
        }

        // Phase 5: Pack consecutive small pieces up to maxChars
        val chunks = mutableListOf<String>()
        val currentChunk = StringBuilder()

        for (piece in refinedPieces) {
            if (currentChunk.isEmpty()) {
                currentChunk.append(piece)
            } else if (currentChunk.length + 1 + piece.length <= maxChars) {
                currentChunk.append(' ').append(piece)
            } else {
                chunks.add(currentChunk.toString())
                currentChunk.clear()
                currentChunk.append(piece)
            }
        }
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString())
        }

        return chunks
    }
}
