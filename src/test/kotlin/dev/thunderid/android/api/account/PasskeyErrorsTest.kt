// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.CreateCredentialUnknownException
import androidx.credentials.exceptions.domerrors.InvalidStateError
import androidx.credentials.exceptions.domerrors.NotAllowedError
import androidx.credentials.exceptions.domerrors.UnknownError
import androidx.credentials.exceptions.publickeycredential.CreatePublicKeyCredentialDomException
import dev.thunderid.android.IAMException
import dev.thunderid.android.ServerError
import dev.thunderid.android.ThunderIDErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasskeyErrorsTest {
    private val fallback = "user.passkeys.error.add"

    private fun server(
        code: ThunderIDErrorCode,
        serverCode: String,
    ) = IAMException(code, "refused", serverError = ServerError(serverCode))

    private fun ceremony(cause: Throwable) = IAMException(ThunderIDErrorCode.PASSKEY_FAILED, "Passkey registration failed", cause)

    @Test
    fun `the server's passkey codes get their own message`() {
        assertEquals("user.passkeys.error.not_found", resolvePasskeyErrorKey(server(ThunderIDErrorCode.NOT_FOUND, "PSK-1010"), fallback))
        assertEquals(
            "user.passkeys.error.name_too_long",
            resolvePasskeyErrorKey(server(ThunderIDErrorCode.INVALID_INPUT, "PSK-1016"), fallback),
        )
        assertEquals("user.passkeys.error.delegated", resolvePasskeyErrorKey(server(ThunderIDErrorCode.FORBIDDEN, "SPK-1002"), fallback))
        assertEquals(
            "user.passkeys.error.relying_party",
            resolvePasskeyErrorKey(server(ThunderIDErrorCode.INVALID_INPUT, "SPK-1003"), fallback),
        )
    }

    @Test
    fun `a 403 or 404 without a passkey code says so, and any other refusal falls back`() {
        assertEquals("user.passkeys.error.forbidden", resolvePasskeyErrorKey(server(ThunderIDErrorCode.FORBIDDEN, "USR-1001"), fallback))
        assertEquals("user.passkeys.error.not_found", resolvePasskeyErrorKey(IAMException(ThunderIDErrorCode.NOT_FOUND, "gone"), fallback))
        assertEquals(fallback, resolvePasskeyErrorKey(server(ThunderIDErrorCode.INVALID_INPUT, "PSK-9999"), fallback))
        assertEquals(fallback, resolvePasskeyErrorKey(IAMException(ThunderIDErrorCode.NETWORK_ERROR, "offline"), fallback))
        assertEquals(fallback, resolvePasskeyErrorKey(IllegalStateException("boom"), fallback))
        assertEquals(fallback, resolvePasskeyErrorKey(null, fallback))
    }

    @Test
    fun `Credential Manager failures while creating the passkey get their own message`() {
        assertEquals(
            "user.passkeys.error.cancelled",
            resolvePasskeyErrorKey(IAMException(ThunderIDErrorCode.PASSKEY_CANCELLED, "cancelled"), fallback),
        )
        assertEquals(
            "user.passkeys.error.already_registered",
            resolvePasskeyErrorKey(ceremony(CreatePublicKeyCredentialDomException(InvalidStateError(), "excluded")), fallback),
        )
        assertEquals(
            "user.passkeys.error.cancelled",
            resolvePasskeyErrorKey(ceremony(CreatePublicKeyCredentialDomException(NotAllowedError(), "timed out")), fallback),
        )
        assertEquals(
            "user.passkeys.error.unsupported",
            resolvePasskeyErrorKey(ceremony(CreateCredentialProviderConfigurationException("no provider")), fallback),
        )
        assertEquals(
            "user.passkeys.error.unsupported",
            resolvePasskeyErrorKey(IAMException(ThunderIDErrorCode.PASSKEY_NOT_SUPPORTED, "unsupported"), fallback),
        )
        assertEquals(fallback, resolvePasskeyErrorKey(ceremony(CreatePublicKeyCredentialDomException(UnknownError(), "?")), fallback))
        assertEquals(fallback, resolvePasskeyErrorKey(ceremony(CreateCredentialUnknownException("?")), fallback))
    }

    @Test
    fun `passkeys can be created from Android 9`() {
        assertFalse(isPasskeyCreationSupported(27))
        assertTrue(isPasskeyCreationSupported(28))
        assertTrue(isPasskeyCreationSupported(34))
    }

    @Test
    fun `reads the credential Credential Manager created, leaving out what the server does not take`() {
        val credential =
            PasskeyRegistrationCredential.fromRegistrationResponseJson(
                """{"id":"cred-1","rawId":"cred-1","type":"public-key","authenticatorAttachment":"platform",
                "response":{"attestationObject":"o2Nm","clientDataJSON":"eyJ0","transports":["internal","hybrid"],
                "publicKeyAlgorithm":-7},"clientExtensionResults":{"credProps":{"rk":true}}}""",
            )

        assertEquals("cred-1", credential.id)
        assertEquals("cred-1", credential.rawId)
        assertEquals("public-key", credential.type)
        assertEquals("platform", credential.authenticatorAttachment)
        assertEquals(PasskeyAttestationResponse("o2Nm", "eyJ0", listOf("internal", "hybrid")), credential.response)

        val minimal =
            PasskeyRegistrationCredential.fromRegistrationResponseJson(
                """{"id":"cred-2","response":{"attestationObject":"a","clientDataJSON":"c"}}""",
            )
        assertEquals("public-key", minimal.type)
        assertNull(minimal.rawId)
        assertNull(minimal.response.transports)
    }

    @Test
    fun `a name is trimmed, and a blank one saves no name`() {
        assertEquals("Work laptop", passkeyNameOf("  Work laptop "))
        assertNull(passkeyNameOf(""))
        assertNull(passkeyNameOf("   "))
    }
}
