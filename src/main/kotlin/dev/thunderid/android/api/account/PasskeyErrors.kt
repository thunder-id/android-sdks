// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import android.os.Build
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.domerrors.InvalidStateError
import androidx.credentials.exceptions.domerrors.NotAllowedError
import androidx.credentials.exceptions.publickeycredential.CreatePublicKeyCredentialDomException
import dev.thunderid.android.IAMException
import dev.thunderid.android.ThunderIDErrorCode

/** Translation keys for the server error codes a user can act on. */
private val PASSKEY_SERVER_ERROR_KEYS: Map<String, String> =
    mapOf(
        "PSK-1010" to "user.passkeys.error.not_found",
        "PSK-1016" to "user.passkeys.error.name_too_long",
        "SPK-1002" to "user.passkeys.error.delegated",
        "SPK-1003" to "user.passkeys.error.relying_party",
    )

private const val ERROR_ALREADY_REGISTERED = "user.passkeys.error.already_registered"
private const val ERROR_CANCELLED = "user.passkeys.error.cancelled"
private const val ERROR_UNSUPPORTED = "user.passkeys.error.unsupported"

/**
 * Picks the translation key for a failed passkey list, add or remove, the same way as every SDK's `Passkeys`. The
 * server's passkey error codes and the failures Credential Manager raises while the device creates the passkey get
 * their own message; a `403` without one of those codes, such as a suspended account, says the account cannot change
 * its passkeys; anything else falls back to [fallbackKey].
 *
 * @param error The error the operation raised.
 * @param fallbackKey The key to use when the error has no message of its own, such as `user.passkeys.error.add`.
 */
fun resolvePasskeyErrorKey(
    error: Throwable?,
    fallbackKey: String,
): String {
    val iam = error as? IAMException ?: return fallbackKey
    iam.serverError
        ?.code
        ?.let { PASSKEY_SERVER_ERROR_KEYS[it] }
        ?.let { return it }
    return when (iam.code) {
        ThunderIDErrorCode.FORBIDDEN -> "user.passkeys.error.forbidden"
        ThunderIDErrorCode.NOT_FOUND -> "user.passkeys.error.not_found"
        ThunderIDErrorCode.PASSKEY_CANCELLED -> ERROR_CANCELLED
        ThunderIDErrorCode.PASSKEY_NOT_SUPPORTED -> ERROR_UNSUPPORTED
        ThunderIDErrorCode.PASSKEY_FAILED -> credentialFailureKey(iam.cause) ?: fallbackKey
        else -> fallbackKey
    }
}

/** The key for a Credential Manager failure while creating a passkey, or `null` when it has none of its own. */
private fun credentialFailureKey(cause: Throwable?): String? =
    when (cause) {
        is CreatePublicKeyCredentialDomException -> {
            when (cause.domError) {
                // The authenticator already holds one of the credentials in `excludeCredentials`.
                is InvalidStateError -> ERROR_ALREADY_REGISTERED

                is NotAllowedError -> ERROR_CANCELLED

                else -> null
            }
        }

        is CreateCredentialProviderConfigurationException,
        is CreateCredentialUnsupportedException,
        is CreateCredentialNoCreateOptionException,
        -> {
            ERROR_UNSUPPORTED
        }

        else -> {
            null
        }
    }

/**
 * Whether this device can create passkeys through Credential Manager, which needs Android 9 (API 28) or later. A
 * device that passes can still lack a passkey provider; creating a passkey then fails with a message that says so.
 */
fun isPasskeyCreationSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.P
