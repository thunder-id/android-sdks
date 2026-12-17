// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

/**
 * The authenticated user.
 *
 * A deployment's claims are dynamic, so the user *is* the claim set: every claim comes
 * through untouched and is readable by key. The few well-known claims mirror the
 * `KnownUser` keys in the JavaScript SDK and are plain accessors, not mapped fields, so
 * they read the claim of the same name and nothing else.
 */
data class User(
    /** Every claim exactly as the server sent it. */
    val claims: Map<String, Any> = emptyMap(),
) {
    /** Reads any claim by name, including ones this SDK has never heard of. */
    operator fun get(claim: String): Any? = claims[claim]

    val sub: String? get() = this["sub"] as? String
    val username: String? get() = this["username"] as? String
    val email: String? get() = this["email"] as? String
    val displayName: String? get() = this["displayName"] as? String
    val givenName: String? get() = this["givenName"] as? String
    val familyName: String? get() = this["familyName"] as? String

    /** Every claim except [RESERVED_CLAIMS]. */
    val profileClaims: Map<String, Any>
        get() = claims.filterKeys { it !in RESERVED_CLAIMS }

    companion object {
        /** Protocol claims: they describe the token, not the user. */
        val RESERVED_CLAIMS: Set<String> =
            setOf(
                "sub",
                "iss",
                "aud",
                "exp",
                "iat",
                "nbf",
                "jti",
                "azp",
                "nonce",
                "typ",
                "at_hash",
                "c_hash",
                "sid",
                "scope",
                "client_id",
                "acr",
                "amr",
                "auth_time",
            )
    }
}

data class UserProfile(
    val id: String,
    val ouId: String? = null,
    val type: String? = null,
    val attributes: Map<String, Any> = emptyMap(),
    val display: String? = null,
    val isReadOnly: Boolean = false,
    /**
     * The attributes whose current value the user has verified, keyed by attribute name. Read-only and
     * reported by the server: `null` when it does not report verification, so every status is unknown,
     * and empty when none is verified.
     */
    val verifiedAttributes: Map<String, VerifiedAttribute>? = null,
)

/** Verification record of one of the user's attributes, as `/users/me` returns it. */
data class VerifiedAttribute(
    /** When the attribute's current value was verified, as an RFC 3339 timestamp. */
    val verifiedAt: String? = null,
)

/** Attribute schema metadata returned by `GET /users/me/meta`. */
data class AttributeSchema(
    val credential: Boolean? = null,
    val description: String? = null,
    val displayName: String? = null,
    val mutability: String? = null,
    val readOnly: Boolean? = null,
    val regex: String? = null,
    val required: Boolean? = null,
    val subAttributes: List<AttributeSchema>? = null,
    val type: String? = null,
    val unique: Boolean? = null,
)

/** A `SELF` flow the server names for a self-service task. */
data class SelfFlow(
    /** Handle to start the flow with. */
    val handle: String,
)

/**
 * The `SELF` flows the server names for self-service tasks, from `GET /users/me/meta`. A task the server
 * names no flow for is `null`.
 */
data class SelfFlows(
    /** The flow that verifies one of the user's attributes, such as their email address. */
    val attributeVerification: SelfFlow? = null,
) {
    internal companion object {
        /** Reads [element] leniently: an entry of another shape reads as not named. */
        fun from(element: JsonElement?): SelfFlows {
            val flows = element?.takeIf { it.isJsonObject }?.asJsonObject ?: return SelfFlows()
            return SelfFlows(attributeVerification = flow(flows.get("attributeVerification")))
        }

        private fun flow(element: JsonElement?): SelfFlow? {
            val handle = element?.takeIf { it.isJsonObject }?.asJsonObject?.get("handle")
            if (handle == null || !handle.isJsonPrimitive || !handle.asJsonPrimitive.isString) return null
            return handle.asString.takeIf { it.isNotBlank() }?.let { SelfFlow(it) }
        }
    }
}

/** Response of `GET /users/me/meta`: the user type schema and the self-service flows the server names. */
data class UsersMeMetaResponse(
    /** The attribute schema of the user's type, keyed by attribute name. */
    val schema: Map<String, AttributeSchema> = emptyMap(),
    /** The self-service flows the server names; empty when it names none. */
    val flows: SelfFlows = SelfFlows(),
) {
    internal companion object {
        private val schemaType = object : TypeToken<Map<String, AttributeSchema>>() {}.type

        /**
         * Reads only `schema` and `flows`, so a key the server adds later never stops the schema from
         * loading, and `flows` of another shape reads as naming no flow.
         */
        fun from(body: JsonObject): UsersMeMetaResponse {
            val schema = body.get("schema")?.takeUnless { it.isJsonNull }
            return UsersMeMetaResponse(
                schema = schema?.let { Gson().fromJson<Map<String, AttributeSchema>>(it, schemaType) }.orEmpty(),
                flows = SelfFlows.from(body.get("flows")),
            )
        }
    }
}

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("id_token") val idToken: String? = null,
    val scope: String? = null,
    /** Returned by a code exchange whose sign-in asked for the `device_sso` scope; switches organization units. */
    @SerializedName("device_secret") val deviceSecret: String? = null,
)

/**
 * Options for a redirect-mode sign-in.
 *
 * @property organizationUnitId Bounds the sign-in to this organization unit: the user signs in to it at
 * `{baseUrl}/ou/{organizationUnitId}/oauth2/authorize`, and the code is redeemed at the unit's token
 * endpoint. When sign-in runs on a backend, it goes to the backend's sign-in endpoint as `ouId`.
 */
data class SignInOptions(
    val prompt: String? = null,
    val loginHint: String? = null,
    val fidp: String? = null,
    val extra: Map<String, Any> = emptyMap(),
    val organizationUnitId: String? = null,
)

data class SignUpOptions(
    val appId: String? = null,
    val extra: Map<String, Any> = emptyMap(),
)

data class SignOutOptions(
    val idTokenHint: String? = null,
    val extra: Map<String, Any> = emptyMap(),
)

data class TokenExchangeRequestConfig(
    val subjectToken: String,
    val subjectTokenType: String,
    val requestedTokenType: String? = null,
    val audience: String? = null,
)

data class EmbeddedSignInPayload(
    val flowId: String? = null,
    val actionId: String? = null,
    val inputs: Map<String, String> = emptyMap(),
    val challengeToken: String? = null,
)

/**
 * @property organizationUnitId Bounds an `AUTHENTICATION` flow to this organization unit. It is sent as
 * `ouId` on the request that starts the flow, never on a continuation.
 */
data class EmbeddedFlowRequestConfig(
    val applicationId: String,
    val flowType: FlowType = FlowType.AUTHENTICATION,
    val organizationUnitId: String? = null,
)

enum class FlowType(
    val value: String,
) {
    AUTHENTICATION("AUTHENTICATION"),
    REGISTRATION("REGISTRATION"),
    PASSWORD_RECOVERY("PASSWORD_RECOVERY"),
    INVITED_USER_REGISTRATION("INVITED_USER_REGISTRATION"),

    /** The server's device authorization flow, which a signed-in user runs to approve a device. */
    DEVICE_GRANT("DEVICE_GRANT"),

    /** An operation the signed-in user runs on their own account, such as verifying an attribute. */
    SELF("SELF"),

    /**
     * An operation an administrator starts for a user, such as sending them an email verification link. The
     * administrator's token starts it; the user continues it from the link, with no token.
     */
    ADMIN_INITIATED("ADMIN_INITIATED"),
}

data class EmbeddedFlowResponse(
    @SerializedName("executionId") val flowId: String? = null,
    val flowStatus: FlowStatus,
    val stepId: String? = null,
    val type: String? = null,
    val data: FlowStepData? = null,
    val assertion: String? = null,
    val failureReason: String? = null,
    val challengeToken: String? = null,
    val error: FlowError? = null,
    /** The signed assertion a terminally failed flow returns, which a `DEVICE_GRANT` flow relays to the server. */
    val errorAssertion: String? = null,
    /** The SSO sessions the step started. The client keeps them for a later organization unit switch. */
    val sessionData: List<FlowSessionData>? = null,
    /** The flow identifiers of the SSO sessions the step ended. */
    val clearedSessions: List<String>? = null,
    /**
     * How many seconds the flow execution stays valid, from when this response was sent. Present while the flow is
     * not complete. A request for the execution after that fails with [ThunderIDErrorCode.FLOW_EXPIRED].
     */
    val expiresIn: Long? = null,
)

/**
 * An SSO session an app-native flow step started.
 *
 * @property expiresIn Seconds until the session's absolute timeout. `null` when the server sets none.
 */
data class FlowSessionData(
    val flowIdentifier: String? = null,
    val sessionHandle: String? = null,
    val expiresIn: Long? = null,
)

/** The flow execution `error` object, which replaced `failureReason`. */
data class FlowError(
    val code: String? = null,
    val message: FlowErrorText? = null,
    val description: FlowErrorText? = null,
)

data class FlowErrorText(
    val key: String? = null,
    /** The untranslated text, with [params] already substituted. */
    val defaultValue: String? = null,
    /** Values for the `{{param(name)}}` placeholders a translation of [key] keeps. */
    val params: Map<String, String>? = null,
)

enum class FlowStatus { PROMPT_ONLY, INCOMPLETE, COMPLETE, ERROR }

data class FlowStepData(
    val actions: List<FlowAction>? = null,
    val inputs: List<FlowInput>? = null,
    val meta: FlowMeta? = null,
    val additionalData: Map<String, Any>? = null,
    /** The provider URL a `REDIRECTION` step (a federated/social TRIGGER action) sends the user to. */
    val redirectURL: String? = null,
)

data class FlowAction(
    val id: String? = null,
    val ref: String? = null,
    val nextNode: String? = null,
    val type: String? = null,
    val label: String? = null,
    val eventType: String? = null,
    val variant: String? = null,
    @SerializedName("image") val icon: String? = null,
)

data class FlowInput(
    @SerializedName("identifier") val name: String,
    val type: String? = null,
    val required: Boolean? = null,
    /** The values a `SELECT` input accepts, such as the organization units a Resolve OU step offers. */
    val options: List<String>? = null,
)

data class FlowMeta(
    val components: List<FlowComponent>? = null,
)

data class FlowComponent(
    val id: String? = null,
    val ref: String? = null,
    val type: String? = null,
    val category: String? = null,
    val label: String? = null,
    val placeholder: String? = null,
    val variant: String? = null,
    val eventType: String? = null,
    val align: String? = null,
    @SerializedName("image") val icon: String? = null,
    /** The `additionalData` key a data-bound display component (e.g. `KEY_VALUE_LIST`) reads its value from. */
    val source: String? = null,
    val components: List<FlowComponent>? = null,
)
