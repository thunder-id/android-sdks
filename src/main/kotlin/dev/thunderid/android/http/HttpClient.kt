// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.http

import dev.thunderid.android.IAMException
import dev.thunderid.android.ServerError
import dev.thunderid.android.ThunderIDErrorCode
import dev.thunderid.android.ThunderIDFetcher
import dev.thunderid.android.ThunderIDHttpRequest
import dev.thunderid.android.ThunderIDHttpResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Sees a request through the SDK's HTTP client and how it ended: [response] is `null` when no response
 * came. It runs on the caller's thread and must be quick; whatever it does, including throwing, never
 * affects the request.
 */
internal fun interface HttpRequestObserver {
    fun onRequest(
        request: ThunderIDHttpRequest,
        response: ThunderIDHttpResponse?,
    )
}

/**
 * Performs HTTP requests against the ThunderID server. Enforces HTTPS (spec §11.5).
 *
 * [baseUrl] is `null` when the app configured only `endpoints.wellKnown`: a request for a path on the server
 * then fails with [ThunderIDErrorCode.INVALID_CONFIGURATION] without being sent, and only absolute URLs work.
 */
internal class HttpClient(
    private val baseUrl: String?,
    private val allowInsecureConnections: Boolean = false,
    private var accessTokenProvider: (suspend () -> String)? = null,
    // Replaces the built-in transport for every request. Tests use it to answer without a network.
    private val defaultTransport: ThunderIDFetcher? = null,
) {
    // Set when sign-in runs on a backend: every request is handed to it instead of carrying a token.
    private var backendRouter: (suspend (ThunderIDHttpRequest, ThunderIDFetcher?) -> ThunderIDHttpResponse)? = null

    // Sees every request and how it ended, for telemetry. Never affects the request.
    @Volatile private var requestObserver: HttpRequestObserver? = null

    fun setAccessTokenProvider(provider: suspend () -> String) {
        accessTokenProvider = provider
    }

    /** Sets the one observer that sees every request and how it ended, or removes it with `null`. */
    fun setRequestObserver(observer: HttpRequestObserver?) {
        requestObserver = observer
    }

    /** Hands [request] and how it ended to the observer. Nothing the observer does reaches the caller. */
    fun observe(
        request: ThunderIDHttpRequest,
        response: ThunderIDHttpResponse?,
    ) {
        val observer = requestObserver ?: return
        try {
            observer.onRequest(request, response)
        } catch (_: Throwable) {
            // An observer never affects the request.
        }
    }

    /** Runs [send], handing the request and its response, or its lack of one, to the observer. */
    private suspend inline fun observed(
        request: ThunderIDHttpRequest,
        report: Boolean,
        send: () -> ThunderIDHttpResponse,
    ): ThunderIDHttpResponse {
        val response =
            try {
                send()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (report) observe(request, null)
                throw e
            }
        if (report) observe(request, response)
        return response
    }

    /**
     * Hands every request to [router] instead of attaching an access token, so the SDK's own calls go
     * through the backend's proxy when sign-in runs there.
     */
    fun routeThroughBackend(router: suspend (ThunderIDHttpRequest, ThunderIDFetcher?) -> ThunderIDHttpResponse) {
        backendRouter = router
    }

    /**
     * Sends [request] as it is and returns the response whatever its status. Redirects are not
     * followed, so a header meant for one host is never carried to another. [observe] is `false` for a
     * request that forwards one the observer has already seen, such as a call through the backend's proxy,
     * and for the SDK's own sign-in and protocol calls.
     */
    suspend fun exchange(
        request: ThunderIDHttpRequest,
        fetcher: ThunderIDFetcher? = null,
        observe: Boolean = true,
    ): ThunderIDHttpResponse {
        if (!request.url.startsWith("https://")) {
            throw IAMException(ThunderIDErrorCode.INVALID_CONFIGURATION, "Request URL must use HTTPS")
        }
        return observed(request, observe) {
            fetcher?.fetch(request) ?: defaultTransport?.fetch(request) ?: transport(request, followRedirects = false)
        }
    }

    suspend inline fun <reified T : Any> get(
        path: String,
        requiresAuth: Boolean = true,
    ): T = request("GET", path, null, requiresAuth)

    suspend inline fun <reified T : Any> post(
        path: String,
        body: Map<String, Any>,
        requiresAuth: Boolean = true,
        headers: Map<String, String> = emptyMap(),
        observe: Boolean = true,
    ): T = request("POST", path, body, requiresAuth, headers, observe)

    suspend inline fun <reified T : Any> put(
        path: String,
        body: Map<String, Any>,
        requiresAuth: Boolean = true,
        headers: Map<String, String> = emptyMap(),
    ): T = request("PUT", path, body, requiresAuth, headers)

    suspend inline fun <reified T : Any> request(
        method: String,
        path: String,
        body: Map<String, Any>?,
        requiresAuth: Boolean,
        headers: Map<String, String> = emptyMap(),
        observe: Boolean = true,
    ): T {
        val urlString = requireBaseUrl(baseUrl, "call ${path.substringBefore('?')}") + path
        if (!urlString.startsWith("https://")) {
            throw IAMException(ThunderIDErrorCode.INVALID_CONFIGURATION, "baseUrl must use HTTPS")
        }
        val jsonBody = body?.let { JSONObject(it).toString() }
        return parseResponse(execute(method, urlString, jsonBody, requiresAuth, headers, null, observe = observe))
    }

    /**
     * Sends a request to an absolute [url], which may live on a different host from `baseUrl`, with the
     * access token unless [requiresAuth] is `false`. When [fetcher] is set it replaces the built-in transport for this request; the access
     * token is already attached to the request it receives.
     * [responseError] can replace the default error for a failed HTTP response. [observe] is `false` for
     * the SDK's own sign-in and protocol calls, which the request observer never sees.
     */
    suspend inline fun <reified T : Any> send(
        method: String,
        url: String,
        jsonBody: String? = null,
        fetcher: ThunderIDFetcher? = null,
        requiresAuth: Boolean = true,
        observe: Boolean = true,
        noinline responseError: ((ThunderIDHttpResponse) -> IAMException?)? = null,
    ): T {
        if (!url.startsWith("https://")) {
            throw IAMException(ThunderIDErrorCode.INVALID_CONFIGURATION, "Request URL must use HTTPS")
        }
        return parseResponse(execute(method, url, jsonBody, requiresAuth, emptyMap(), fetcher, responseError, observe))
    }

    /** Like [send], but `null` when a successful response has no body, such as a 204. */
    suspend inline fun <reified T : Any> sendOrNull(
        method: String,
        url: String,
        jsonBody: String? = null,
        fetcher: ThunderIDFetcher? = null,
    ): T? {
        if (!url.startsWith("https://")) {
            throw IAMException(ThunderIDErrorCode.INVALID_CONFIGURATION, "Request URL must use HTTPS")
        }
        val body = execute(method, url, jsonBody, true, emptyMap(), fetcher)
        return if (body.isBlank()) null else parseResponse(body)
    }

    /**
     * Runs the request through [fetcher], or the built-in transport, and returns the response body of a
     * 2xx response. Any other status is mapped to an [IAMException].
     */
    @PublishedApi
    internal suspend fun execute(
        method: String,
        url: String,
        jsonBody: String?,
        requiresAuth: Boolean,
        headers: Map<String, String>,
        fetcher: ThunderIDFetcher?,
        responseError: ((ThunderIDHttpResponse) -> IAMException?)? = null,
        observe: Boolean = true,
    ): String {
        backendRouter?.let { router ->
            val requestHeaders = mapOf("Content-Type" to "application/json", "Accept" to "application/json") + headers
            val request = ThunderIDHttpRequest(method, url, requestHeaders, jsonBody)
            return handleResponse(observed(request, report = observe) { router(request, fetcher) }, responseError)
        }
        val requestHeaders =
            buildMap {
                put("Content-Type", "application/json")
                put("Accept", "application/json")
                putAll(headers)
                if (requiresAuth) {
                    val token =
                        accessTokenProvider?.invoke()
                            ?: throw IAMException(ThunderIDErrorCode.SDK_NOT_INITIALIZED, "No access token provider")
                    put("Authorization", "Bearer $token")
                }
            }
        val request = ThunderIDHttpRequest(method, url, requestHeaders, jsonBody)
        val response =
            observed(request, report = observe) {
                fetcher?.fetch(request) ?: defaultTransport?.fetch(request) ?: transport(request)
            }
        return handleResponse(response, responseError)
    }

    private suspend fun transport(
        request: ThunderIDHttpRequest,
        followRedirects: Boolean = true,
    ): ThunderIDHttpResponse =
        withContext(Dispatchers.IO) {
            val urlString = request.url
            val connection =
                (URL(urlString).openConnection() as HttpURLConnection).apply {
                    // The bypass is deliberately limited to loopback. Its only legitimate use is
                    // reaching a development server through the self-signed certificate ThunderID
                    // generates for localhost, and an attacker cannot sit in the middle of a
                    // loopback connection. Honouring the flag for arbitrary hosts would turn a
                    // convenience switch into a full man-in-the-middle hole on the channel
                    // carrying credentials, assertions and refresh tokens, in any build that
                    // happened to ship with it enabled.
                    if (allowInsecureConnections && this is HttpsURLConnection) {
                        if (isLoopbackHost(URL(urlString).host)) {
                            sslSocketFactory = insecureSslSocketFactory()
                            hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }
                        } else {
                            throw IAMException(
                                ThunderIDErrorCode.INVALID_CONFIGURATION,
                                "allowInsecureConnections only applies to loopback hosts " +
                                    "(localhost, 127.0.0.1, ::1, 10.0.2.2); refusing to disable " +
                                    "certificate validation for '${URL(urlString).host}'",
                            )
                        }
                    }
                    instanceFollowRedirects = followRedirects
                    requestMethod = request.method
                    request.headers.forEach { (name, value) -> setRequestProperty(name, value) }
                    if (request.body != null) {
                        doOutput = true
                        OutputStreamWriter(outputStream).use { it.write(request.body) }
                    }
                }
            val statusCode = connection.responseCode
            val responseBody =
                runCatching {
                    if (statusCode in 200..299) {
                        connection.inputStream.bufferedReader().readText()
                    } else {
                        connection.errorStream?.bufferedReader()?.readText() ?: ""
                    }
                }.getOrDefault("")
            val responseHeaders =
                runCatching {
                    connection.headerFields
                        .orEmpty()
                        .filterKeys { it != null }
                        .mapValues { (_, values) -> values.joinToString(", ") }
                }.getOrDefault(emptyMap())
            ThunderIDHttpResponse(statusCode, responseBody, responseHeaders)
        }

    private fun handleResponse(
        response: ThunderIDHttpResponse,
        responseError: ((ThunderIDHttpResponse) -> IAMException?)?,
    ): String {
        val statusCode = response.statusCode
        if (statusCode in 200..299) return response.body
        responseError?.invoke(response)?.let { throw it }
        // The server's error envelope, when the body is one, rides on every error so a caller can map the
        // server's own code. The SDK's codes below stay what they were.
        val serverError = ServerError.parse(response.body)
        val (code, message) =
            when (statusCode) {
                400 -> {
                    val msg =
                        serverError?.message?.defaultValue
                            ?: runCatching { JSONObject(response.body).optString("message", "Bad request") }
                                .getOrDefault("Bad request")
                    ThunderIDErrorCode.INVALID_INPUT to msg
                }

                401 -> {
                    ThunderIDErrorCode.AUTHENTICATION_FAILED to "Unauthorized"
                }

                403 -> {
                    ThunderIDErrorCode.FORBIDDEN to "Forbidden"
                }

                404 -> {
                    ThunderIDErrorCode.NOT_FOUND to "Not found"
                }

                409 -> {
                    ThunderIDErrorCode.USER_ALREADY_EXISTS to "Conflict"
                }

                in 500..599 -> {
                    ThunderIDErrorCode.SERVER_ERROR to "Server error: $statusCode"
                }

                else -> {
                    ThunderIDErrorCode.UNKNOWN_ERROR to "Unexpected status: $statusCode"
                }
            }
        throw IAMException(code, message, serverError = serverError)
    }

    @PublishedApi
    @Suppress("UNCHECKED_CAST")
    internal inline fun <reified T : Any> parseResponse(body: String): T {
        if (T::class == Unit::class) return Unit as T
        return com.google.gson
            .Gson()
            .fromJson(body, T::class.java)
    }

    /**
     * Whether [host] is a loopback address, and therefore unreachable by a network attacker.
     *
     * `10.0.2.2` is included because that is the Android emulator's alias for the host machine's
     * loopback interface, which is how an emulator reaches a development server.
     */
    private fun isLoopbackHost(host: String?): Boolean = host in LOOPBACK_HOSTS

    private fun insecureSslSocketFactory(): javax.net.ssl.SSLSocketFactory {
        val trustAll =
            object : X509TrustManager {
                override fun checkClientTrusted(
                    chain: Array<out X509Certificate>?,
                    authType: String?,
                ) = Unit

                override fun checkServerTrusted(
                    chain: Array<out X509Certificate>?,
                    authType: String?,
                ) = Unit

                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
        val ctx = SSLContext.getInstance("TLS")
        ctx.init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        return ctx.socketFactory
    }

    private companion object {
        /**
         * Hosts a network attacker cannot occupy, and therefore the only ones for which
         * certificate validation may be relaxed.
         *
         * `10.0.2.2` is the Android emulator's alias for the host machine's loopback interface,
         * which is how an emulator reaches a development server.
         */
        val LOOPBACK_HOSTS = setOf("localhost", "127.0.0.1", "::1", "[::1]", "10.0.2.2")
    }
}

/**
 * [baseUrl], or [ThunderIDErrorCode.INVALID_CONFIGURATION] when the app configured none. An operation that
 * addresses the ThunderID server by `baseUrl` calls it before building a URL, so nothing is sent.
 */
internal fun requireBaseUrl(
    baseUrl: String?,
    purpose: String,
): String =
    baseUrl?.takeIf { it.isNotBlank() }
        ?: throw IAMException(
            ThunderIDErrorCode.INVALID_CONFIGURATION,
            "baseUrl is required to $purpose: it addresses the ThunderID server, and endpoints.wellKnown only " +
                "names an OpenID provider's discovery document",
        )
