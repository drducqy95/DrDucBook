package io.legado.app.domain.model

import androidx.annotation.Keep
import java.util.UUID

@Keep
enum class AccountStatus {
    ACTIVE,
    COOLING_DOWN,
    EXPIRED,
    DISABLED;

    companion object {
        fun from(value: String?): AccountStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
enum class AccountSelectionStrategy {
    STICKY_BOOK,
    ROUND_ROBIN,
    LEAST_USED,
    PRIORITY;

    companion object {
        val default = STICKY_BOOK

        fun from(value: String?): AccountSelectionStrategy =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: default
    }
}

@Keep
data class UpstreamAccount(
    val id: String = UUID.randomUUID().toString(),
    val providerId: String,
    val label: String,
    val credential: String,
    val status: AccountStatus = AccountStatus.ACTIVE,
    val failureCount: Int = 0,
    val totalRequests: Long = 0L,
    val cooldownUntilMillis: Long = 0L,
    val lastUsedMillis: Long = 0L,
    val metadata: Map<String, String> = emptyMap(),
) {
    fun isAvailable(now: Long = System.currentTimeMillis()): Boolean {
        if (status == AccountStatus.DISABLED || status == AccountStatus.EXPIRED) {
            return false
        }
        if (status == AccountStatus.COOLING_DOWN) {
            return now >= cooldownUntilMillis
        }
        return true
    }

    fun remainingCooldownSeconds(now: Long = System.currentTimeMillis()): Long {
        if (status != AccountStatus.COOLING_DOWN) return 0L
        return ((cooldownUntilMillis - now) / 1000L).coerceAtLeast(0L)
    }
}

@Keep
data class AccountPool(
    val providerId: String,
    val strategy: AccountSelectionStrategy = AccountSelectionStrategy.STICKY_BOOK,
    val accounts: List<UpstreamAccount> = emptyList(),
) {
    fun availableAccounts(now: Long = System.currentTimeMillis()): List<UpstreamAccount> =
        accounts.filter { it.isAvailable(now) }
}
