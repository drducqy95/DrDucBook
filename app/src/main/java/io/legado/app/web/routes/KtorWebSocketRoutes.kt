package io.legado.app.web.routes

import io.ktor.http.HttpHeaders
import io.ktor.server.routing.Route
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.close
import io.legado.app.domain.webservice.WebServiceLegacyContract
import io.legado.app.domain.webservice.WebServiceOriginPolicy
import io.legado.app.domain.webservice.WebServicePairingCenter
import io.legado.app.web.socket.BookSearchWebSocket
import io.legado.app.web.socket.BookSourceDebugWebSocket
import io.legado.app.web.socket.RssSourceDebugWebSocket

internal fun Route.installLegacyWebSocketRoutes(
    publicUrlProvider: () -> String?,
    requiresPairing: (DefaultWebSocketServerSession) -> Boolean,
) {
    webSocket(WebServiceLegacyContract.WebSocket.BOOK_SOURCE_DEBUG) {
        if (!requireWebSocketAccess(publicUrlProvider, requiresPairing)) return@webSocket
        BookSourceDebugWebSocket(this).handle()
    }
    webSocket(WebServiceLegacyContract.WebSocket.RSS_SOURCE_DEBUG) {
        if (!requireWebSocketAccess(publicUrlProvider, requiresPairing)) return@webSocket
        RssSourceDebugWebSocket(this).handle()
    }
    webSocket(WebServiceLegacyContract.WebSocket.SEARCH_BOOK) {
        if (!requireWebSocketAccess(publicUrlProvider, requiresPairing)) return@webSocket
        BookSearchWebSocket(this).handle()
    }
}

private suspend fun DefaultWebSocketServerSession.requireWebSocketAccess(
    publicUrlProvider: () -> String?,
    requiresPairing: (DefaultWebSocketServerSession) -> Boolean,
): Boolean {
    if (!WebServiceOriginPolicy.isSameOrigin(
            origin = call.request.headers[HttpHeaders.Origin],
            hostHeader = call.request.headers[HttpHeaders.Host],
            trustedExternalUrl = publicUrlProvider(),
        )
    ) {
        close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "SAME_ORIGIN_REQUIRED"))
        return false
    }
    if (!requiresPairing(this)) return true
    val token = call.request.queryParameters["access_token"]
        ?: call.request.headers[HttpHeaders.Authorization]
            ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
            ?.substringAfter(' ')
            ?.trim()
    val session = token?.let {
        WebServicePairingCenter.sessionFromAuthorization("Bearer $it")
    }
    if (session != null) return true
    close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "SESSION_REQUIRED"))
    return false
}
