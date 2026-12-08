package io.legado.app.help.media

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class CencMp4DecryptorParityTest {

    @Test
    fun fullSampleAndSubsampleCencDecryptMatchExpectedPlaintextAndKotlinParity() {
        val key = ByteArray(16) { idx -> (0x21 + idx).toByte() }
        val wrongKey = ByteArray(16) { 0x11 }
        val kid = ByteArray(16) { idx -> (0xA0 + idx).toByte() }
        val otherKid = ByteArray(16) { 0xBB.toByte() }
        val iv1 = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val iv2 = byteArrayOf(9, 10, 11, 12, 13, 14, 15, 16)

        val clearPrefix = byteArrayOf(0x00, 0x00, 0x00, 0x22, 0x65)
        val secretBody1 = "HELLO_DRDUC_ENCRYPTED_NAL_SLICE_ONE!".toByteArray(Charsets.UTF_8)
        val midClear = byteArrayOf(0x00, 0x00, 0x01)
        val secretBody2 = "SECOND_PROTECTED_SUBSAMPLE_PAYLOAD".toByteArray(Charsets.UTF_8)
        val plainSample = clearPrefix + secretBody1 + midClear + secretBody2

        val sampleEncrypted = encryptSubsamplesAesCtr(
            key = key,
            iv8 = iv1,
            slices = listOf(
                clearPrefix to false,
                secretBody1 to true,
                midClear to false,
                secretBody2 to true,
            ),
        )

        val sample2Plain = "FULL_SAMPLE_CLEAR_TEXT_SECOND_FRAME_BYTES".toByteArray(Charsets.UTF_8)
        val sample2Encrypted = encryptSubsamplesAesCtr(
            key = key,
            iv8 = iv2,
            slices = listOf(sample2Plain to true),
        )

        val mp4Subsample = buildCencMp4(
            codec4cc = "hvc1",
            kid = kid,
            ivSize = 8,
            samples = listOf(sampleEncrypted),
            ivList = listOf(iv1),
            subsamplesList = listOf(
                listOf(
                    clearPrefix.size to secretBody1.size,
                    midClear.size to secretBody2.size,
                ),
            ),
        )

        val mp4Full = buildCencMp4(
            codec4cc = "avc1",
            kid = kid,
            ivSize = 8,
            samples = listOf(sample2Encrypted),
            ivList = listOf(iv2),
            subsamplesList = null,
        )

        val drmKeys = "${bytesToHex(otherKid)}:${bytesToHex(wrongKey)},${bytesToHex(kid)}:${bytesToHex(key)}"

        verifyDecrypt(mp4Subsample, drmKeys, expectedCodec = "hvc1", expectedPlainSample = plainSample)
        verifyDecrypt(mp4Full, drmKeys, expectedCodec = "avc1", expectedPlainSample = sample2Plain)
    }

    private fun verifyDecrypt(
        encryptedMp4: ByteArray,
        drmKeys: String,
        expectedCodec: String,
        expectedPlainSample: ByteArray,
    ) {
        val inFile = File.createTempFile("cenc_parity_in_", ".mp4")
        val kotlinOut = File.createTempFile("cenc_parity_kt_", ".mp4")
        val bridgeOut = File.createTempFile("cenc_parity_bridge_", ".mp4")
        try {
            Files.write(inFile.toPath(), encryptedMp4)
            assertTrue(CencMp4Decryptor.decryptFileKotlin(inFile, kotlinOut, drmKeys))
            assertTrue(CencMp4Decryptor.decryptFile(inFile, bridgeOut, drmKeys))

            val ktBytes = Files.readAllBytes(kotlinOut.toPath())
            val bridgeBytes = Files.readAllBytes(bridgeOut.toPath())

            assertEquals(encryptedMp4.size, ktBytes.size)
            assertEquals(sha256(ktBytes), sha256(bridgeBytes))

            val ascii = String(bridgeBytes, Charsets.ISO_8859_1)
            assertTrue("Expected restored codec $expectedCodec", ascii.contains(expectedCodec))
            assertFalse("Expected encv to be replaced", ascii.contains("encv"))

            val mdatPos = ascii.indexOf("mdat") + 4
            assertTrue(mdatPos >= 4)
            assertArrayEquals(
                expectedPlainSample,
                bridgeBytes.copyOfRange(mdatPos, mdatPos + expectedPlainSample.size),
            )
        } finally {
            inFile.delete()
            kotlinOut.delete()
            bridgeOut.delete()
        }
    }

    private fun encryptSubsamplesAesCtr(
        key: ByteArray,
        iv8: ByteArray,
        slices: List<Pair<ByteArray, Boolean>>,
    ): ByteArray {
        val iv16 = ByteArray(16)
        System.arraycopy(iv8, 0, iv16, 0, 8)
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv16))
        val out = ByteArrayOutputStream()
        for ((bytes, protected) in slices) {
            if (protected) {
                out.write(cipher.update(bytes))
            } else {
                out.write(bytes)
            }
        }
        out.write(cipher.doFinal())
        return out.toByteArray()
    }

    private fun buildCencMp4(
        codec4cc: String,
        kid: ByteArray,
        ivSize: Int,
        samples: List<ByteArray>,
        ivList: List<ByteArray>,
        subsamplesList: List<List<Pair<Int, Int>>>?,
    ): ByteArray {
        val ftyp = box("ftyp", "isom\u0000\u0000\u0002\u0000isommp41".toByteArray(Charsets.ISO_8859_1))
        val mdatPayload = ByteArrayOutputStream().apply {
            samples.forEach(::write)
        }.toByteArray()
        val mdat = box("mdat", mdatPayload)
        val sampleOffset = ftyp.size + 8

        val frma = box("frma", codec4cc.toByteArray(Charsets.ISO_8859_1))
        val tencPayload = ByteArray(20).apply {
            this[2] = 1
            this[3] = ivSize.toByte()
            System.arraycopy(kid, 0, this, 4, 16)
        }
        val tenc = fullBox("tenc", 0, 0, tencPayload)
        val schi = box("schi", tenc)
        val sinf = box("sinf", frma + schi)

        val encvHeader = ByteArray(78).apply { this[7] = 1 }
        val encv = box("encv", encvHeader + sinf)
        val stsd = fullBox("stsd", 0, 0, u32(1) + encv)
        val stsc = fullBox("stsc", 0, 0, u32(1) + u32(1) + u32(samples.size) + u32(1))
        val stsz = fullBox("stsz", 0, 0, u32(samples[0].size) + u32(samples.size))
        val stco = fullBox("stco", 0, 0, u32(1) + u32(sampleOffset))

        val sencBody = ByteArrayOutputStream().apply {
            write(u32(samples.size))
            for (i in samples.indices) {
                write(ivList[i])
                if (subsamplesList != null) {
                    val subs = subsamplesList[i]
                    write(u16(subs.size))
                    subs.forEach { (clearLen, encLen) ->
                        write(u16(clearLen))
                        write(u32(encLen))
                    }
                }
            }
        }.toByteArray()
        val senc = fullBox("senc", 0, if (subsamplesList != null) 0x02 else 0x00, sencBody)

        val stbl = box("stbl", stsd + stsc + stsz + stco + senc)
        val moov = box("moov", box("trak", box("mdia", box("minf", stbl))))
        return ftyp + mdat + moov
    }

    private fun box(tag: String, payload: ByteArray): ByteArray {
        val out = ByteBuffer.allocate(8 + payload.size)
        out.putInt(8 + payload.size)
        out.put(tag.toByteArray(Charsets.ISO_8859_1))
        out.put(payload)
        return out.array()
    }

    private fun fullBox(tag: String, version: Int, flags: Int, payload: ByteArray): ByteArray {
        val vf = ((version and 0xFF) shl 24) or (flags and 0x00FF_FFFF)
        return box(tag, u32(vf) + payload)
    }

    private fun u32(value: Int): ByteArray = ByteBuffer.allocate(4).putInt(value).array()

    private fun u16(value: Int): ByteArray = ByteBuffer.allocate(2).putShort(value.toShort()).array()

    private fun bytesToHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
