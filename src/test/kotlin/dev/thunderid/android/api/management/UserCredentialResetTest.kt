// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.management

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
import dev.thunderid.android.token.TokenStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val BASE_URL = "https://localhost:8090"

private const val LINK_SENT =
    """{"executionId":"exec-1","flowStatus":"INCOMPLETE","type":"VIEW","data":{"additionalData":{"emailSent":"true"}}}"""

/** Answers the flow config with [configuredHandle] and every other request with [status] and [body]. */
private class ResetFetcher(
    val body: String = LINK_SENT,
    val status: Int = 200,
    val configuredHandle: String? = "default-admin-user-credential-reset-flow",
) : ThunderIDFetcher {
    val requests = mutableListOf<ThunderIDHttpRequest>()

    override suspend fun fetch(request: ThunderIDHttpRequest): ThunderIDHttpResponse {
        requests += request
        if (request.url == "$BASE_URL/server-config/flow") {
            val merged = configuredHandle?.let { """{"adminUserCredentialResetFlow":{"defaultHandle":"$it"}}""" } ?: "{}"
            return ThunderIDHttpResponse(200, """{"merged":$merged}""")
        }
        return ThunderIDHttpResponse(status, body)
    }

    val flowRequests get() = requests.filter { it.url == "$BASE_URL/flow/execute" }
}

class UserCredentialResetTest {
    private suspend fun client(fetcher: ThunderIDFetcher): ThunderIDClient {
        val storage = InMemoryStorageAdapter()
        TokenStore(storage).save(TokenResponse(accessToken = "admin-token", tokenType = "Bearer", expiresIn = 3600))
        val config = ThunderIDConfig(baseUrl = BASE_URL, clientId = "client", http = ThunderIDHttpConfig(fetcher))
        return ThunderIDClient().apply { initialize(config, storage) }
    }

    private suspend fun send(answer: String) = client(ResetFetcher(answer)).users.sendCredentialReset("u-1", "password")

    private suspend inline fun <reified E : Throwable> expectError(block: () -> Unit): E {
        try {
            block()
        } catch (e: Throwable) {
            if (e is E) return e
            throw e
        }
        fail("Expected ${E::class.simpleName}")
        throw IllegalStateException()
    }

    @Test
    fun `starts the administrator-initiated flow with the administrator's token`() =
        runTest {
            val fetcher = ResetFetcher()

            client(fetcher).users.sendCredentialReset("u-1", "password")

            assertEquals("$BASE_URL/server-config/flow", fetcher.requests.first().url)
            val request = fetcher.flowRequests.single()
            assertEquals("POST", request.method)
            assertEquals("Bearer admin-token", request.headers["Authorization"])
            assertEquals(
                JsonParser.parseString(
                    """{"flowType":"ADMIN_INITIATED","handle":"default-admin-user-credential-reset-flow",""" +
                        """"inputs":{"subject":"u-1","credential":"password"},"verbose":true}""",
                ),
                JsonParser.parseString(request.body),
            )
        }

    @Test
    fun `runs the flow the app names without reading the server config`() =
        runTest {
            val fetcher = ResetFetcher()

            client(fetcher).users.sendCredentialReset("u-1", "password", handle = "custom-reset")

            val request = fetcher.requests.single()
            assertEquals("custom-reset", JsonParser.parseString(request.body).asJsonObject["handle"].asString)
        }

    @Test
    fun `fails as not configured, with no flow request, when the server configures no handle`() =
        runTest {
            val fetcher = ResetFetcher(configuredHandle = null)

            val error = expectError<AdministrationFlowError> { client(fetcher).users.sendCredentialReset("u-1", "password") }

            assertEquals("sendUserCredentialReset-NotConfiguredError-001", error.errorCode)
            assertTrue(error.message.orEmpty().contains("adminUserCredentialResetFlow"))
            assertTrue(fetcher.flowRequests.isEmpty())
        }

    @Test
    fun `a refused step raises an administration flow error with the server's code`() =
        runTest {
            val refused = """{"flowStatus":"ERROR","error":{"code":"FET-1114","message":{"defaultValue":"User is suspended"}}}"""

            val error = expectError<AdministrationFlowError> { send(refused) }

            assertEquals("FET-1114", error.errorCode)
            assertEquals(ThunderIDErrorCode.ADMINISTRATION_FLOW_FAILED, error.code)
            assertTrue(error.message.orEmpty().endsWith("User is suspended"))
        }

    @Test
    fun `a refused step without a code gets the operation's code`() =
        runTest {
            val error = expectError<AdministrationFlowError> { send("""{"flowStatus":"ERROR"}""") }

            assertEquals("sendUserCredentialReset-FlowError-001", error.errorCode)
        }

    @Test
    fun `succeeds only when the flow reports the email as sent`() =
        runTest {
            listOf(
                """{"flowStatus":"INCOMPLETE","data":{"additionalData":{"emailSent":"false"}}}""",
                """{"flowStatus":"INCOMPLETE","data":{"additionalData":{}}}""",
                """{"flowStatus":"COMPLETE","data":{"additionalData":{"emailSent":"true"}}}""",
                "{}",
            ).forEach { answer ->
                val error = expectError<AdministrationFlowError> { send(answer) }

                assertEquals(answer, "sendUserCredentialReset-UnexpectedStateError-001", error.errorCode)
                assertNull(error.flowError)
            }
        }

    @Test
    fun `refuses a blank user or credential without a request`() =
        runTest {
            val fetcher = ResetFetcher()
            val client = client(fetcher)

            listOf("" to "password", "  " to "password", "u-1" to "", "u-1" to " \n").forEach { (id, credential) ->
                val error = expectError<IAMException> { client.users.sendCredentialReset(id, credential) }

                assertEquals(ThunderIDErrorCode.INVALID_INPUT, error.code)
                assertFalse(error is AdministrationFlowError)
            }
            assertTrue(fetcher.requests.isEmpty())
        }

    @Test
    fun `an HTTP refusal stays the SDK's API error`() =
        runTest {
            val error =
                expectError<IAMException> {
                    client(ResetFetcher("""{"code":"FES-1017"}""", status = 403)).users.sendCredentialReset("u-1", "password")
                }

            assertEquals(ThunderIDErrorCode.FORBIDDEN, error.code)
            assertFalse(error is AdministrationFlowError)
        }

    @Test
    fun `offers only text credentials, sorted`() {
        val schema =
            mapOf(
                "password" to PropertyDefinition(type = "string", credential = true),
                "pin" to PropertyDefinition(type = "number", credential = true),
                "apiKey" to PropertyDefinition(type = "string", credential = true),
                "email" to PropertyDefinition(type = "string"),
            )

        assertEquals(listOf("apiKey", "password"), AdminCredentialReset.resettableCredentials(schema))
        assertEquals(emptyList<String>(), AdminCredentialReset.resettableCredentials(null))
    }

    @Test
    fun `holds the reset for suspended and expired accounts only`() {
        assertTrue(AdminCredentialReset.isHeld(AccessStatusValue.SUSPENDED))
        assertTrue(AdminCredentialReset.isHeld(AccessStatusValue.EXPIRED))
        assertFalse("A new credential is how a locked account recovers", AdminCredentialReset.isHeld(AccessStatusValue.LOCKED))
        assertFalse(AdminCredentialReset.isHeld(AccessStatusValue.ACTIVE))
        assertFalse(AdminCredentialReset.isHeld(null))
    }

    @Test
    fun `wire names match the server contract`() {
        assertEquals("adminUserCredentialResetFlow", AdministrationFlowConfigKey.ADMIN_USER_CREDENTIAL_RESET)
        assertEquals("credential", AdministrationFlowInput.CREDENTIAL)
        assertEquals("EXPIRED", AccessStatusValue.EXPIRED)
    }
}
