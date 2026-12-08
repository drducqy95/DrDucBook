package io.legado.app.data.repository.ai

import com.drducbook.app.BuildConfig
import com.google.gson.reflect.TypeToken
import io.legado.app.constant.AppLog
import io.legado.app.domain.model.AccountSelectionStrategy
import io.legado.app.domain.model.AccountStatus
import io.legado.app.domain.model.AccountPool
import io.legado.app.domain.model.UpstreamAccount
import io.legado.app.utils.CookieJsonParser
import io.legado.app.utils.GSON
import io.legado.app.utils.getPrefString
import io.legado.app.utils.putPrefString
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import splitties.init.appCtx
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.min

class AiAccountRateLimitException(
    message: String,
    val retryAfterMs: Long? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

class AiAccountExpiredException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class AiNoAvailableAccountException(
    message: String,
) : Exception(message)

object AiAccountPoolManager {

    private const val PREF_KEY_PREFIX = "ai_account_pool_"
    private val mutex = Mutex()
    private val poolCache = ConcurrentHashMap<String, AccountPool>()
    private val roundRobinIndices = ConcurrentHashMap<String, AtomicInteger>()

    fun getAliasProviderId(providerId: String): String {
        return if (providerId.startsWith("catalog_")) {
            providerId.removePrefix("catalog_")
        } else {
            "catalog_$providerId"
        }
    }

    /**
     * Retrieves the account pool for the given [providerId].
     * Loads from persistent preferences if not already cached in memory.
     * Automatically falls back to the catalog/protocol alias if primary is empty.
     */
    fun getPool(providerId: String): AccountPool {
        val pool = poolCache.getOrPut(providerId) {
            loadPoolFromPrefs(providerId)
        }
        if (pool.accounts.isNotEmpty()) {
            return pool
        }
        val alias = getAliasProviderId(providerId)
        val aliasPool = poolCache.getOrPut(alias) {
            loadPoolFromPrefs(alias)
        }
        if (aliasPool.accounts.isNotEmpty()) {
            poolCache[providerId] = aliasPool.copy(providerId = providerId)
            return aliasPool
        }
        return pool
    }

    /**
     * Updates and persists the account pool for [providerId] and syncs to its alias.
     */
    fun setPool(pool: AccountPool) {
        poolCache[pool.providerId] = pool
        savePoolToPrefs(pool)
        val alias = getAliasProviderId(pool.providerId)
        val aliasPool = pool.copy(providerId = alias)
        poolCache[alias] = aliasPool
        savePoolToPrefs(aliasPool)
    }

    /**
     * Adds or updates a single account in the pool.
     */
    fun upsertAccount(providerId: String, account: UpstreamAccount) {
        val currentPool = getPool(providerId)
        val existingIndex = currentPool.accounts.indexOfFirst { it.id == account.id }
        val updatedAccounts = if (existingIndex >= 0) {
            currentPool.accounts.toMutableList().apply { set(existingIndex, account) }
        } else {
            currentPool.accounts + account
        }
        setPool(currentPool.copy(accounts = updatedAccounts))
    }

    /**
     * Adds multiple accounts to the pool.
     */
    fun addAccounts(providerId: String, newAccounts: List<UpstreamAccount>) {
        if (newAccounts.isEmpty()) return
        val currentPool = getPool(providerId)
        val existingAccounts = currentPool.accounts.toMutableList()
        newAccounts.forEach { newAcc ->
            val idx = existingAccounts.indexOfFirst { it.id == newAcc.id || it.credential == newAcc.credential }
            if (idx >= 0) {
                existingAccounts[idx] = newAcc
            } else {
                existingAccounts.add(newAcc)
            }
        }
        setPool(currentPool.copy(accounts = existingAccounts))
    }

    /**
     * Parses raw input text and adds accounts to the pool for [providerId].
     * Returns the number of accounts added.
     */
    fun bulkUpsert(providerId: String, rawText: String): Int {
        val parsed = parseAccountsFromRawText(providerId, rawText)
        addAccounts(providerId, parsed)
        return parsed.size
    }

    /**
     * Removes an account from the pool by ID.
     */
    fun removeAccount(providerId: String, accountId: String) {
        val currentPool = getPool(providerId)
        val updated = currentPool.accounts.filterNot { it.id == accountId }
        setPool(currentPool.copy(accounts = updated))
    }

    /**
     * Clears all accounts in the pool for [providerId].
     */
    fun clearPool(providerId: String) {
        setPool(AccountPool(providerId = providerId))
    }

    /**
     * Selects an available account using the pool's configured strategy.
     */
    fun selectAccount(
        providerId: String,
        stickyKey: String? = null,
        now: Long = System.currentTimeMillis(),
    ): UpstreamAccount? {
        val pool = getPool(providerId)
        val available = pool.availableAccounts(now)
        if (available.isEmpty()) return null

        return when (pool.strategy) {
            AccountSelectionStrategy.STICKY_BOOK -> {
                if (!stickyKey.isNullOrBlank()) {
                    val hash = abs(stickyKey.hashCode())
                    available[hash % available.size]
                } else {
                    available.first()
                }
            }
            AccountSelectionStrategy.ROUND_ROBIN -> {
                val counter = roundRobinIndices.getOrPut(providerId) { AtomicInteger(0) }
                val idx = abs(counter.getAndIncrement()) % available.size
                available[idx]
            }
            AccountSelectionStrategy.LEAST_USED -> {
                available.minByOrNull { it.totalRequests } ?: available.first()
            }
            AccountSelectionStrategy.PRIORITY -> {
                available.first()
            }
        }
    }

    /**
     * Executes [block] with resilient automatic failover.
     * When 429 (Rate Limit) occurs, puts account in COOLING_DOWN and switches to next account.
     * When 401 (Expired) occurs, puts account in EXPIRED and switches to next account.
     */
    suspend fun <T> executeWithFailover(
        providerId: String,
        stickyKey: String? = null,
        maxRetries: Int = 3,
        block: suspend (UpstreamAccount) -> T,
    ): T {
        val now = System.currentTimeMillis()
        var pool = getPool(providerId)
        var available = pool.availableAccounts(now).toMutableList()

        if (available.isEmpty()) {
            val alias = getAliasProviderId(providerId)
            val aliasPool = getPool(alias)
            if (aliasPool.accounts.isNotEmpty()) {
                val aliasAvail = aliasPool.availableAccounts(now)
                if (aliasAvail.isNotEmpty()) {
                    available.addAll(aliasAvail)
                    pool = aliasPool
                }
            }
        }

        if (available.isEmpty()) {
            val aliasKey = getAliasProviderId(providerId)
            val allAccounts = (pool.accounts + getPool(aliasKey).accounts).distinctBy { it.id }
            val coolingDown = allAccounts.filter { it.status == AccountStatus.COOLING_DOWN }
            if (coolingDown.isNotEmpty()) {
                val minWait = coolingDown.minOf { it.remainingCooldownSeconds(now) }
                throw AiNoAvailableAccountException(
                    "Tất cả tài khoản $providerId đang trong thời gian hồi chiêu (vui lòng chờ $minWait giây hoặc thêm tài khoản mới)."
                )
            } else {
                val expired = allAccounts.filter { it.status == AccountStatus.EXPIRED }
                if (expired.isNotEmpty()) {
                    safeLog("AiAccountPool [$providerId] Tất cả tài khoản đã bị đánh dấu EXPIRED. Tự động kích hoạt lại (auto-revive) để thử kết nối.")
                    expired.forEach { acc ->
                        upsertAccount(providerId, acc.copy(status = AccountStatus.ACTIVE, failureCount = 0))
                    }
                    available = getPool(providerId).availableAccounts(now).toMutableList()
                }
                if (available.isEmpty()) {
                    throw AiNoAvailableAccountException(
                        "Chưa có tài khoản khả dụng cho provider $providerId. Vui lòng cấu hình tài khoản trong AI Router."
                    )
                }
            }
        }

        var lastError: Throwable? = null
        val attemptedIds = mutableSetOf<String>()
        val maxAttempts = min(maxRetries, available.size)

        for (attempt in 0 until maxAttempts) {
            val candidate = mutex.withLock {
                val currentPool = getPool(providerId)
                val currentAvail = currentPool.availableAccounts(System.currentTimeMillis())
                currentAvail.firstOrNull { it.id !in attemptedIds }
            } ?: available.firstOrNull { it.id !in attemptedIds } ?: break

            attemptedIds.add(candidate.id)

            try {
                val result = block(candidate)
                // Record success
                mutex.withLock {
                    val updated = candidate.copy(
                        totalRequests = candidate.totalRequests + 1,
                        lastUsedMillis = System.currentTimeMillis(),
                        failureCount = 0,
                        status = AccountStatus.ACTIVE,
                    )
                    upsertAccount(providerId, updated)
                }
                return result
            } catch (rateLimit: AiAccountRateLimitException) {
                safeLog("AiAccountPool [$providerId] 429 RateLimit on account ${candidate.label}: ${rateLimit.message}")
                val cooldownMs = rateLimit.retryAfterMs ?: calculateCooldownMs(candidate.failureCount + 1)
                val updated = candidate.copy(
                    status = AccountStatus.COOLING_DOWN,
                    cooldownUntilMillis = System.currentTimeMillis() + cooldownMs,
                    failureCount = candidate.failureCount + 1,
                    lastUsedMillis = System.currentTimeMillis(),
                )
                mutex.withLock {
                    upsertAccount(providerId, updated)
                }
                lastError = rateLimit
            } catch (expired: AiAccountExpiredException) {
                safeLog("AiAccountPool [$providerId] 401 Expired on account ${candidate.label}: ${expired.message}")
                val updated = candidate.copy(
                    status = AccountStatus.EXPIRED,
                    failureCount = candidate.failureCount + 1,
                    lastUsedMillis = System.currentTimeMillis(),
                )
                mutex.withLock {
                    upsertAccount(providerId, updated)
                }
                lastError = expired
            } catch (other: Throwable) {
                // If it looks like HTTP 429 from message
                val msg = other.message.orEmpty()
                if (msg.contains("429") || msg.contains("rate_limit", ignoreCase = true) || msg.contains("too many requests", ignoreCase = true)) {
                    safeLog("AiAccountPool [$providerId] Detected 429 on account ${candidate.label}: $msg")
                    val cooldownMs = calculateCooldownMs(candidate.failureCount + 1)
                    val updated = candidate.copy(
                        status = AccountStatus.COOLING_DOWN,
                        cooldownUntilMillis = System.currentTimeMillis() + cooldownMs,
                        failureCount = candidate.failureCount + 1,
                        lastUsedMillis = System.currentTimeMillis(),
                    )
                    mutex.withLock {
                        upsertAccount(providerId, updated)
                    }
                    lastError = other
                } else if (msg.contains("401") || msg.contains("token_expired", ignoreCase = true) || msg.contains("unauthorized", ignoreCase = true)) {
                    safeLog("AiAccountPool [$providerId] Detected 401 on account ${candidate.label}: $msg")
                    val updated = candidate.copy(
                        status = AccountStatus.EXPIRED,
                        failureCount = candidate.failureCount + 1,
                        lastUsedMillis = System.currentTimeMillis(),
                    )
                    mutex.withLock {
                        upsertAccount(providerId, updated)
                    }
                    lastError = other
                } else {
                    // Non-account specific error (e.g. network timeout or syntax error)
                    throw other
                }
            }
        }

        throw lastError ?: AiNoAvailableAccountException("Không thể hoàn thành yêu cầu qua pool $providerId sau $maxAttempts lần thử.")
    }

    /**
     * Parses raw input text into accounts.
     * Supports formats:
     * - Multi-line credentials
     * - "Label----Credential"
     * - JSON array or JSON object
     */
    fun parseAccountsFromRawText(providerId: String, rawText: String): List<UpstreamAccount> {
        val trimmed = rawText.trim()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val parsedCookie = CookieJsonParser.parse(trimmed)
            if (parsedCookie != null && parsedCookie.cookieHeader.isNotBlank()) {
                val label = "Tài khoản JSON (${parsedCookie.count} cookies)"
                return listOf(
                    UpstreamAccount(
                        providerId = providerId,
                        label = label,
                        credential = parsedCookie.cookieHeader,
                    )
                )
            }
        }

        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val result = mutableListOf<UpstreamAccount>()

        lines.forEachIndexed { index, line ->
            val account = if (line.contains("----")) {
                val parts = line.split("----", limit = 2)
                UpstreamAccount(
                    providerId = providerId,
                    label = parts[0].trim().ifBlank { "Tài khoản ${index + 1}" },
                    credential = parts[1].trim(),
                )
            } else {
                UpstreamAccount(
                    providerId = providerId,
                    label = "Tài khoản ${index + 1}",
                    credential = line,
                )
            }
            if (account.credential.isNotBlank()) {
                result.add(account)
            }
        }
        return result
    }

    fun markFailure(providerId: String, accountId: String, cooldownDurationMs: Long? = null) {
        val currentPool = getPool(providerId)
        val target = currentPool.accounts.firstOrNull { it.id == accountId } ?: return
        val newFailCount = target.failureCount + 1
        val cooldownMs = cooldownDurationMs ?: calculateCooldownMs(newFailCount)
        val updated = target.copy(
            status = AccountStatus.COOLING_DOWN,
            failureCount = newFailCount,
            cooldownUntilMillis = System.currentTimeMillis() + cooldownMs,
            lastUsedMillis = System.currentTimeMillis(),
        )
        upsertAccount(providerId, updated)
    }

    private fun calculateCooldownMs(failureCount: Int): Long {
        return when (failureCount) {
            1 -> 60_000L        // 1 minute
            2 -> 5 * 60_000L    // 5 minutes
            3 -> 15 * 60_000L   // 15 minutes
            else -> 30 * 60_000L // 30 minutes
        }
    }

    private fun safeLog(msg: String) {
        runCatching { AppLog.put(msg) }
    }

    const val PROVIDER_GOOGLE_TRANSLATE_WEB = "google_translate_web"

    private fun getDefaultPool(providerId: String): AccountPool {
        if (providerId == PROVIDER_GOOGLE_TRANSLATE_WEB) {
            val configuredAccounts = BuildConfig.GOOGLE_TRANSLATE_WEB_KEYS
                .split(',', ';', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { idx, key ->
                    UpstreamAccount(
                        providerId = providerId,
                        label = "Google Web Client Key #${idx + 1}",
                        credential = key,
                    )
                }
            val defaultAccounts = configuredAccounts + listOf(
                UpstreamAccount(
                    providerId = providerId,
                    label = "Chrome Dict Client (CDN Node 1)",
                    credential = "client:dict-chrome-ex@clients1.google.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Chrome Dict Client (CDN Node 2)",
                    credential = "client:dict-chrome-ex@clients2.google.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Chrome Dict Client (CDN Node 3)",
                    credential = "client:dict-chrome-ex@clients3.google.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Chrome Dict Client (CDN Node 4)",
                    credential = "client:dict-chrome-ex@clients4.google.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Chrome Dict Client (CDN Node 5)",
                    credential = "client:dict-chrome-ex@clients5.google.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "OneBox Fast Gateway (Global CDN)",
                    credential = "client:tw-ob@translate.googleapis.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "GTX Extension Gateway (Global CDN)",
                    credential = "client:gtx@translate.googleapis.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "iOS App Translation Node (Global CDN)",
                    credential = "client:it@translate.googleapis.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Android App Translation Node (Global CDN)",
                    credential = "client:at@translate.googleapis.com",
                ),
                UpstreamAccount(
                    providerId = providerId,
                    label = "Mobile PDA Translation Node (Global CDN)",
                    credential = "client:pda@translate.googleapis.com",
                ),
            )
            return AccountPool(
                providerId = providerId,
                strategy = AccountSelectionStrategy.ROUND_ROBIN,
                accounts = defaultAccounts,
            )
        }
        return AccountPool(providerId = providerId)
    }

    private fun loadPoolFromPrefs(providerId: String): AccountPool {
        val json = runCatching { appCtx.getPrefString(PREF_KEY_PREFIX + providerId, null) }.getOrNull()
        if (json.isNullOrBlank()) {
            val defaultPool = getDefaultPool(providerId)
            if (defaultPool.accounts.isNotEmpty()) {
                savePoolToPrefs(defaultPool)
            }
            return defaultPool
        }
        return try {
            val pool = GSON.fromJson(json, AccountPool::class.java)
            if (pool == null || pool.accounts.isEmpty()) {
                val defaultPool = getDefaultPool(providerId)
                if (defaultPool.accounts.isNotEmpty()) {
                    savePoolToPrefs(defaultPool)
                    defaultPool
                } else {
                    AccountPool(providerId = providerId)
                }
            } else {
                pool
            }
        } catch (_: Throwable) {
            getDefaultPool(providerId)
        }
    }

    private fun savePoolToPrefs(pool: AccountPool) {
        runCatching {
            val json = GSON.toJson(pool)
            appCtx.putPrefString(PREF_KEY_PREFIX + pool.providerId, json)
        }
    }
}
