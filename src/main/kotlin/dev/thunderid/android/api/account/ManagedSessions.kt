// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import dev.thunderid.android.api.management.ApiPaginationLink

/**
 * An application, or an agent with its own OAuth client, that has used a session. Values the server may add
 * later, such as a new [type], arrive as they are.
 *
 * @property appId The application's ID, or the agent's.
 * @property appLogoUrl The application's logo URL, when it sets one. It comes from the server, so check its scheme
 *   before loading it.
 * @property appName The application's name, or the agent's display value, when either can be found.
 * @property channel Only in a revocation response, when [notification] is `requested` or `failed`: how the
 *   application is asked to sign out, such as `backchannel_logout`.
 * @property credentials Only in a revocation response: `revoked` when the application's grant in the session was
 *   revoked, `none_held` when its tokens stay valid.
 * @property notification Only in a revocation response: `requested`, `not_supported` or `failed`.
 * @property ouId The organization unit the application signed in under, when the sign-in had one.
 * @property type `app` or `agent`, when either can be found.
 */
data class ManagedSessionParticipant(
    val appId: String,
    val firstJoinedAt: String,
    val lastActiveAt: String,
    val appLogoUrl: String? = null,
    val appName: String? = null,
    val channel: String? = null,
    val credentials: String? = null,
    val notification: String? = null,
    val ouId: String? = null,
    val type: String? = null,
)

/**
 * A live session recorded by the ThunderID server. This is a server record, distinct from the tokens the SDK
 * stores for the signed-in user.
 *
 * @property type `SSO` when later sign-ins can reuse the session, `DIRECT` when it was recorded for one sign-in.
 * @property participants The applications and agents that have used the session, first joined first.
 * @property isCurrent Only on the signed-in user's own sessions: whether this session issued the access token the
 *   request was made with. Every session can be false, such as when the token came from an earlier grant.
 * @property subjectDisplayName The display value of the user or agent the session belongs to. Never set on the
 *   signed-in user's own sessions.
 * @property subjectType `user` or `agent`, when the subject can be found.
 * @property userAgent The User-Agent of the client that created the session, as that client sent it. Render it as
 *   plain text only.
 */
data class ManagedSession(
    val id: String,
    val subjectId: String,
    val type: String,
    val createdAt: String,
    val authenticatedAt: String,
    val lastActiveAt: String,
    val participants: List<ManagedSessionParticipant> = emptyList(),
    val absoluteExpiresAt: String? = null,
    val idleExpiresAt: String? = null,
    val creationIp: String? = null,
    val lastActiveIp: String? = null,
    val isCurrent: Boolean? = null,
    val subjectDisplayName: String? = null,
    val subjectType: String? = null,
    val userAgent: String? = null,
)

/** One page of sessions. */
data class ManagedSessionListResponse(
    val totalResults: Int,
    val startIndex: Int,
    val count: Int,
    val sessions: List<ManagedSession>,
    val links: List<ApiPaginationLink>? = null,
)

/**
 * The sessions a revocation ended, each with what revoking it did for each of its applications. Empty when there
 * was nothing to revoke.
 */
data class ManagedSessionRevocationResponse(
    val sessions: List<ManagedSession> = emptyList(),
)

/** Cache keys for the signed-in user's own sessions. */
object SessionQueryKeys {
    /** The signed-in user's own sessions, listed through `/users/me/sessions`. */
    const val ME_SESSIONS = "me-sessions"
}
