// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.management

import dev.thunderid.android.api.management.AccessStatus
import dev.thunderid.android.api.management.AccessStatusValue
import dev.thunderid.android.api.management.AdministrationFlowError
import dev.thunderid.android.api.management.ManagedUser
import dev.thunderid.compose.i18n.ThunderIDI18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserCredentialResetPartsTest {
    private val i18n = ThunderIDI18n()

    private fun user(
        status: String? = null,
        isReadOnly: Boolean? = null,
    ) = ManagedUser(
        id = "u-1",
        ouId = "ou-1",
        type = "person",
        attributes = mapOf("given_name" to "Aiko"),
        isReadOnly = isReadOnly,
        status = status?.let { AccessStatus(it) },
    )

    @Test
    fun `sends only an offered credential`() {
        val sent = mutableListOf<String>()

        val offer = credentialResetOffer(user(AccessStatusValue.LOCKED), listOf("password"), { sent += it }, isBlocked = false)

        assertEquals(listOf("password"), offer.credentials)
        assertFalse(offer.isHeld)
        offer.send?.invoke("given_name")
        offer.send?.invoke("password")
        assertEquals(listOf("password"), sent)
    }

    @Test
    fun `offers nothing unless the app turns it on, and nothing for a read-only or missing user`() {
        listOf(
            credentialResetOffer(user(), listOf("password"), null, isBlocked = false),
            credentialResetOffer(user(isReadOnly = true), listOf("password"), {}, isBlocked = false),
            credentialResetOffer(null, listOf("password"), {}, isBlocked = false),
        ).forEach { offer ->
            assertTrue(offer.credentials.isEmpty())
            assertNull(offer.send)
        }
    }

    @Test
    fun `holds the action for a suspended or expired user, and keeps the row`() {
        listOf(AccessStatusValue.SUSPENDED, AccessStatusValue.EXPIRED).forEach { status ->
            val offer = credentialResetOffer(user(status), listOf("password"), { error("held") }, isBlocked = false)

            assertEquals(listOf("password"), offer.credentials)
            assertTrue(offer.isHeld)
            assertNull(offer.send)
        }
    }

    @Test
    fun `suppresses sending while another operation runs`() {
        val offer = credentialResetOffer(user(), listOf("password"), { error("blocked") }, isBlocked = true)

        assertEquals(listOf("password"), offer.credentials)
        assertNull(offer.send)
        assertNotNull(credentialResetOffer(user(), listOf("password"), {}, isBlocked = false).send)
    }

    @Test
    fun `offers the action only when it is on and the server names a flow`() {
        assertEquals("admin-reset", adminCredentialResetFlowHandle(true, "admin-reset"))
        assertNull(adminCredentialResetFlowHandle(false, "admin-reset"))
        assertNull(adminCredentialResetFlowHandle(true, null))
        assertNull(adminCredentialResetFlowHandle(true, ""))
    }

    @Test
    fun `asks for confirmation naming the user and the credential`() {
        assertEquals(
            "Send Aiko a reset link for password? The current value stops working as soon as the link is sent.",
            i18n.translate("admin.users.details.credentials.reset_confirm", "name" to "Aiko", "credential" to "password"),
        )
        assertEquals(
            "Reset link sent for password. The current value no longer works until the user sets a new one.",
            i18n.translate("admin.users.details.credentials.sent", "credential" to "password"),
        )
    }

    @Test
    fun `a refused send shows the translated error, never the server text`() {
        val error = AdministrationFlowError("FET-1114", "User is suspended")

        assertEquals(
            "Could not send the reset link. Please try again.",
            toManagementErrorMessage(i18n, error, "admin.users.details.credentials.error"),
        )
    }

    @Test
    fun `a custom render gets the reset state and an action that sends`() {
        val sent = mutableListOf<String>()
        val offer = credentialResetOffer(user(), listOf("password"), { sent += it }, isBlocked = false)
        val state =
            UserDetailsState(
                user = user(),
                displayName = "Aiko",
                attributes = emptyMap(),
                groups = emptyList(),
                isLoading = false,
                error = null,
                isDeleting = false,
                isUpdating = false,
                onDelete = null,
                onUpdate = null,
                resettableCredentials = offer.credentials,
                credentialResetHeld = offer.isHeld,
                onSendCredentialReset = offer.send,
                sentCredentialReset = "password",
            )

        assertEquals(listOf("password"), state.resettableCredentials)
        assertEquals("password", state.sentCredentialReset)
        state.onSendCredentialReset?.invoke("password")
        assertEquals(listOf("password"), sent)
    }

    @Test
    fun `a custom render built without the reset gets none`() {
        val state =
            UserDetailsState(
                user = user(),
                displayName = "Aiko",
                attributes = emptyMap(),
                groups = emptyList(),
                isLoading = false,
                error = null,
                isDeleting = false,
                isUpdating = false,
                onDelete = null,
                onUpdate = null,
            )

        assertTrue(state.resettableCredentials.isEmpty())
        assertFalse(state.credentialResetHeld)
        assertNull(state.onSendCredentialReset)
        assertNull(state.sentCredentialReset)
    }
}
