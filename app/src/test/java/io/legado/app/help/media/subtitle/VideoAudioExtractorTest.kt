package io.legado.app.help.media.subtitle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class VideoAudioExtractorTest {

    @Test
    fun wavHeaderGenerationMatchesRiffPcmSpecification() {
        val pcmSize = 32000 // 1 second of 16kHz mono 16-bit (16000 samples * 2 bytes)
        val header = VideoAudioExtractor.buildWavHeader(
            pcmDataSize = pcmSize,
            sampleRate = 16000,
            channels = 1,
        )

        assertEquals(44, header.size)

        // 1. RIFF marker
        assertEquals('R'.code.toByte(), header[0])
        assertEquals('I'.code.toByte(), header[1])
        assertEquals('F'.code.toByte(), header[2])
        assertEquals('F'.code.toByte(), header[3])

        // 2. WAVEfmt marker
        assertEquals('W'.code.toByte(), header[8])
        assertEquals('A'.code.toByte(), header[9])
        assertEquals('V'.code.toByte(), header[10])
        assertEquals('E'.code.toByte(), header[11])
        assertEquals('f'.code.toByte(), header[12])
        assertEquals('m'.code.toByte(), header[13])
        assertEquals('t'.code.toByte(), header[14])
        assertEquals(' '.code.toByte(), header[15])

        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        // Subchunk1Size = 16 for PCM
        assertEquals(16, buffer.getInt(16))

        // AudioFormat = 1 (PCM)
        assertEquals(1.toShort(), buffer.getShort(20))

        // NumChannels = 1 (Mono)
        assertEquals(1.toShort(), buffer.getShort(22))

        // SampleRate = 16000 Hz
        assertEquals(16000, buffer.getInt(24))

        // ByteRate = 16000 * 1 * 2 = 32000 bytes/sec
        assertEquals(32000, buffer.getInt(28))

        // BlockAlign = 2 bytes
        assertEquals(2.toShort(), buffer.getShort(32))

        // BitsPerSample = 16
        assertEquals(16.toShort(), buffer.getShort(34))

        // 3. 'data' marker
        assertEquals('d'.code.toByte(), header[36])
        assertEquals('a'.code.toByte(), header[37])
        assertEquals('t'.code.toByte(), header[38])
        assertEquals('a'.code.toByte(), header[39])

        // Data size
        assertEquals(pcmSize, buffer.getInt(40))
    }
}
