package io.legado.app.web.routes

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.legado.app.domain.webservice.WebServiceErrorResponse
import io.legado.app.domain.webservice.WebServicePairingCenter
import io.legado.app.domain.webservice.WebServicePairingExchangeRequest
import io.legado.app.domain.webservice.WebServicePairingExchangeResponse
import io.legado.app.domain.webservice.WebServicePairingExchangeResult
import io.legado.app.domain.webservice.WebServicePolicy
import io.legado.app.domain.webservice.WebServicePolicyPatchRequest
import io.legado.app.domain.webservice.WebServicePolicyPatchResult
import io.legado.app.domain.webservice.WebServiceSessionStatusResponse
import io.legado.app.service.CloudflareTunnelManager
import io.legado.app.service.WebService
import io.legado.app.web.WebServiceBackgroundStore
import io.legado.app.web.WebServicePolicyStore
import io.legado.app.web.WebServiceTranslationJobController
import splitties.init.appCtx

internal fun Route.installSessionAndPolicyRoutes(
    requireSameOrigin: suspend ApplicationCall.() -> Boolean,
    requireWebAccess: suspend RoutingContext.() -> Boolean,
    authorizationHeader: RoutingContext.() -> String?,
    respondPolicy: suspend RoutingContext.(WebServicePolicy) -> Unit,
) {
    post("/api/v2/session") {
        WebService.serve()
        if (!call.requireSameOrigin()) return@post
        val request = runCatching {
            call.receive<WebServicePairingExchangeRequest>()
        }.getOrNull()
        when (val result = WebServicePairingCenter.exchange(request?.code ?: request?.pairingCode)) {
            is WebServicePairingExchangeResult.Success -> {
                CloudflareTunnelManager.onPairingConsumed()
                call.respond(
                    WebServicePairingExchangeResponse(
                        sessionToken = result.session.token,
                        expiresAt = result.session.expiresAt,
                    )
                )
            }

            WebServicePairingExchangeResult.MissingCode -> call.respond(
                HttpStatusCode.BadRequest,
                WebServiceErrorResponse("PAIRING_CODE_REQUIRED"),
            )

            WebServicePairingExchangeResult.InvalidCode -> call.respond(
                HttpStatusCode.Unauthorized,
                WebServiceErrorResponse("PAIRING_CODE_INVALID"),
            )

            WebServicePairingExchangeResult.Expired -> call.respond(
                HttpStatusCode.Gone,
                WebServiceErrorResponse("PAIRING_CODE_EXPIRED"),
            )

            is WebServicePairingExchangeResult.LockedOut -> {
                val retryAfterSeconds = ((result.retryAfterMillis + 999L) / 1000L).coerceAtLeast(1L)
                call.response.header(HttpHeaders.RetryAfter, retryAfterSeconds.toString())
                call.respond(
                    HttpStatusCode.TooManyRequests,
                    WebServiceErrorResponse("PAIRING_LOCKED_OUT"),
                )
            }
        }
    }

    get("/api/v2/session") {
        WebService.serve()
        if (!call.requireSameOrigin()) return@get
        val session = WebServicePairingCenter.sessionFromAuthorization(authorizationHeader())
        if (session == null) {
            call.respond(
                HttpStatusCode.Unauthorized,
                WebServiceErrorResponse("SESSION_REQUIRED"),
            )
        } else {
            call.respond(
                WebServiceSessionStatusResponse(
                    active = true,
                    expiresAt = session.expiresAt,
                )
            )
        }
    }

    post("/api/v2/session/revoke") {
        WebService.serve()
        if (!call.requireSameOrigin()) return@post
        if (WebServicePairingCenter.revoke(authorizationHeader())) {
            call.respond(HttpStatusCode.NoContent)
        } else {
            call.respond(
                HttpStatusCode.Unauthorized,
                WebServiceErrorResponse("SESSION_REQUIRED"),
            )
        }
    }

    get("/api/v2/policy") {
        WebService.serve()
        if (!requireWebAccess()) return@get
        respondPolicy(WebServicePolicyStore.read(appCtx))
    }

    patch("/api/v2/policy") {
        WebService.serve()
        if (!requireWebAccess()) return@patch
        val request = runCatching {
            call.receive<WebServicePolicyPatchRequest>()
        }.getOrNull() ?: WebServicePolicyPatchRequest()
        val previousPolicy = WebServicePolicyStore.read(appCtx)
        when (val result = WebServicePolicyStore.patch(
            context = appCtx,
            request = request,
            ifMatch = call.request.headers[HttpHeaders.IfMatch],
        )) {
            is WebServicePolicyPatchResult.Success -> {
                if (previousPolicy.autoTranslationEnabled && !result.policy.autoTranslationEnabled) {
                    WebServiceTranslationJobController.cancelAll()
                }
                respondPolicy(result.policy)
            }

            is WebServicePolicyPatchResult.Conflict -> {
                call.response.header(HttpHeaders.ETag, result.current.etag)
                call.respond(
                    HttpStatusCode.Conflict,
                    result.current.toResponse(),
                )
            }

            WebServicePolicyPatchResult.PreconditionRequired -> call.respond(
                HttpStatusCode(428, "Precondition Required"),
                WebServiceErrorResponse("IF_MATCH_REQUIRED"),
            )
        }
    }

    post("/api/v2/policy/reset") {
        WebService.serve()
        if (!requireWebAccess()) return@post
        val previousPolicy = WebServicePolicyStore.read(appCtx)
        val policy = WebServicePolicyStore.reset(appCtx)
        if (previousPolicy.backgroundAssetId != null) {
            WebServiceBackgroundStore.delete(appCtx, previousPolicy.backgroundAssetId)
        }
        if (previousPolicy.autoTranslationEnabled && !policy.autoTranslationEnabled) {
            WebServiceTranslationJobController.cancelAll()
        }
        respondPolicy(policy)
    }
}
