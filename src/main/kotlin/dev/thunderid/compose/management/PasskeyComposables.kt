// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.management

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.thunderid.android.api.account.Passkey
import dev.thunderid.android.api.account.PasskeyListResponse
import dev.thunderid.android.api.account.PasskeyQueryKeys
import dev.thunderid.android.api.account.PasskeyRegistrationCredential
import dev.thunderid.android.api.auth.PasskeyClient
import dev.thunderid.compose.LocalThunderID

// The signed-in user's own passkeys (`/users/me/passkeys`). These are the user's own requests, so they take no
// `fetcher`: they go through the SDK's transport like the other `/users/me` operations.

/**
 * A passkey the device created that has not been saved yet. Hand it to [rememberSaveMePasskey] with a name.
 *
 * @property credential The credential the device created.
 * @property sessionToken The session token adding the passkey started with.
 */
data class PendingMePasskey(
    val credential: PasskeyRegistrationCredential,
    val sessionToken: String,
)

/** What saving a [PendingMePasskey] takes: the passkey, and the name to give it. A blank name saves none. */
data class SaveMePasskeyInput(
    val passkey: PendingMePasskey,
    val name: String? = null,
)

/**
 * Loads the signed-in user's passkeys. The query is keyed on the signed-in user, so when another user signs in it
 * starts empty and loads again instead of showing the previous user's passkeys.
 */
@Composable
fun rememberGetMePasskeys(enabled: Boolean = true): ResourceQueryState<PasskeyListResponse> {
    val user = LocalThunderID.current.user
    return rememberResourceQuery(listOf(PasskeyQueryKeys.ME_PASSKEYS, "user=${user?.sub.orEmpty()}"), enabled) {
        it.getMePasskeys()
    }
}

/**
 * Remembers a mutation that starts adding a passkey and has the device create it through Credential Manager. Its
 * input is the relying party ID, or `null` for the application's own. Nothing is saved until the passkey it returns
 * goes to [rememberSaveMePasskey].
 */
@Composable
fun rememberCreateMePasskey(passkeyClient: PasskeyClient? = null): ResourceMutationState<String?, PendingMePasskey> {
    val context = LocalContext.current
    val ceremony = passkeyClient ?: remember { PasskeyClient() }
    return rememberResourceMutation({ emptyList() }) { client, relyingPartyId ->
        val start = client.startMePasskeyRegistration(relyingPartyId)
        val credentialJson = ceremony.createCredential(context, start.publicKeyCredentialCreationOptions)
        PendingMePasskey(PasskeyRegistrationCredential.fromRegistrationResponseJson(credentialJson), start.sessionToken)
    }
}

/** Remembers a mutation that saves a passkey the device created, with the name the user gave it. */
@Composable
fun rememberSaveMePasskey(): ResourceMutationState<SaveMePasskeyInput, Passkey> =
    rememberResourceMutation({ mePasskeyKeys() }) { client, input ->
        client.finishMePasskeyRegistration(input.passkey.credential, input.passkey.sessionToken, input.name)
    }

/** Remembers a mutation that removes one of the signed-in user's passkeys, by its ID. */
@Composable
fun rememberDeleteMePasskey(): ResourceMutationState<String, Unit> =
    rememberResourceMutation({ mePasskeyKeys() }) { client, id -> client.deleteMePasskey(id) }

/** The queries an add or remove makes stale: the user's passkeys. */
internal fun mePasskeyKeys(): List<List<String>> = listOf(listOf(PasskeyQueryKeys.ME_PASSKEYS))
