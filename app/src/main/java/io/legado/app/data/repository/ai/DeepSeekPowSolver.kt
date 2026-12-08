package io.legado.app.data.repository.ai

import android.util.Base64
import com.google.gson.JsonObject
import io.legado.app.constant.FeatureFlags
import io.legado.app.nativecore.DrDucNativeBridge
import io.legado.app.utils.GSON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicLong

import com.google.gson.annotations.SerializedName

data class DeepSeekPowChallenge(
    @SerializedName("algorithm")
    val algorithm: String = "DeepSeekHashV1",
    @SerializedName("challenge")
    val challenge: String,
    @SerializedName("salt")
    val salt: String,
    @SerializedName("difficulty")
    val difficulty: Int,
    @SerializedName("expire_at")
    val expireAt: Long,
    @SerializedName("signature")
    val signature: String,
    @SerializedName("target_path")
    val targetPath: String = "/api/v0/chat/completion",
)

data class DeepSeekPowResponse(
    @SerializedName("algorithm")
    val algorithm: String = "DeepSeekHashV1",
    @SerializedName("challenge")
    val challenge: String,
    @SerializedName("salt")
    val salt: String,
    @SerializedName("answer")
    val answer: Long,
    @SerializedName("signature")
    val signature: String,
    @SerializedName("target_path")
    val targetPath: String = "/api/v0/chat/completion",
)

/**
 * High-performance, zero-dependency Proof-of-Work (PoW) solver for DeepSeek Web (chat.deepseek.com).
 * Solves DeepSeekHashV1 challenges via parallel Keccak-f[1600] 23-round permutations.
 */
object DeepSeekPowSolver {

    private const val RATE_BYTES = 136 // 1088 bits / 8 for SHA3-256 / Keccak-256

    private val RC = longArrayOf(
        0x0000000000000001UL.toLong(), 0x0000000000008082UL.toLong(), 0x800000000000808aUL.toLong(),
        0x8000000080008000UL.toLong(), 0x000000000000808bUL.toLong(), 0x0000000080000001UL.toLong(),
        0x8000000080008081UL.toLong(), 0x8000000000008009UL.toLong(), 0x000000000000008aUL.toLong(),
        0x0000000000000088UL.toLong(), 0x0000000080008009UL.toLong(), 0x000000008000000aUL.toLong(),
        0x000000008000808bUL.toLong(), 0x800000000000008bUL.toLong(), 0x8000000000008089UL.toLong(),
        0x8000000000008003UL.toLong(), 0x8000000000008002UL.toLong(), 0x8000000000000080UL.toLong(),
        0x000000000000800aUL.toLong(), 0x800000008000000aUL.toLong(), 0x8000000080008081UL.toLong(),
        0x8000000000008080UL.toLong(), 0x0000000080000001UL.toLong(), 0x8000000080008008UL.toLong()
    )

    private val ROT = arrayOf(
        intArrayOf(0, 36, 3, 41, 18),
        intArrayOf(1, 44, 10, 45, 2),
        intArrayOf(62, 6, 43, 15, 61),
        intArrayOf(28, 55, 25, 21, 56),
        intArrayOf(27, 20, 39, 8, 14),
    )

    suspend fun solve(challenge: DeepSeekPowChallenge): DeepSeekPowResponse = withContext(Dispatchers.Default) {
        val targetHex = challenge.challenge.trim().lowercase()
        require(targetHex.length == 64) { "Invalid challenge hex string length: ${targetHex.length}" }

        if (isRustNativeEnabled()) {
            val nativeAnswer = DrDucNativeBridge.solveDeepSeekPow(
                challengeHex = targetHex,
                salt = challenge.salt,
                expireAt = challenge.expireAt,
                difficulty = challenge.difficulty,
            )
            if (nativeAnswer >= 0L) {
                return@withContext DeepSeekPowResponse(
                    algorithm = challenge.algorithm.ifBlank { "DeepSeekHashV1" },
                    challenge = challenge.challenge,
                    salt = challenge.salt,
                    answer = nativeAnswer,
                    signature = challenge.signature,
                    targetPath = challenge.targetPath.ifBlank { "/api/v0/chat/completion" }
                )
            }
        }

        solveInKotlin(challenge)
    }

    internal suspend fun solveInKotlin(challenge: DeepSeekPowChallenge): DeepSeekPowResponse = withContext(Dispatchers.Default) {
        val targetHex = challenge.challenge.trim().lowercase()
        require(targetHex.length == 64) { "Invalid challenge hex string length: ${targetHex.length}" }
        val targetLongs = hexTo4Longs(targetHex)
        val prefix = "${challenge.salt}_${challenge.expireAt}_"
        val prefixBytes = prefix.toByteArray(StandardCharsets.UTF_8)
        val maxNonce = challenge.difficulty.toLong().coerceAtLeast(144_000L)

        // Parallel search: chunk the difficulty range across available CPU workers
        val workerCount = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val chunkSize = (maxNonce + workerCount) / workerCount

        val solutionNonce = AtomicLong(-1L)

        // 1. Try primary DeepSeekHashV1 mode: 23 rounds (1 until 24), pad 0x06
        val found23 = runParallelSearch(
            workerCount = workerCount,
            chunkSize = chunkSize,
            maxNonce = maxNonce,
            prefixBytes = prefixBytes,
            targetLongs = targetLongs,
            solutionNonce = solutionNonce,
            startRound = 1,
            padByte = 0x06.toByte()
        )

        var finalNonce = if (found23) solutionNonce.get() else -1L

        // 2. Fallback mode: 23 rounds (1 until 24), pad 0x01
        if (finalNonce < 0) {
            solutionNonce.set(-1L)
            val found23b = runParallelSearch(
                workerCount = workerCount,
                chunkSize = chunkSize,
                maxNonce = maxNonce,
                prefixBytes = prefixBytes,
                targetLongs = targetLongs,
                solutionNonce = solutionNonce,
                startRound = 1,
                padByte = 0x01.toByte()
            )
            if (found23b) finalNonce = solutionNonce.get()
        }

        // 3. Fallback mode: 24 rounds (0 until 24), pad 0x06
        if (finalNonce < 0) {
            solutionNonce.set(-1L)
            val found24 = runParallelSearch(
                workerCount = workerCount,
                chunkSize = chunkSize,
                maxNonce = maxNonce,
                prefixBytes = prefixBytes,
                targetLongs = targetLongs,
                solutionNonce = solutionNonce,
                startRound = 0,
                padByte = 0x06.toByte()
            )
            if (found24) finalNonce = solutionNonce.get()
        }

        if (finalNonce < 0) {
            throw IllegalStateException("DeepSeek PoW challenge failed to find solution within difficulty $maxNonce")
        }

        DeepSeekPowResponse(
            algorithm = challenge.algorithm.ifBlank { "DeepSeekHashV1" },
            challenge = challenge.challenge,
            salt = challenge.salt,
            answer = finalNonce,
            signature = challenge.signature,
            targetPath = challenge.targetPath.ifBlank { "/api/v0/chat/completion" }
        )
    }

    private fun isRustNativeEnabled(): Boolean {
        return runCatching { FeatureFlags.rustNativeCore }.getOrDefault(true) &&
            DrDucNativeBridge.isAvailable
    }

    suspend fun solveAndEncode(challenge: DeepSeekPowChallenge): String {
        val solution = solve(challenge)
        val json = GSON.toJson(solution)
        return encodeBase64(json.toByteArray(StandardCharsets.UTF_8))
    }

    private suspend fun runParallelSearch(
        workerCount: Int,
        chunkSize: Long,
        maxNonce: Long,
        prefixBytes: ByteArray,
        targetLongs: LongArray,
        solutionNonce: AtomicLong,
        startRound: Int,
        padByte: Byte
    ): Boolean = coroutineScope {
        val jobs = (0 until workerCount).map { workerIdx ->
            async(Dispatchers.Default) {
                val start = workerIdx * chunkSize
                val end = minOf(start + chunkSize, maxNonce + 1)
                val buffer = ByteArray(RATE_BYTES)
                val state = LongArray(25)
                val c = LongArray(5)
                val d = LongArray(5)
                val b = LongArray(25)

                val prefixLen = prefixBytes.size
                System.arraycopy(prefixBytes, 0, buffer, 0, prefixLen)

                var nonce = start
                while (nonce < end && solutionNonce.get() < 0) {
                    val nonceLen = writeLongToAscii(nonce, buffer, prefixLen)
                    val totalLen = prefixLen + nonceLen

                    // Clear remaining bytes in block up to RATE_BYTES
                    for (i in totalLen until RATE_BYTES) {
                        buffer[i] = 0
                    }
                    // Apply pad bytes (padByte ... 0x80)
                    buffer[totalLen] = (buffer[totalLen].toInt() xor padByte.toInt()).toByte()
                    buffer[RATE_BYTES - 1] = (buffer[RATE_BYTES - 1].toInt() xor 0x80).toByte()

                    // Reset Keccak state
                    state.fill(0L)

                    // Absorb single block (17 Longs = 136 bytes)
                    for (i in 0 until 17) {
                        val base = i * 8
                        val v = ((buffer[base].toLong() and 0xFFL)) or
                                ((buffer[base + 1].toLong() and 0xFFL) shl 8) or
                                ((buffer[base + 2].toLong() and 0xFFL) shl 16) or
                                ((buffer[base + 3].toLong() and 0xFFL) shl 24) or
                                ((buffer[base + 4].toLong() and 0xFFL) shl 32) or
                                ((buffer[base + 5].toLong() and 0xFFL) shl 40) or
                                ((buffer[base + 6].toLong() and 0xFFL) shl 48) or
                                ((buffer[base + 7].toLong() and 0xFFL) shl 56)
                        state[i] = v
                    }

                    // Permutation loop (rounds startRound until 24)
                    for (round in startRound until 24) {
                        // Theta
                        for (x in 0 until 5) {
                            c[x] = state[x] xor state[x + 5] xor state[x + 10] xor state[x + 15] xor state[x + 20]
                        }
                        for (x in 0 until 5) {
                            d[x] = c[(x + 4) % 5] xor c[(x + 1) % 5].rotateLeft(1)
                        }
                        for (i in 0 until 25) {
                            state[i] = state[i] xor d[i % 5]
                        }

                        // Rho & Pi
                        for (x in 0 until 5) {
                            for (y in 0 until 5) {
                                b[y + ((2 * x + 3 * y) % 5) * 5] = state[x + y * 5].rotateLeft(ROT[x][y])
                            }
                        }

                        // Chi
                        for (y in 0 until 5) {
                            val y5 = y * 5
                            for (x in 0 until 5) {
                                state[y5 + x] = b[y5 + x] xor (b[y5 + ((x + 1) % 5)].inv() and b[y5 + ((x + 2) % 5)])
                            }
                        }

                        // Iota
                        state[0] = state[0] xor RC[round]
                    }

                    // Compare first 4 Longs (32 bytes) with target
                    if (state[0] == targetLongs[0] &&
                        state[1] == targetLongs[1] &&
                        state[2] == targetLongs[2] &&
                        state[3] == targetLongs[3]
                    ) {
                        solutionNonce.compareAndSet(-1L, nonce)
                        return@async true
                    }

                    nonce++
                }
                false
            }
        }
        jobs.awaitAll().any { it }
    }

    /**
     * Writes ASCII representation of a non-negative Long into [dest] starting at [offset].
     * Returns the number of characters written.
     */
    internal fun writeLongToAscii(value: Long, dest: ByteArray, offset: Int): Int {
        if (value == 0L) {
            dest[offset] = '0'.code.toByte()
            return 1
        }
        var temp = value
        var len = 0
        while (temp > 0L) {
            temp /= 10L
            len++
        }
        var writeIdx = offset + len - 1
        temp = value
        while (temp > 0L) {
            dest[writeIdx] = ('0'.code + (temp % 10L).toInt()).toByte()
            temp /= 10L
            writeIdx--
        }
        return len
    }

    /**
     * Converts a 64-char lowercase hex string into 4 little-endian Longs (32 bytes).
     */
    internal fun hexTo4Longs(hex: String): LongArray {
        val bytes = ByteArray(32)
        for (i in 0 until 32) {
            val high = Character.digit(hex[i * 2], 16)
            val low = Character.digit(hex[i * 2 + 1], 16)
            bytes[i] = ((high shl 4) or low).toByte()
        }
        val longs = LongArray(4)
        for (i in 0 until 4) {
            val base = i * 8
            longs[i] = ((bytes[base].toLong() and 0xFFL)) or
                    ((bytes[base + 1].toLong() and 0xFFL) shl 8) or
                    ((bytes[base + 2].toLong() and 0xFFL) shl 16) or
                    ((bytes[base + 3].toLong() and 0xFFL) shl 24) or
                    ((bytes[base + 4].toLong() and 0xFFL) shl 32) or
                    ((bytes[base + 5].toLong() and 0xFFL) shl 40) or
                    ((bytes[base + 6].toLong() and 0xFFL) shl 48) or
                    ((bytes[base + 7].toLong() and 0xFFL) shl 56)
        }
        return longs
    }

    /**
     * Computes the DeepSeekHashV1 of [input] as a 64-char hex string.
     */
    fun computeHash(input: String, startRound: Int = 1, padByte: Byte = 0x06.toByte()): String {
        val inputBytes = input.toByteArray(StandardCharsets.UTF_8)
        val buffer = ByteArray(RATE_BYTES)
        System.arraycopy(inputBytes, 0, buffer, 0, inputBytes.size)
        val len = inputBytes.size
        buffer[len] = (buffer[len].toInt() xor padByte.toInt()).toByte()
        buffer[RATE_BYTES - 1] = (buffer[RATE_BYTES - 1].toInt() xor 0x80).toByte()

        val state = LongArray(25)
        for (i in 0 until 17) {
            val base = i * 8
            val v = ((buffer[base].toLong() and 0xFFL)) or
                    ((buffer[base + 1].toLong() and 0xFFL) shl 8) or
                    ((buffer[base + 2].toLong() and 0xFFL) shl 16) or
                    ((buffer[base + 3].toLong() and 0xFFL) shl 24) or
                    ((buffer[base + 4].toLong() and 0xFFL) shl 32) or
                    ((buffer[base + 5].toLong() and 0xFFL) shl 40) or
                    ((buffer[base + 6].toLong() and 0xFFL) shl 48) or
                    ((buffer[base + 7].toLong() and 0xFFL) shl 56)
            state[i] = v
        }

        val c = LongArray(5)
        val d = LongArray(5)
        val b = LongArray(25)

        for (round in startRound until 24) {
            for (x in 0 until 5) {
                c[x] = state[x] xor state[x + 5] xor state[x + 10] xor state[x + 15] xor state[x + 20]
            }
            for (x in 0 until 5) {
                d[x] = c[(x + 4) % 5] xor c[(x + 1) % 5].rotateLeft(1)
            }
            for (i in 0 until 25) {
                state[i] = state[i] xor d[i % 5]
            }
            for (x in 0 until 5) {
                for (y in 0 until 5) {
                    b[y + ((2 * x + 3 * y) % 5) * 5] = state[x + y * 5].rotateLeft(ROT[x][y])
                }
            }
            for (y in 0 until 5) {
                val y5 = y * 5
                for (x in 0 until 5) {
                    state[y5 + x] = b[y5 + x] xor (b[y5 + ((x + 1) % 5)].inv() and b[y5 + ((x + 2) % 5)])
                }
            }
            state[0] = state[0] xor RC[round]
        }

        val out = ByteArray(32)
        for (i in 0 until 4) {
            val v = state[i]
            val base = i * 8
            for (j in 0 until 8) {
                out[base + j] = ((v ushr (j * 8)) and 0xFF).toByte()
            }
        }
        return out.joinToString("") { "%02x".format(it) }
    }

    private fun encodeBase64(data: ByteArray): String {
        return runCatching {
            Base64.encodeToString(data, Base64.NO_WRAP)?.takeIf { it.isNotEmpty() || data.isEmpty() }
        }.getOrNull() ?: java.util.Base64.getEncoder().encodeToString(data)
    }
}
