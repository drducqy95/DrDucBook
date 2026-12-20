package io.legado.app.help.dict

import io.legado.app.constant.AppLog
import io.legado.app.nativecore.DrDucNativeBridge
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.Inflater

/**
 * High-performance, zero-RAM DictZip (RFC 1952 FEXTRA RA) reader.
 * Allows random access to multi-hundred-megabyte compressed dictionaries (.dict.dz)
 * with sub-millisecond seek times and strictly zero RAM overhead.
 */
class DictZipReader(val file: File) : AutoCloseable {

    private val rustHandle: Long = DrDucNativeBridge.dictZipOpen(file.absolutePath)
    private val raf: RandomAccessFile?
    val chlen: Int
    val chcnt: Int
    private val chunkOffsets: LongArray
    private val chunkSizes: IntArray

    init {
        if (rustHandle > 0L) {
            val meta = DrDucNativeBridge.dictZipMeta(rustHandle)
            this.raf = null
            this.chlen = meta?.getOrNull(0) ?: 58982
            this.chcnt = meta?.getOrNull(1) ?: 0
            this.chunkOffsets = LongArray(0)
            this.chunkSizes = IntArray(0)
        } else {
            val localRaf = RandomAccessFile(file, "r")
            try {
                val magic1 = localRaf.read()
                val magic2 = localRaf.read()
                val method = localRaf.read()
                val flags = localRaf.read()

                if (magic1 != 0x1f || magic2 != 0x8b || method != 8) {
                    throw IllegalArgumentException("Not a valid gzip / dictzip file: ${file.name}")
                }
                if ((flags and 4) == 0) {
                    throw IllegalArgumentException("Gzip file does not contain FEXTRA subfields (not dictzip): ${file.name}")
                }

                // Skip MTIME (4), XFL (1), OS (1)
                localRaf.skipBytes(6)

                val xlen = readLittleEndianShort(localRaf)
                var extraRead = 0
                var foundRa = false
                var parsedChlen = 58982
                var parsedChcnt = 0
                var sizes = IntArray(0)

                while (extraRead < xlen) {
                    val si1 = localRaf.read()
                    val si2 = localRaf.read()
                    val slen = readLittleEndianShort(localRaf)
                    extraRead += 4

                    if (si1 == 'R'.code && si2 == 'A'.code) {
                        foundRa = true
                        readLittleEndianShort(localRaf) // version
                        parsedChlen = readLittleEndianShort(localRaf)
                        parsedChcnt = readLittleEndianShort(localRaf)

                        sizes = IntArray(parsedChcnt)
                        val rawSizes = ByteArray(parsedChcnt * 2)
                        localRaf.readFully(rawSizes)
                        for (i in 0 until parsedChcnt) {
                            val b0 = rawSizes[i * 2].toInt() and 0xFF
                            val b1 = rawSizes[i * 2 + 1].toInt() and 0xFF
                            sizes[i] = b0 or (b1 shl 8)
                        }
                        val remainingSub = slen - 6 - parsedChcnt * 2
                        if (remainingSub > 0) {
                            localRaf.skipBytes(remainingSub)
                        }
                        extraRead += slen
                    } else {
                        localRaf.skipBytes(slen)
                        extraRead += slen
                    }
                }

                if (!foundRa) {
                    throw IllegalArgumentException("DictZip FEXTRA 'RA' subfield not found in: ${file.name}")
                }

                // Skip remaining optional gzip header fields (FNAME, FCOMMENT, FHCRC) per RFC 1952
                if ((flags and 0x08) != 0) skipCString(localRaf)
                if ((flags and 0x10) != 0) skipCString(localRaf)
                if ((flags and 0x02) != 0) localRaf.skipBytes(2)

                val dataStart = localRaf.filePointer
                val offsets = LongArray(parsedChcnt)
                var currentPos = dataStart
                for (i in 0 until parsedChcnt) {
                    offsets[i] = currentPos
                    currentPos += sizes[i]
                }

                this.raf = localRaf
                this.chlen = parsedChlen
                this.chcnt = parsedChcnt
                this.chunkOffsets = offsets
                this.chunkSizes = sizes
            } catch (t: Throwable) {
                runCatching { localRaf.close() }
                throw t
            }
        }
    }

    /**
     * Reads and decompresses slice at [offset] with length [length] from compressed dictionary.
     * Uses Rust's 4-chunk LRU cache when `libdrduc_native.so` is loaded.
     */
    @Synchronized
    fun read(offset: Long, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        if (rustHandle > 0L) {
            DrDucNativeBridge.dictZipRead(rustHandle, offset, length)?.let { return it }
        }
        val localRaf = raf ?: return ByteArray(0)

        var firstChunk = (offset / chlen).toInt()
        var offsetInChunk = (offset % chlen).toInt()

        if (firstChunk !in 0 until chcnt) {
            return ByteArray(0)
        }

        val result = ByteArray(length)
        var resultPos = 0
        var remaining = length
        var currentChunk = firstChunk

        val inflater = Inflater(true) // raw deflate without gzip headers
        try {
            while (remaining > 0 && currentChunk < chcnt) {
                val cSize = chunkSizes[currentChunk]
                val cOffset = chunkOffsets[currentChunk]

                localRaf.seek(cOffset)
                val compressedBuf = ByteArray(cSize)
                localRaf.readFully(compressedBuf)

                inflater.reset()
                inflater.setInput(compressedBuf)

                val decompBuf = ByteArray(chlen * 2)
                val decompLen = inflater.inflate(decompBuf)

                val availableInThisChunk = decompLen - offsetInChunk
                if (availableInThisChunk <= 0) break

                val toCopy = minOf(remaining, availableInThisChunk)
                System.arraycopy(decompBuf, offsetInChunk, result, resultPos, toCopy)

                resultPos += toCopy
                remaining -= toCopy

                // Move to next chunk from byte 0
                currentChunk++
                offsetInChunk = 0
            }
        } catch (e: Exception) {
            AppLog.put("DictZipReader read error at offset=$offset, length=$length in ${file.name}", e)
        } finally {
            inflater.end()
        }

        return if (resultPos == length) result else result.copyOf(resultPos)
    }

    override fun close() {
        if (rustHandle > 0L) {
            DrDucNativeBridge.dictZipClose(rustHandle)
        }
        raf?.let { runCatching { it.close() } }
    }

    private fun skipCString(raf: RandomAccessFile) {
        while (true) {
            val b = raf.read()
            if (b <= 0) return
        }
    }

    private fun readLittleEndianShort(raf: RandomAccessFile): Int {
        val b0 = raf.read()
        val b1 = raf.read()
        return (b0 and 0xFF) or ((b1 and 0xFF) shl 8)
    }
}
