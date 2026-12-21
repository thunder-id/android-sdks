// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose

import dev.thunderid.android.AttributeSchema
import dev.thunderid.android.SelfFlow
import dev.thunderid.android.SelfFlows
import dev.thunderid.android.ThunderIDClient
import dev.thunderid.android.ThunderIDConfig
import dev.thunderid.android.User
import dev.thunderid.android.UsersMeMetaResponse
import dev.thunderid.compose.i18n.ThunderIDI18n
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

/** Covers [ThunderIDState.getUserSchema]'s caching: the schema shared by every component that
 * needs it (e.g. [dev.thunderid.compose.components.account.UserProfile] and
 * [dev.thunderid.compose.components.account.ChangeCredential]) should be fetched once,
 * not once per component. */
class ThunderIDStateTest {
    private fun newState(
        client: ThunderIDClient,
        scope: CoroutineScope,
    ) = ThunderIDState(client = client, i18n = ThunderIDI18n(), scope = scope)

    @Test
    fun `getUserSchema fetches once and caches the result`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val schema = mapOf("password" to AttributeSchema(credential = true))
            coEvery { client.getUserMeta() } returns UsersMeMetaResponse(schema)
            val state = newState(client, this)

            val first = state.getUserSchema()
            val second = state.getUserSchema()

            assertSame(first, second)
            assertEquals(schema, first)
            coVerify(exactly = 1) { client.getUserMeta() }
        }

    @Test
    fun `getUserSchema issues only one network call for several concurrent callers`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val schema = mapOf("pin" to AttributeSchema(credential = true))
            coEvery { client.getUserMeta() } returns UsersMeMetaResponse(schema)
            val state = newState(client, this)

            // Models UserProfile and two ChangeCredential instances all mounting on the same
            // screen and each asking for the schema around the same time.
            val callers = List(3) { async { state.getUserSchema() } }

            callers.forEach { assertEquals(schema, it.await()) }
            coVerify(exactly = 1) { client.getUserMeta() }
        }

    @Test
    fun `getUserSchema does not cache a failed fetch`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val schema = mapOf("password" to AttributeSchema(credential = true))
            coEvery { client.getUserMeta() } throws
                RuntimeException("network error") andThen
                UsersMeMetaResponse(schema)
            val state = newState(client, this)

            try {
                state.getUserSchema()
                fail("expected the first call to throw")
            } catch (e: RuntimeException) {
                assertEquals("network error", e.message)
            }

            val result = state.getUserSchema()

            assertEquals(schema, result)
            coVerify(exactly = 2) { client.getUserMeta() }
        }

    @Test
    fun `refresh clears the cached schema so the next access refetches`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val schema = mapOf("password" to AttributeSchema(credential = true))
            coEvery { client.getUserMeta() } returns UsersMeMetaResponse(schema)
            coEvery { client.isSignedIn() } returns true
            coEvery { client.getUser() } returns User(mapOf("sub" to "u1"))
            val state = newState(client, this)
            state.isInitialized = true
            state.fetchUserProfileEnabled = false
            state.getUserSchema()

            state.refresh()

            assertNull(state.userSchema)
            coVerify(exactly = 1) { client.getUserMeta() }
        }

    @Test
    fun `the schema and the self flows share one request`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val flows = SelfFlows(attributeVerification = SelfFlow("email-link"))
            coEvery { client.getUserMeta() } returns
                UsersMeMetaResponse(mapOf("email" to AttributeSchema(type = "email")), flows)
            val state = newState(client, this)

            val schema = async { state.getUserSchema() }
            val selfFlows = async { state.getSelfFlows() }

            assertEquals("email", schema.await()["email"]?.type)
            assertEquals(flows, selfFlows.await())
            assertEquals(flows, state.getSelfFlows())
            coVerify(exactly = 1) { client.getUserMeta() }
        }

    @Test
    fun `refresh clears the cached self flows with the schema`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            coEvery { client.getUserMeta() } returns UsersMeMetaResponse(flows = SelfFlows(SelfFlow("email-link")))
            coEvery { client.isSignedIn() } returns true
            coEvery { client.getUser() } returns User(mapOf("sub" to "u1"))
            val state = newState(client, this)
            state.isInitialized = true
            state.fetchUserProfileEnabled = false
            state.getSelfFlows()

            state.refresh()
            state.getSelfFlows()

            coVerify(exactly = 2) { client.getUserMeta() }
        }

    @Test
    fun `a backend session end clears the cached self flows`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val sessionEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
            coEvery { client.initialize(any(), any()) } returns true
            every { client.isBackendMode() } returns true
            every { client.sessionEnded } returns sessionEnded
            coEvery { client.isSignedIn() } returns false
            coEvery { client.getUserMeta() } returns UsersMeMetaResponse(flows = SelfFlows(SelfFlow("email-link")))
            val state = newState(client, backgroundScope)
            state.initialize(ThunderIDConfig(baseUrl = "https://localhost:8090"))
            runCurrent()
            state.getSelfFlows()

            sessionEnded.emit(Unit)
            runCurrent()
            state.getSelfFlows()

            coVerify(exactly = 2) { client.getUserMeta() }
        }

    @Test
    fun `refresh discards a meta read started before it`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val before = CompletableDeferred<UsersMeMetaResponse>()
            var reads = 0
            coEvery { client.getUserMeta() } coAnswers {
                if (++reads == 1) before.await() else UsersMeMetaResponse(flows = SelfFlows(SelfFlow("after")))
            }
            coEvery { client.isSignedIn() } returns true
            coEvery { client.getUser() } returns User(mapOf("sub" to "u1"))
            val state = newState(client, this)
            state.isInitialized = true
            state.fetchUserProfileEnabled = false
            val pending = async { state.getSelfFlows() }
            runCurrent()

            state.refresh()
            before.complete(UsersMeMetaResponse(flows = SelfFlows(SelfFlow("before"))))

            assertEquals("before", pending.await().attributeVerification?.handle)
            assertEquals("after", state.getSelfFlows().attributeVerification?.handle)
            coVerify(exactly = 2) { client.getUserMeta() }
        }

    @Test
    fun `a backend session end discards a meta read started before it`() =
        runTest {
            val client = mockk<ThunderIDClient>()
            val sessionEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
            val before = CompletableDeferred<UsersMeMetaResponse>()
            var reads = 0
            coEvery { client.initialize(any(), any()) } returns true
            every { client.isBackendMode() } returns true
            every { client.sessionEnded } returns sessionEnded
            coEvery { client.isSignedIn() } returns false
            coEvery { client.getUserMeta() } coAnswers {
                if (++reads == 1) before.await() else UsersMeMetaResponse(flows = SelfFlows(SelfFlow("after")))
            }
            val state = newState(client, backgroundScope)
            state.initialize(ThunderIDConfig(baseUrl = "https://localhost:8090"))
            runCurrent()
            val pending = async { state.getSelfFlows() }
            runCurrent()

            sessionEnded.emit(Unit)
            runCurrent()
            before.complete(UsersMeMetaResponse(flows = SelfFlows(SelfFlow("before"))))
            pending.await()

            assertNull(state.selfFlows)
            assertEquals("after", state.getSelfFlows().attributeVerification?.handle)
        }
}
