// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SessionsApiTest {
    private val fake = FakeBackend()
    private val storage = InMemoryStorageAdapter()
    private val client = ThunderIDClient(fake)

    /** Records any request that reaches the management `http.fetcher`, which `/users/me/sessions` must never use. */
    private val managementFetcher =
        object : ThunderIDFetcher {
            val requests = mutableListOf<ThunderIDHttpRequest>()

            override suspend fun fetch(request: ThunderIDHttpRequest): ThunderIDHttpResponse {
                requests += request
                return ThunderIDHttpResponse(500, "")
            }
        }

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

    @Test
    fun `lists a page of the user's sessions with the user's token, through the SDK's own transport`() =
        runTest {
            fake.on(
                "GET",
                "$BASE/users/me/sessions?limit=5&offset=10",
                response(
                    200,
                    """{"totalResults":11,"startIndex":11,"count":1,"sessions":[{"id":"sess-1","subjectId":"user-1",
                    "type":"SSO","createdAt":"2026-10-14T09:00:00Z","authenticatedAt":"2026-10-14T09:00:00Z",
                    "lastActiveAt":"2026-10-14T09:05:00Z","isCurrent":true,"lastActiveIp":"203.0.113.7",
                    "userAgent":"curl/8.7.1","futureField":{"nested":1},
                    "participants":[{"appId":"app-1","appName":"Quickstart","type":"workload",
                    "firstJoinedAt":"2026-10-14T09:00:00Z","lastActiveAt":"2026-10-14T09:05:00Z"}]}]}""",
                ),
            )

            val page = signedIn().getMeSessions(limit = 5, offset = 10)

            assertEquals(11, page.totalResults)
            val session = page.sessions.single()
            assertEquals(true, session.isCurrent)
            assertEquals("203.0.113.7", session.lastActiveIp)
            assertNull(session.creationIp)
            // A value the server may add later arrives as it is.
            assertEquals("workload", session.participants.single().type)
            assertEquals("GET", fake.requests.single().method)
            assertEquals("Bearer user-token", fake.requests.single().headers["Authorization"])
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `reads a session without participants as having none`() =
        runTest {
            fake.on(
                "GET",
                "$BASE/users/me/sessions",
                response(
                    200,
                    """{"totalResults":1,"startIndex":1,"count":1,"sessions":[""" +
                        """{"id":"s","subjectId":"u","type":"DIRECT","createdAt":"","authenticatedAt":"","lastActiveAt":""}]}""",
                ),
            )

            val session = signedIn().getMeSessions().sessions.single()
            assertEquals(emptyList<ManagedSessionParticipant>(), session.participants)
        }

    @Test
    fun `lists without a query when no page is asked for`() =
        runTest {
            fake.on("GET", "$BASE/users/me/sessions", response(200, """{"totalResults":0,"startIndex":1,"count":0,"sessions":[]}"""))

            assertTrue(signedIn().getMeSessions().sessions.isEmpty())
        }

    @Test
    fun `revokes one session, encoding its identifier, and returns what revoking it did`() =
        runTest {
            fake.on(
                "DELETE",
                "$BASE/users/me/sessions/sess%2F1",
                response(
                    200,
                    """{"sessions":[{"id":"sess/1","subjectId":"user-1","type":"SSO","createdAt":"",
                    "authenticatedAt":"","lastActiveAt":"","participants":[{"appId":"app-1","firstJoinedAt":"",
                    "lastActiveAt":"","credentials":"revoked","notification":"requested",
                    "channel":"backchannel_logout"}]}]}""",
                ),
            )

            val revoked = signedIn().revokeMeSession("sess/1")

            val session = revoked.sessions.single()
            val participant = session.participants.single()
            assertEquals("revoked", participant.credentials)
            assertEquals("requested", participant.notification)
            assertEquals("backchannel_logout", participant.channel)
            val request = fake.requests.single()
            assertEquals("DELETE $BASE/users/me/sessions/sess%2F1", "${request.method} ${request.url}")
            assertTrue(managementFetcher.requests.isEmpty())
        }

    @Test
    fun `revokes every session, or every other one`() =
        runTest {
            fake.on("DELETE", "$BASE/users/me/sessions", response(200, """{"sessions":[]}"""))
            fake.on("DELETE", "$BASE/users/me/sessions?excludeCurrent=true", response(200, """{"sessions":[]}"""))
            val client = signedIn()

            client.revokeMeSessions()
            client.revokeMeSessions(excludeCurrent = true)

            assertEquals(
                listOf("DELETE $BASE/users/me/sessions", "DELETE $BASE/users/me/sessions?excludeCurrent=true"),
                fake.requests.map { "${it.method} ${it.url}" },
            )
        }

    @Test
    fun `a revoke answered with no content, or with no list, revoked no session`() =
        runTest {
            fake.on("DELETE", "$BASE/users/me/sessions/sess-1", response(204))
            fake.on("DELETE", "$BASE/users/me/sessions?excludeCurrent=true", response(200, "{}"))
            val client = signedIn()

            assertTrue(client.revokeMeSession("sess-1").sessions.isEmpty())
            assertTrue(client.revokeMeSessions(excludeCurrent = true).sessions.isEmpty())
        }

    @Test
    fun `reports a refused revoke with the server's error`() =
        runTest {
            fake.on("DELETE", "$BASE/users/me/sessions/sess-1", response(403, """{"code":"SSM-1007"}"""))
            fake.on(
                "DELETE",
                "$BASE/users/me/sessions?excludeCurrent=true",
                response(
                    400,
                    """{"code":"SSM-1006","message":{"key":"error.sessionmgt.current_session_unknown",
                    "defaultValue":"Current session unknown"}}""",
                ),
            )
            fake.on("GET", "$BASE/users/me/sessions", response(500, "{}"))
            val client = signedIn()

            val forbidden = assertFails(ThunderIDErrorCode.FORBIDDEN) { client.revokeMeSession("sess-1") }
            assertEquals("SSM-1007", forbidden.serverError?.code)
            val unknown = assertFails(ThunderIDErrorCode.INVALID_INPUT) { client.revokeMeSessions(excludeCurrent = true) }
            assertEquals("SSM-1006", unknown.serverError?.code)
            assertFails(ThunderIDErrorCode.SERVER_ERROR) { client.getMeSessions() }
        }

    @Test
    fun `refuses a blank session identifier before any request`() =
        runTest {
            val client = signedIn()

            assertFails(ThunderIDErrorCode.INVALID_INPUT) { client.revokeMeSession(" ") }
            assertTrue(fake.requests.isEmpty())
        }

    @Test
    fun `fails before initialization`() =
        runTest {
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.getMeSessions() }
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.revokeMeSession("sess-1") }
            assertFails(ThunderIDErrorCode.SDK_NOT_INITIALIZED) { client.revokeMeSessions() }
        }
}
