package io.legado.app.web

import io.legado.app.domain.webservice.WebServiceOriginPolicy
import io.legado.app.domain.webservice.WebServicePairingBroker
import io.legado.app.domain.webservice.WebServicePairingExchangeResult
import io.legado.app.domain.webservice.WebServiceRequestPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KtorServerSecurityTest {

    @Test
    fun pairingLocksOutAndInvalidatesChallengeAfterFiveFailedAttempts() {
        var nowMs = 10_000L
        val broker = WebServicePairingBroker(
            now = { nowMs },
            codeGenerator = { "246810" },
            tokenGenerator = { "secure-token" },
            challengeTtlMillis = 300_000L,
            sessionTtlMillis = 300_000L,
            maxFailedAttempts = 5,
            lockoutDurationMillis = 60_000L,
        )

        broker.createChallenge()
        repeat(4) {
            assertEquals(WebServicePairingExchangeResult.InvalidCode, broker.exchange("000000"))
        }
        val locked = broker.exchange("000000")
        assertTrue(locked is WebServicePairingExchangeResult.LockedOut)
        assertNull(broker.currentChallenge())

        // Even the real code is rejected while locked out
        assertTrue(broker.exchange("246810") is WebServicePairingExchangeResult.LockedOut)

        // After lockout window expires, a fresh challenge can succeed
        nowMs += 60_001L
        broker.createChallenge()
        val success = broker.exchange("246810")
        assertTrue(success is WebServicePairingExchangeResult.Success)
    }

    @Test
    fun corsPolicyRejectsArbitraryExternalOrigins() {
        val trusted = "https://my-tunnel.trycloudflare.com"
        assertTrue(WebServiceOriginPolicy.isAllowedCorsOrigin("http://localhost:5173", trusted))
        assertTrue(WebServiceOriginPolicy.isAllowedCorsOrigin("http://127.0.0.1:1124", trusted))
        assertTrue(WebServiceOriginPolicy.isAllowedCorsOrigin(trusted, trusted))
        assertFalse(WebServiceOriginPolicy.isAllowedCorsOrigin("https://evil.example.com", trusted))
        assertFalse(WebServiceOriginPolicy.isAllowedCorsOrigin("http://192.168.1.99:9999", trusted))
    }

    @Test
    fun crossOriginWebSocketHandshakeIsRejected() {
        assertFalse(
            WebServiceOriginPolicy.isSameOrigin(
                origin = "https://attacker.example",
                hostHeader = "127.0.0.1:1125",
                trustedExternalUrl = "https://my-tunnel.trycloudflare.com",
            )
        )
        assertTrue(
            WebServiceRequestPolicy.requiresPairing(
                tunnelRequiresPairing = false,
                origin = null,
                hostHeader = "192.168.1.10:1124",
                cloudflareRay = null,
                cloudflareConnectingIp = null,
                publicUrl = null,
            )
        )
    }
}
