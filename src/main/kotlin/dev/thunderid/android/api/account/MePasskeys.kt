// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** The longest passkey name the server accepts. */
const val PASSKEY_NAME_MAX_LENGTH: Int = 64

/**
 * One of the signed-in user's passkeys.
 *
 * @property id The base64url-encoded credential ID.
 * @property name The name the user gave the passkey, if any. The server sets no default.
 */
data class Passkey(
    val id: String,
    val name: String? = null,
)

/** The signed-in user's passkeys, as `GET /users/me/passkeys` returns them. The list is not paged. */
data class PasskeyListResponse(
    val passkeys: List<Passkey> = emptyList(),
)

/**
 * What the server returns when adding a passkey starts.
 *
 * @property publicKeyCredentialCreationOptions The WebAuthn `PublicKeyCredentialCreationOptions` as a JSON string,
 *   with binary fields base64url-encoded: the form Credential Manager's `CreatePublicKeyCredentialRequest` takes.
 * @property sessionToken The token to send back when finishing.
 */
data class PasskeyRegistrationStartResponse(
    val publicKeyCredentialCreationOptions: String,
    val sessionToken: String,
)

/**
 * The attestation of a passkey the device created, with binary fields base64url-encoded.
 *
 * @property transports How the authenticator can be reached, such as `internal` or `hybrid`, when the device said.
 */
data class PasskeyAttestationResponse(
    val attestationObject: String,
    val clientDataJSON: String,
    val transports: List<String>? = null,
)

/**
 * The credential the device created, with binary fields base64url-encoded, as the server takes it when adding a
 * passkey finishes.
 */
data class PasskeyRegistrationCredential(
    val id: String,
    val response: PasskeyAttestationResponse,
    val type: String = "public-key",
    val rawId: String? = null,
    val authenticatorAttachment: String? = null,
) {
    companion object {
        /**
         * Reads the credential from a Credential Manager `registrationResponseJson`, the standard WebAuthn
         * `PublicKeyCredential.toJSON()` shape. Members the server does not take, such as
         * `clientExtensionResults`, are left out.
         */
        fun fromRegistrationResponseJson(json: String): PasskeyRegistrationCredential {
            val root = JsonParser.parseString(json).asJsonObject
            val response = root.getAsJsonObject("response")
            return PasskeyRegistrationCredential(
                id = root.get("id").asString,
                response =
                    PasskeyAttestationResponse(
                        attestationObject = response.get("attestationObject").asString,
                        clientDataJSON = response.get("clientDataJSON").asString,
                        transports =
                            response
                                .get("transports")
                                ?.takeIf { it.isJsonArray }
                                ?.asJsonArray
                                ?.mapNotNull { it.stringOrNull() },
                    ),
                type = root.get("type")?.stringOrNull() ?: "public-key",
                rawId = root.get("rawId")?.stringOrNull(),
                authenticatorAttachment = root.get("authenticatorAttachment")?.stringOrNull(),
            )
        }
    }
}

/**
 * The name to save a passkey under: [input] trimmed, or `null` when nothing is left, which saves the passkey
 * without a name.
 */
fun passkeyNameOf(input: String): String? = input.trim().ifEmpty { null }

/** The start response the server sent, with the creation options kept as JSON so their numbers stay as they are. */
internal data class PasskeyRegistrationStartBody(
    val publicKeyCredentialCreationOptions: JsonObject? = null,
    val sessionToken: String? = null,
)

private fun JsonElement.stringOrNull(): String? = takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

/** Cache keys for the signed-in user's own passkeys. */
object PasskeyQueryKeys {
    /** The signed-in user's own passkeys, listed through `/users/me/passkeys`. */
    const val ME_PASSKEYS = "me-passkeys"
}

/** The body of `POST /users/me/passkeys/register/finish`. A `null` [name] is left out, saving no name. */
internal data class FinishMePasskeyRegistrationRequest(
    val name: String?,
    val publicKeyCredential: PasskeyRegistrationCredential,
    val sessionToken: String,
)
