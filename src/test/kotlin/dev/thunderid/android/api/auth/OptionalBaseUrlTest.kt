// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.auth

import dev.thunderid.android.EmbeddedFlowRequestConfig
import dev.thunderid.android.EmbeddedSignInPayload
import dev.thunderid.android.IAMException
import dev.thunderid.android.InMemoryStorageAdapter
import dev.thunderid.android.SignInOptions
import dev.thunderid.android.TelemetryConfig
import dev.thunderid.android.ThunderIDBackendEndpoints
import dev.thunderid.android.ThunderIDClient
import dev.thunderid.android.ThunderIDConfig
import dev.thunderid.android.ThunderIDEndpoints
import dev.thunderid.android.ThunderIDErrorCode
import dev.thunderid.android.TokenResponse
import dev.thunderid.android.api.account.form
import dev.thunderid.android.backend.FakeBackend
import dev.thunderid.android.backend.REDIRECT_URI
import dev.thunderid.android.backend.response
import dev.thunderid.android.token.TokenStore
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.util.Base64

/**
 * `baseUrl` is optional when `endpoints.wellKnown` names the provider's discovery document: redirect sign-in
 * takes every endpoint from that document, and nothing is ever sent to a URL built from a missing base URL.
 */
class OptionalBaseUrlTest {
    private val fake = FakeBackend()
    private val storage = InMemoryStorageAdapter()
    private val client = ThunderIDClient(fake)
    private val store = TokenStore(storage)
    private val keys: KeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()

    private fun config(endpoints: ThunderIDEndpoints = ThunderIDEndpoints(wellKnown = WELL_KNOWN)) =
        ThunderIDConfig(clientId = "app", afterSignInUrl = REDIRECT_URI, scopes = listOf("openid"), endpoints = endpoints)

    @Before
    fun decodeBase64OnTheJvm() {
        mockkStatic(android.util.Base64::class)
        every { android.util.Base64.decode(any<String>(), any()) } answers { Base64.getDecoder().decode(firstArg<String>()) }
    }

    @After
    fun restoreBase64() {
        unmockkStatic(android.util.Base64::class)
    }

    private fun discovery(document: String = DOCUMENT) = fake.on("GET", WELL_KNOWN, response(200, document))

    private fun jwks() {
        val key = keys.public as RSAPublicKey
        val jwk = """{"kty":"RSA","kid":"k1","use":"sig","alg":"RS256","n":"${b64(key.modulus)}","e":"${b64(key.publicExponent)}"}"""
        fake.on("GET", "$IDP/keys", response(200, """{"keys":[$jwk]}"""))
    }

    private fun tokens(issuer: String = ISSUER) =
        fake.on(
            "POST",
            "$IDP/token",
            response(
                200,
                """{"access_token":"opaque","token_type":"Bearer","expires_in":3600,"refresh_token":"r","id_token":"${idToken(issuer)}"}""",
            ),
        )

    private fun idToken(issuer: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"RS256","kid":"k1","typ":"JWT"}""".toByteArray())
        val exp = System.currentTimeMillis() / 1000 + 600
        val payload = encoder.encodeToString("""{"iss":"$issuer","aud":"app","sub":"u1","exp":$exp}""".toByteArray())
        val signature =
            Signature.getInstance("SHA256withRSA").run {
                initSign(keys.private)
                update("$header.$payload".toByteArray(Charsets.US_ASCII))
                sign()
            }
        return "$header.$payload.${encoder.encodeToString(signature)}"
    }

    private fun b64(value: BigInteger): String {
        val bytes = value.toByteArray().let { if (it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun signedIn() = store.save(TokenResponse(accessToken = "opaque", tokenType = "Bearer", expiresIn = 3600, refreshToken = "r"))

    /** Runs [operation] and returns the error it must fail with. */
    private suspend fun failure(operation: suspend () -> Any?): IAMException {
        try {
            operation()
        } catch (e: IAMException) {
            return e
        }
        throw AssertionError("Expected an IAMException")
    }

    // ── Initialization ─────────────────────────────────────────────────────

    @Test
    fun `initialize succeeds with only wellKnown, and sign-in uses the endpoints that document advertises`() =
        runTest {
            assertTrue(client.initialize(config(), storage))
            assertNull(client.getConfiguration().baseUrl)
            assertTrue(fake.requests.isEmpty())
            discovery()
            jwks()
            tokens()
            fake.on("GET", "$IDP/me", response(200, """{"sub":"u1","email":"ann@example.com"}"""))
            fake.on("POST", "$IDP/revoke", response(200))

            val url = client.signIn()
            assertTrue(url, url.startsWith("$IDP/authorize?response_type=code&client_id=app"))
            assertTrue(client.buildSignInUrl().startsWith("$IDP/authorize?"))
            val user = client.handleRedirectCallback("$REDIRECT_URI?code=the-code&state=s")

            assertEquals("authorization_code", form(fake.to("$IDP/token").single().body)["grant_type"])
            assertEquals(1, fake.to("$IDP/keys").size)
            assertEquals("ann@example.com", user.claims["email"])
            assertEquals("opaque", store.accessToken())

            client.signOut()
            assertEquals("r", form(fake.to("$IDP/revoke").single().body)["token"])
            assertEquals(
                setOf(WELL_KNOWN, "$IDP/token", "$IDP/keys", "$IDP/me", "$IDP/revoke"),
                fake.requests.map { it.url }.toSet(),
            )
        }

    @Test
    fun `a refresh goes to the discovered token endpoint with no baseUrl`() =
        runTest {
            client.initialize(config(), storage)
            discovery()
            fake.on("POST", "$IDP/token", response(200, """{"access_token":"fresh","token_type":"Bearer","expires_in":3600}"""))
            store.save(TokenResponse(accessToken = "old", tokenType = "Bearer", expiresIn = 0, refreshToken = "r"))

            assertEquals("fresh", client.getAccessToken())
            assertEquals("refresh_token", form(fake.to("$IDP/token").single().body)["grant_type"])
        }

    @Test
    fun `initialize fails before any network call with neither baseUrl nor wellKnown`() =
        runTest {
            for (baseUrl in listOf(null, "", "  ")) {
                val config = ThunderIDConfig(baseUrl = baseUrl, clientId = "app")
                val error = failure { ThunderIDClient(fake).initialize(config, InMemoryStorageAdapter()) }

                assertEquals(ThunderIDErrorCode.INVALID_CONFIGURATION, error.code)
                assertTrue(error.message, error.message!!.contains("baseUrl"))
                assertTrue(error.message, error.message!!.contains("endpoints.wellKnown"))
            }
            assertTrue(fake.requests.isEmpty())
        }

    @Test
    fun `a baseUrl that is set must still use HTTPS when wellKnown is set`() =
        runTest {
            val error = failure { client.initialize(config().copy(baseUrl = "http://idp.example.com"), storage) }

            assertEquals(ThunderIDErrorCode.INVALID_CONFIGURATION, error.code)
            assertTrue(error.message, error.message!!.endsWith("baseUrl must use HTTPS"))
        }

    @Test
    fun `backend mode needs a baseUrl`() =
        runTest {
            val endpoints = ThunderIDEndpoints(wellKnown = WELL_KNOWN, backend = ThunderIDBackendEndpoints())
            val error = failure { client.initialize(config(endpoints), storage) }

            assertEquals(ThunderIDErrorCode.INVALID_CONFIGURATION, error.code)
            assertTrue(error.message, error.message!!.contains("baseUrl is required in backend mode"))
            assertTrue(fake.requests.isEmpty())
        }

    // ── Discovery is the only source of endpoints ──────────────────────────

    @Test
    fun `sign-in fails naming the discovery URL when the document cannot be read`() =
        runTest {
            client.initialize(config(), storage)

            val error = failure { client.signIn() }

            assertEquals(ThunderIDErrorCode.SERVER_ERROR, error.code)
            assertTrue(error.message, error.message!!.contains("The discovery document at $WELL_KNOWN could not be read"))
            assertTrue(error.message, error.message!!.contains("no baseUrl is configured"))
            assertEquals(listOf(WELL_KNOWN), fake.requests.map { it.url })
        }

    @Test
    fun `a token request fails naming the discovery URL when the document cannot be read`() =
        runTest {
            client.initialize(config(), storage)
            store.save(TokenResponse(accessToken = "old", tokenType = "Bearer", expiresIn = 0, refreshToken = "r"))

            val error = failure { client.getAccessToken() }

            assertTrue(error.message, error.message!!.contains(WELL_KNOWN))
            assertTrue(fake.requests.all { it.url == WELL_KNOWN })
        }

    @Test
    fun `an ID token is refused naming the discovery URL when the document names no jwks_uri`() =
        runTest {
            client.initialize(config(), storage)
            discovery("""{"issuer":"$ISSUER","authorization_endpoint":"$IDP/authorize","token_endpoint":"$IDP/token"}""")
            tokens()

            client.signIn()
            val error = failure { client.handleRedirectCallback("$REDIRECT_URI?code=the-code&state=s") }

            assertEquals(ThunderIDErrorCode.UNSUPPORTED_OPERATION, error.code)
            assertTrue(error.message, error.message!!.contains("The discovery document at $WELL_KNOWN names no jwks_uri"))
            assertNull(store.accessToken())
            assertEquals(setOf(WELL_KNOWN, "$IDP/token"), fake.requests.map { it.url }.toSet())
        }

    @Test
    fun `buildSignInUrl sends nothing and fails until sign-in has read the document`() =
        runTest {
            client.initialize(config(), storage)

            val error = failure { client.buildSignInUrl() }

            assertEquals(ThunderIDErrorCode.UNSUPPORTED_OPERATION, error.code)
            assertTrue(error.message, error.message!!.contains(WELL_KNOWN))
            assertTrue(fake.requests.isEmpty())
        }

    @Test
    fun `sign-out clears the session without a request when no revocation endpoint is known`() =
        runTest {
            client.initialize(config(), storage)
            signedIn()

            client.signOut()

            assertNull(store.accessToken())
            assertTrue(fake.requests.all { it.url == WELL_KNOWN })
        }

    // ── Operations that address the ThunderID server ───────────────────────

    @Test
    fun `an operation that addresses the server by baseUrl fails without sending a request`() =
        runTest {
            client.initialize(config(), storage)
            signedIn()
            val operations =
                mapOf<String, suspend () -> Any?>(
                    "getUserProfile" to { client.getUserProfile() },
                    "getUserSchema" to { client.getUserSchema() },
                    "updateUserProfile" to { client.updateUserProfile(mapOf("given_name" to "Ann")) },
                    "getAccessibleOrganizationUnits" to { client.getAccessibleOrganizationUnits() },
                    "getFlowMeta" to { client.getFlowMeta("app-1") },
                    "embedded signIn" to { client.signIn(EmbeddedSignInPayload(), EmbeddedFlowRequestConfig("app-1")) },
                    "verifyDeviceCode" to { client.verifyDeviceCode("ABCD-EFGH", "app-1") },
                    "verifyAttribute" to { client.verifyAttribute("email") },
                    "getMeAgents" to { client.getMeAgents() },
                    "getSupportedAuthorizationDetailsTypes" to { client.getSupportedAuthorizationDetailsTypes() },
                    "users.list" to { client.users.list() },
                    "applications.list" to { client.applications.list() },
                    "organization unit sign-in" to { client.signIn(SignInOptions(organizationUnitId = "ou-1")) },
                )
            for ((name, operation) in operations) {
                val error = failure(operation)

                assertEquals(name, ThunderIDErrorCode.INVALID_CONFIGURATION, error.code)
                assertTrue("$name: ${error.message}", error.message!!.contains("baseUrl is required"))
            }
            // Only organization unit sign-in reads the discovery document first; nothing else was sent.
            assertTrue(fake.requests.map { it.url }.toString(), fake.requests.all { it.url == WELL_KNOWN })
            assertTrue(fake.requests.none { it.url.contains("null") })
        }

    @Test
    fun `a management collection with its own URL works with no baseUrl`() =
        runTest {
            val applications = "https://admin.example.com/api/applications"
            client.initialize(config(ThunderIDEndpoints(wellKnown = WELL_KNOWN, applications = applications)), storage)
            signedIn()
            fake.on("GET", "$applications?limit=5", response(200, """{"totalResults":0,"count":0,"applications":[]}"""))

            assertEquals(0, client.applications.list(limit = 5).totalResults)

            assertEquals("Bearer opaque", fake.to("$applications?limit=5").single().headers["Authorization"])
            val error = failure { client.users.list() }
            assertEquals(ThunderIDErrorCode.INVALID_CONFIGURATION, error.code)
            assertTrue(error.message, error.message!!.contains("baseUrl is required to call users"))
            assertEquals(1, fake.requests.size)
        }

    @Test
    fun `telemetry starts and reports with no baseUrl`() =
        runTest {
            val telemetry = TelemetryConfig(endpoint = "https://collector.example.com/v1/logs")
            assertTrue(client.initialize(config().copy(telemetry = telemetry), storage))

            client.track("checkout.started")
            client.trackPageView("/home")
            client.flushTelemetry()

            assertTrue(fake.requests.none { it.url.contains("null") })
        }

    private companion object {
        const val IDP = "https://idp.example.com/realms/acme"
        const val ISSUER = IDP
        const val WELL_KNOWN = "$ISSUER/.well-known/openid-configuration"
        const val DOCUMENT =
            """{"issuer":"$ISSUER","authorization_endpoint":"$IDP/authorize","token_endpoint":"$IDP/token",""" +
                """"jwks_uri":"$IDP/keys","userinfo_endpoint":"$IDP/me","revocation_endpoint":"$IDP/revoke"}"""
    }
}
