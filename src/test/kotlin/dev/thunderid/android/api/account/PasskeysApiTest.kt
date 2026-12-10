// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import com.google.gson.JsonParser
import dev.thunderid.android.IAMException
import dev.thunderid.android.InMemoryStorageAdapter
import dev.thunderid.android.ThunderIDClient
import dev.thunderid.android.ThunderIDConfig
import dev.thunderid.android.ThunderIDErrorCode
import dev.thunderid.android.ThunderIDFetcher
import dev.thunderid.android.ThunderIDHttpConfig
import dev.thunderid.android.ThunderIDHttpRequest
import dev.thunderid.android.ThunderIDHttpResponse
import dev.thunderid.android.TokenResponse
import dev.thunderid.android.backend.FakeBackend
import dev.thunderid.android.backend.response
import dev.thunderid.android.token.TokenStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PasskeysApiTest {
    private val fake = FakeBackend()
    private val storage = InMemoryStorageAdapter()
    private val client = ThunderIDClient(fake)

    /** Records any request that reaches the management `http.fetcher`, which `/users/me/passkeys` must never use. */
    private val managementFetcher =
        object : ThunderIDFetcher {
            val requests = mutableListOf<ThunderIDHttpRequest>()

            override suspend fun fetch(request: ThunderIDHttpRequest): ThunderIDHttpResponse {
                requests += request
                return ThunderIDHttpResponse(500, "")
            }
        }

    private val credential =
        PasskeyRegistrationCredential(
            id = "cred-1",
            rawId = "cred-1",
            response = PasskeyAttestationResponse(attestationObject = "o2Nm", clientDataJSON = "eyJ0", transports = listOf("internal")),
        )

    private suspend fun signedIn(): ThunderIDClient {
        client.initialize(
            ThunderIDConfig(baseUrl = BASE, clientId = "app", http = ThunderIDHttpConfig(managementFetcher)),
            storage,
        )
        TokenStore(storage).save(TokenResponse(accessToken = "user-token", tokenType = "Bearer", expiresIn = 3600))
        return client
    }

    private suspend inline fun assertFails(
        code: ThunderIDErrorCode,
        block: () -> Unit,
    ): IAMException {
        try {
            block()
        } catch (e: IAMException) {
            assertEquals(code, e.code)
            return e
        }
        fail("Expected IAMException $code")
        throw AssertionError()
    }

    private fun bodyOf(request: ThunderIDHttpRequest) = JsonParser.parseString(request.body).asJsonObject

    @Test
    fun `lists the user's passkeys with the user's token, through the SDK's own transport`() =
        runTest {
            fake.on(
                "GET",
                "$BASE/users/me/passkeys",
                response(200, """{"passkeys":[{"id":"cred-1","name":"Work laptop"},{"id":"cred-2"}]}"""),
            )

            val passkeys = signedIn().getMePasskeys().passkeys

            assertEquals(listOf(Passkey("cred-1", "Work laptop"), Passkey("cred-2")), passkeys)
            assertEquals("Bearer user-token", fake.requests.single().headers["Authorization"])
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `reads a response without a list as no passkeys`() =
        runTest {
            fake.on("GET", "$BASE/users/me/passkeys", response(200, "{}"))

            assertTrue(signedIn().getMePasskeys().passkeys.isEmpty())
        }

    @Test
    fun `starts adding a passkey, keeping the creation options as the server sent them`() =
        runTest {
            fake.on(
                "POST",
                "$BASE/users/me/passkeys/register/start",
                response(
                    200,
                    """{"sessionToken":"st-1","publicKeyCredentialCreationOptions":{"challenge":"Y2hh",
                    "rp":{"id":"example.com","name":"Example"},"user":{"id":"dXNy","name":"liam","displayName":"Liam"},
                    "pubKeyCredParams":[{"type":"public-key","alg":-7}],"timeout":60000}}""",
                ),
            )
            val client = signedIn()

            val start = client.startMePasskeyRegistration()
            client.startMePasskeyRegistration(relyingPartyId = "example.com")

            assertEquals("st-1", start.sessionToken)
            val options = JsonParser.parseString(start.publicKeyCredentialCreationOptions).asJsonObject
            // Integers stay integers, so Credential Manager reads the algorithm and timeout as the server meant them.
            assertTrue(start.publicKeyCredentialCreationOptions.contains("\"alg\":-7"))
            assertTrue(start.publicKeyCredentialCreationOptions.contains("\"timeout\":60000"))
            assertEquals("example.com", options.getAsJsonObject("rp").get("id").asString)
            assertEquals("{}", fake.requests[0].body)
            assertEquals("example.com", bodyOf(fake.requests[1]).get("relyingPartyId").asString)
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `a start response without creation options or a session token is a server error`() =
        runTest {
            fake.on("POST", "$BASE/users/me/passkeys/register/start", response(200, """{"sessionToken":"st-1"}"""))

            assertFails(ThunderIDErrorCode.SERVER_ERROR) { signedIn().startMePasskeyRegistration() }
        }

    @Test
    fun `finishes adding a passkey with its name, the credential and the session token`() =
        runTest {
            fake.on(
                "POST",
                "$BASE/users/me/passkeys/register/finish",
                response(200, """{"id":"cred-1","name":"Work laptop"}"""),
            )

            val passkey = signedIn().finishMePasskeyRegistration(credential, "st-1", "Work laptop")

            assertEquals(Passkey("cred-1", "Work laptop"), passkey)
            val body = bodyOf(fake.requests.single())
            assertEquals("Work laptop", body.get("name").asString)
            assertEquals("st-1", body.get("sessionToken").asString)
            val sent = body.getAsJsonObject("publicKeyCredential")
            assertEquals("cred-1", sent.get("id").asString)
            assertEquals("public-key", sent.get("type").asString)
            assertEquals("o2Nm", sent.getAsJsonObject("response").get("attestationObject").asString)
            assertEquals("eyJ0", sent.getAsJsonObject("response").get("clientDataJSON").asString)
            assertFalse("an unset member is left out", sent.has("authenticatorAttachment"))
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `a passkey saved without a name, or with a blank one, sends no name`() =
        runTest {
            fake.on("POST", "$BASE/users/me/passkeys/register/finish", response(200, """{"id":"cred-1"}"""))
            val client = signedIn()

            assertNull(client.finishMePasskeyRegistration(credential, "st-1").name)
            client.finishMePasskeyRegistration(credential, "st-1", "  ")

            fake.requests.forEach { assertFalse(bodyOf(it).has("name")) }
        }

    @Test
    fun `removes a passkey, encoding its identifier`() =
        runTest {
            fake.on("DELETE", "$BASE/users/me/passkeys/a%2Fb%2Bc", response(204))

            signedIn().deleteMePasskey("a/b+c")

            val request = fake.requests.single()
            assertEquals("DELETE $BASE/users/me/passkeys/a%2Fb%2Bc", "${request.method} ${request.url}")
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `reports a refused request with the server's error, which picks the message`() =
        runTest {
            fake.on("POST", "$BASE/users/me/passkeys/register/finish", response(400, """{"code":"PSK-1016"}"""))
            fake.on("DELETE", "$BASE/users/me/passkeys/cred-1", response(403, """{"code":"SPK-1002"}"""))
            fake.on("GET", "$BASE/users/me/passkeys", response(403, "{}"))
            val client = signedIn()

            val tooLong = assertFails(ThunderIDErrorCode.INVALID_INPUT) { client.finishMePasskeyRegistration(credential, "st-1", "x") }
            assertEquals("user.passkeys.error.name_too_long", resolvePasskeyErrorKey(tooLong, "user.passkeys.error.add"))
            val delegated = assertFails(ThunderIDErrorCode.FORBIDDEN) { client.deleteMePasskey("cred-1") }
            assertEquals("user.passkeys.error.delegated", resolvePasskeyErrorKey(delegated, "user.passkeys.error.remove"))
            val forbidden = assertFails(ThunderIDErrorCode.FORBIDDEN) { client.getMePasskeys() }
            assertEquals("user.passkeys.error.forbidden", resolvePasskeyErrorKey(forbidden, "user.passkeys.error.load"))
        }

    @Test
    fun `refuses a blank passkey identifier before any request`() =
        runTest {
            val client = signedIn()

            assertFails(ThunderIDErrorCode.INVALID_INPUT) { client.deleteMePasskey(" ") }
            assertTrue(fake.requests.isEmpty())
        }

    @Test
    fun `fails before initialization`() =
        runTest {
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.getMePasskeys() }
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.startMePasskeyRegistration() }
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.finishMePasskeyRegistration(credential, "st-1") }
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.deleteMePasskey("cred-1") }
        }
}
