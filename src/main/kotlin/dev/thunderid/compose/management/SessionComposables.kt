// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.management

import androidx.compose.runtime.Composable
import dev.thunderid.android.api.account.ManagedSessionListResponse
import dev.thunderid.android.api.account.ManagedSessionRevocationResponse
import dev.thunderid.android.api.account.SessionQueryKeys

// The signed-in user's own sessions (`/users/me/sessions`). These are the user's own requests, so they take no
// `fetcher`: they go through the SDK's transport like the other `/users/me` operations.

/** Loads a page of the signed-in user's live sessions. */
@Composable
fun rememberGetMeSessions(
    limit: Int? = null,
    offset: Int? = null,
    enabled: Boolean = true,
): ResourceQueryState<ManagedSessionListResponse> =
    rememberResourceQuery(
        listOf(SessionQueryKeys.ME_SESSIONS, "limit=${limit ?: ""}", "offset=${offset ?: ""}"),
        enabled,
    ) { it.getMeSessions(limit, offset) }

/** Remembers a mutation that revokes one of the signed-in user's sessions, by its ID. */
@Composable
fun rememberRevokeMeSession(): ResourceMutationState<String, ManagedSessionRevocationResponse> =
    rememberResourceMutation({ meSessionKeys() }) { client, id -> client.revokeMeSession(id) }

/**
 * Remembers a mutation that revokes the signed-in user's sessions. Its input is `excludeCurrent`: `true` keeps the
 * session that issued the access token.
 */
@Composable
fun rememberRevokeMeSessions(): ResourceMutationState<Boolean, ManagedSessionRevocationResponse> =
    rememberResourceMutation({ meSessionKeys() }) { client, excludeCurrent -> client.revokeMeSessions(excludeCurrent) }

/** The queries a revoke makes stale: every list of the user's sessions. */
internal fun meSessionKeys(): List<List<String>> = listOf(listOf(SessionQueryKeys.ME_SESSIONS))
