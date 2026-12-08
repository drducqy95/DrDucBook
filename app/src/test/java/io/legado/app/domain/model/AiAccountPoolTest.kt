package io.legado.app.domain.model

import io.legado.app.data.repository.ai.AiAccountExpiredException
import io.legado.app.data.repository.ai.AiAccountPoolManager
import io.legado.app.data.repository.ai.AiAccountRateLimitException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiAccountPoolTest {

    private val testProvider = "test_pool_provider"

    @Before
    fun setUp() {
        AiAccountPoolManager.clearPool(testProvider)
    }

    @Test
    fun testAccountStatusAvailability() {
        val now = 1000000L
        val activeAccount = UpstreamAccount(
            providerId = testProvider,
            label = "Active Acc",
            credential = "token1",
            status = AccountStatus.ACTIVE,
        )
        assertTrue(activeAccount.isAvailable(now))

        val expiredAccount = activeAccount.copy(status = AccountStatus.EXPIRED)
        assertFalse(expiredAccount.isAvailable(now))

        val disabledAccount = activeAccount.copy(status = AccountStatus.DISABLED)
        assertFalse(disabledAccount.isAvailable(now))

        val coolingDownFuture = activeAccount.copy(
            status = AccountStatus.COOLING_DOWN,
            cooldownUntilMillis = now + 5000L,
        )
        assertFalse(coolingDownFuture.isAvailable(now))
        assertEquals(5L, coolingDownFuture.remainingCooldownSeconds(now))

        val coolingDownPast = activeAccount.copy(
            status = AccountStatus.COOLING_DOWN,
            cooldownUntilMillis = now - 1000L,
        )
        assertTrue(coolingDownPast.isAvailable(now))
    }

    @Test
    fun testPoolStrategyStickyBook() {
        val acc1 = UpstreamAccount(id = "1", providerId = testProvider, label = "Acc 1", credential = "c1")
        val acc2 = UpstreamAccount(id = "2", providerId = testProvider, label = "Acc 2", credential = "c2")

        val pool = AccountPool(
            providerId = testProvider,
            strategy = AccountSelectionStrategy.STICKY_BOOK,
            accounts = listOf(acc1, acc2),
        )
        AiAccountPoolManager.setPool(pool)

        val selectedA1 = AiAccountPoolManager.selectAccount(testProvider, stickyKey = "book_url_alpha")
        val selectedA2 = AiAccountPoolManager.selectAccount(testProvider, stickyKey = "book_url_alpha")
        assertNotNull(selectedA1)
        assertEquals(selectedA1?.id, selectedA2?.id)
    }

    @Test
    fun testExecuteWithFailoverOn429() = runBlocking {
        val acc1 = UpstreamAccount(id = "1", providerId = testProvider, label = "Acc 1", credential = "c1")
        val acc2 = UpstreamAccount(id = "2", providerId = testProvider, label = "Acc 2", credential = "c2")

        AiAccountPoolManager.setPool(
            AccountPool(
                providerId = testProvider,
                strategy = AccountSelectionStrategy.PRIORITY,
                accounts = listOf(acc1, acc2),
            )
        )

        var callsToAcc1 = 0
        var callsToAcc2 = 0

        val result = AiAccountPoolManager.executeWithFailover(testProvider) { account ->
            if (account.id == "1") {
                callsToAcc1++
                throw AiAccountRateLimitException("Too Many Requests (429)")
            } else {
                callsToAcc2++
                "success_from_acc2"
            }
        }

        assertEquals("success_from_acc2", result)
        assertEquals(1, callsToAcc1)
        assertEquals(1, callsToAcc2)

        // Verify acc1 was marked as COOLING_DOWN
        val updatedPool = AiAccountPoolManager.getPool(testProvider)
        val updatedAcc1 = updatedPool.accounts.first { it.id == "1" }
        assertEquals(AccountStatus.COOLING_DOWN, updatedAcc1.status)
        assertEquals(1, updatedAcc1.failureCount)

        // Verify acc2 recorded success
        val updatedAcc2 = updatedPool.accounts.first { it.id == "2" }
        assertEquals(AccountStatus.ACTIVE, updatedAcc2.status)
        assertEquals(1L, updatedAcc2.totalRequests)
    }

    @Test
    fun testParseAccountsFromRawText() {
        val raw = """
            Tài khoản A----cookie_secret_a
            cookie_secret_b
            Tài khoản C----{"cookie":"c_val"}
        """.trimIndent()

        val parsed = AiAccountPoolManager.parseAccountsFromRawText(testProvider, raw)
        assertEquals(3, parsed.size)
        assertEquals("Tài khoản A", parsed[0].label)
        assertEquals("cookie_secret_a", parsed[0].credential)
        assertEquals("Tài khoản 2", parsed[1].label)
        assertEquals("cookie_secret_b", parsed[1].credential)
        assertEquals("Tài khoản C", parsed[2].label)
        assertEquals("""{"cookie":"c_val"}""", parsed[2].credential)
    }
}
