package io.legado.app.data.repository.ai

import com.google.gson.JsonObject
import io.legado.app.utils.GSON
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Base64

class DeepSeekPowSolverTest {

    @Test
    fun writeLongToAsciiProducesAccurateDigits() {
        val buffer = ByteArray(64)
        val cases = listOf(
            0L to "0",
            1L to "1",
            9L to "9",
            10L to "10",
            42L to "42",
            1234L to "1234",
            77906L to "77906",
            144000L to "144000",
        )
        for ((value, expected) in cases) {
            val len = DeepSeekPowSolver.writeLongToAscii(value, buffer, 5)
            val result = String(buffer, 5, len, StandardCharsets.UTF_8)
            assertEquals(expected, result)
        }
    }

    @Test
    fun computeHashProducesValid64CharHex() {
        val hash = DeepSeekPowSolver.computeHash("salt123_1739764288699_42")
        assertEquals(64, hash.length)
        assertTrue("Hash must be hex lowercase: $hash", hash.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun solverFindsExpectedNonceQuickly() = runBlocking {
        val salt = "test_salt_abc"
        val expireAt = 1783681627181L
        val expectedNonce = 4289L
        val input = "${salt}_${expireAt}_$expectedNonce"
        val expectedHash = DeepSeekPowSolver.computeHash(input)

        val challenge = DeepSeekPowChallenge(
            algorithm = "DeepSeekHashV1",
            challenge = expectedHash,
            salt = salt,
            difficulty = 10_000,
            expireAt = expireAt,
            signature = "test_sig_xyz",
            targetPath = "/api/v0/chat/completion"
        )

        val start = System.currentTimeMillis()
        val solution = DeepSeekPowSolver.solve(challenge)
        val elapsed = System.currentTimeMillis() - start

        assertEquals(expectedNonce, solution.answer)
        assertEquals("DeepSeekHashV1", solution.algorithm)
        assertEquals(expectedHash, solution.challenge)
        assertEquals(salt, solution.salt)
        assertEquals("test_sig_xyz", solution.signature)
        assertTrue("Solving 10,000 range should complete under 1500ms (took ${elapsed}ms)", elapsed < 1500)
    }

    @Test
    fun solveAndEncodeProducesValidBase64Json() = runBlocking {
        val salt = "c3c3df94a0a803586dab"
        val expireAt = 1783681627181L
        val expectedNonce = 55L
        val expectedHash = DeepSeekPowSolver.computeHash("${salt}_${expireAt}_$expectedNonce")

        val challenge = DeepSeekPowChallenge(
            algorithm = "DeepSeekHashV1",
            challenge = expectedHash,
            salt = salt,
            difficulty = 1000,
            expireAt = expireAt,
            signature = "sig_12345",
            targetPath = "/api/v0/chat/completion"
        )

        val encoded = DeepSeekPowSolver.solveAndEncode(challenge)
        assertNotNull(encoded)
        assertTrue(encoded.isNotBlank())

        val decodedBytes = Base64.getDecoder().decode(encoded)
        val jsonStr = String(decodedBytes, StandardCharsets.UTF_8)
        val json = GSON.fromJson(jsonStr, JsonObject::class.java)

        assertEquals("DeepSeekHashV1", json.get("algorithm").asString)
        assertEquals(55L, json.get("answer").asLong)
        assertEquals(salt, json.get("salt").asString)
        assertEquals(expectedHash, json.get("challenge").asString)
        assertEquals("sig_12345", json.get("signature").asString)
        assertEquals("/api/v0/chat/completion", json.get("target_path").asString)
        org.junit.Assert.assertFalse("JSON must not contain camelCase targetPath", json.has("targetPath"))
    }

    @Test
    fun fallbackModes23Pad01And24Pad06MatchKotlin() = runBlocking {
        val salt = "fallback_parity"
        val expireAt = 1783681627999L

        val noncePass2 = 317L
        val hashPass2 = DeepSeekPowSolver.computeHash("${salt}_${expireAt}_$noncePass2", startRound = 1, padByte = 0x01)
        val c2 = DeepSeekPowChallenge(challenge = hashPass2, salt = salt, difficulty = 1000, expireAt = expireAt, signature = "s2")
        assertEquals(noncePass2, DeepSeekPowSolver.solve(c2).answer)
        assertEquals(noncePass2, DeepSeekPowSolver.solveInKotlin(c2).answer)

        val noncePass3 = 912L
        val hashPass3 = DeepSeekPowSolver.computeHash("${salt}_${expireAt}_$noncePass3", startRound = 0, padByte = 0x06)
        val c3 = DeepSeekPowChallenge(challenge = hashPass3, salt = salt, difficulty = 1000, expireAt = expireAt, signature = "s3")
        assertEquals(noncePass3, DeepSeekPowSolver.solve(c3).answer)
        assertEquals(noncePass3, DeepSeekPowSolver.solveInKotlin(c3).answer)
    }
}
