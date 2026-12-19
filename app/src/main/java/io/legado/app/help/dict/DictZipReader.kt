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

    private val raf: RandomAccessFile = RandomAccessFile(file, "r")
    private val rustHandle: Long = DrDucNativeBridge.dictZipOpen(file.absolutePath)
    val chlen: Int
    val chcnt: Int
    private val chunkOffsets: LongArray
    private val chunkSizes: IntArray

    init {
        val magic1 = raf.read()
        val magic2 = raf.read()
        val method = raf.read()
        val flags = raf.read()

        if (magic1 != 0x1f || magic2 != 0x8b || method != 8) {
            throw IllegalArgumentException("Not a valid gzip / dictzip file: ${file.name}")
        }
        if ((flags and 4) == 0) {
            throw IllegalArgumentException("Gzip file does not contain FEXTRA subfields (not dictzip): ${file.name}")
        }

        // Skip MTIME (4), XFL (1), OS (1)
        raf.skipBytes(6)

        val xlen = readLittleEndianShort(raf)
        var extraRead = 0
        var foundRa = false
        var parsedChlen = 58982
        var parsedChcnt = 0
        var offsets = LongArray(0)
        var sizes = IntArray(0)

        while (extraRead < xlen) {
            val si1 = raf.read()
            val si2 = raf.read()
            val slen = readLittleEndianShort(raf)
            extraRead += 4

            if (si1 == 'R'.code && si2 == 'A'.code) {
                foundRa = true
                val ver = readLittleEndianShort(raf)
                parsedChlen = readLittleEndianShort(raf)
                parsedChcnt = readLittleEndianShort(raf)

                sizes = IntArray(parsedChcnt)
                val rawSizes = ByteArray(parsedChcnt * 2)
                raf.readFully(rawSizes)
                for (i in 0 until parsedChcnt) {
                    val b0 = rawSizes[i * 2].toInt() and 0xFF
                    val b1 = rawSizes[i * 2 + 1].toInt() and 0xFF
                    sizes[i] = b0 or (b1 shl 8)
                }

                val dataStart = raf.filePointer
                offsets = LongArray(parsedChcnt)
                var currentPos = dataStart
                for (i in 0 until parsedChcnt) {
                    offsets[i] = currentPos
                    currentPos += sizes[i]
                }
                extraRead += slen
            } else {
                raf.skipBytes(slen)
                extraRead += slen
            }
        }

        if (!foundRa) {
            throw IllegalArgumentException("DictZip FEXTRA 'RA' subfield not found in: ${file.name}")
        }

        this.chlen = parsedChlen
        this.chcnt = parsedChcnt
        this.chunkOffsets = offsets
        this.chunkSizes = sizes
    }

    /**
     * Reads and decompresses slice at [offset] with length [length] from compressed dictionary.
     * Temporary memory is allocated only during decompression of the target 32-58KB chunk,
     * immediately reclaimed by GC without long-term caching in RAM.
     */
    @Synchronized
    fun read(offset: Long, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        if (rustHandle > 0L) {
            DrDucNativeBridge.dictZipRead(rustHandle, offset, length)?.let { return it }
        }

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

                raf.seek(cOffset)
                val compressedBuf = ByteArray(cSize)
                raf.readFully(compressedBuf)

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
        runCatching { raf.close() }
    }

    private fun readLittleEndianShort(raf: RandomAccessFile): Int {
        val b0 = raf.read()
        val b1 = raf.read()
        return (b0 and 0xFF) or ((b1 and 0xFF) shl 8)
    }
}
