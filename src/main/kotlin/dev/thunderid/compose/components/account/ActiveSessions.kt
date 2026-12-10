// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.thunderid.android.api.account.ManagedSession
import dev.thunderid.android.api.account.ManagedSessionRevocationResponse
import dev.thunderid.android.api.account.describeSessionList
import dev.thunderid.android.api.account.getSessionDeviceName
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.management.AdminErrorBanner
import dev.thunderid.compose.components.management.AdminLoading
import dev.thunderid.compose.components.management.AdminMuted
import dev.thunderid.compose.components.management.AdminSection
import dev.thunderid.compose.components.management.adminTag
import dev.thunderid.compose.components.management.toManagementErrorMessage
import dev.thunderid.compose.management.meSessionKeys
import dev.thunderid.compose.management.rememberGetMeSessions
import dev.thunderid.compose.management.rememberResourceMutation
import kotlinx.coroutines.launch

/**
 * What [BaseActiveSessions] hands its `content` lambda.
 *
 * @property sessions The sessions, the current one first.
 * @property totalResults How many sessions the user has in all, or the number of sessions given when it is unknown.
 * @property error A translated message, such as a failed load or revoke, or `null` when there is nothing to report.
 * @property onRevoke Revokes one session by its ID. `null` when not allowed. The built-in UI offers it for every
 *   session but the current one and asks for confirmation first; a custom render must ask too.
 * @property onRevokeOthers Revokes every session but the current one. `null` when not allowed, or when there is no
 *   other session. The built-in UI asks for confirmation first; a custom render must too.
 */
data class ActiveSessionsState(
    val sessions: List<ManagedSession>,
    val totalResults: Int,
    val isLoading: Boolean,
    val error: String?,
    val revokingSessionId: String?,
    val isRevokingOthers: Boolean,
    val onRevoke: ((String) -> Unit)?,
    val onRevokeOthers: (() -> Unit)?,
)

/**
 * The signed-in user's sessions, rendered from the data it is given. Each session is a row naming its device, the
 * current one first and marked as this device, which opens to show its IP address, when it signed in and was last
 * active, and its applications. With [onRevoke], an opened session other than the current one can be revoked, and
 * with [onRevokeOthers] every other session at once; each asks for confirmation first. [ActiveSessions] loads the
 * data for you.
 *
 * @param totalResults How many sessions the user has in all, when [sessions] is one page of them. Defaults to the
 *   number of [sessions].
 * @param error A translated message to show above the list.
 * @param onRevoke Called with a session's ID once the user confirms revoking it. The action is hidden when `null`.
 * @param onRevokeOthers Called once the user confirms revoking every session but the current one. The action is
 *   hidden when `null`, and when there is no other session.
 * @param revokingSessionId The session whose revoke is in flight.
 * @param isRevokingOthers Whether revoking every other session is in flight.
 * @param title Replaces the "Active sessions" heading. Pass an empty string to omit it.
 * @param cardLayout Wraps the list in a bordered card.
 * @param content Renders custom UI in place of the built-in list, from the sessions, the loading and error state,
 *   and the revoke actions when they are allowed.
 */
@Composable
fun BaseActiveSessions(
    sessions: List<ManagedSession>,
    modifier: Modifier = Modifier,
    totalResults: Int? = null,
    isLoading: Boolean = false,
    error: String? = null,
    onRevoke: ((String) -> Unit)? = null,
    onRevokeOthers: (() -> Unit)? = null,
    revokingSessionId: String? = null,
    isRevokingOthers: Boolean = false,
    title: String? = null,
    cardLayout: Boolean = false,
    content: (@Composable (ActiveSessionsState) -> Unit)? = null,
) {
    val i18n = LocalThunderID.current.i18n
    val translate = i18n.sessionTranslator()
    val description = describeSessionList(sessions, totalResults, translate)
    val revokeOthers = onRevokeOthers.takeIf { description.hasOtherSessions }
    if (content != null) {
        Box(modifier = modifier) {
            content(
                ActiveSessionsState(
                    sessions = description.sessions,
                    totalResults = description.totalResults,
                    isLoading = isLoading,
                    error = error,
                    revokingSessionId = revokingSessionId,
                    isRevokingOthers = isRevokingOthers,
                    onRevoke = onRevoke,
                    onRevokeOthers = revokeOthers,
                ),
            )
        }
        return
    }
    val busy = isRevokingOthers || revokingSessionId != null
    // One session open at a time, so a long list stays short.
    var expandedId by remember { mutableStateOf<String?>(null) }
    var confirmingSessionId by remember { mutableStateOf<String?>(null) }
    var confirmingOthers by remember { mutableStateOf(false) }
    ActiveSessionsFrame(cardLayout, modifier) {
        AdminSection(
            block = ACTIVE_SESSIONS,
            title = title ?: i18n.resolve("user.sessions.heading"),
            description = description.summary,
            actions =
                revokeOthers?.let {
                    {
                        OutlinedButton(
                            onClick = { confirmingOthers = true },
                            enabled = !busy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, "revoke-others")),
                        ) {
                            if (isRevokingOthers) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(i18n.resolve("user.sessions.revoke_others"))
                        }
                    }
                },
        ) {
            error?.let { AdminErrorBanner(it) }
            when {
                sessions.isEmpty() && isLoading -> {
                    AdminLoading()
                }

                sessions.isEmpty() && error == null -> {
                    Box(modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, "empty"))) {
                        AdminMuted(i18n.resolve("user.sessions.empty"))
                    }
                }
            }
            if (description.sessions.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    description.sessions.forEachIndexed { index, session ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val expanded = expandedId == session.id
                        ActiveSessionRow(
                            session = session,
                            expanded = expanded,
                            onToggle = { expandedId = if (expanded) null else session.id },
                            onRevoke =
                                if (onRevoke != null && session.isCurrent != true) {
                                    { confirmingSessionId = session.id }
                                } else {
                                    null
                                },
                            isRevoking = revokingSessionId == session.id,
                            busy = busy,
                        )
                    }
                }
            }
        }
    }
    if (confirmingOthers && revokeOthers != null) {
        ActiveSessionsConfirmDialog(
            action = "revoke-others",
            text = i18n.resolve("user.sessions.revoke_others.confirm"),
            enabled = !busy,
            onConfirm = {
                confirmingOthers = false
                revokeOthers()
            },
            onDismiss = { confirmingOthers = false },
        )
    }
    // A session that turns current can't be revoked, so its confirmation closes and stays closed.
    val confirming = description.sessions.firstOrNull { it.id == confirmingSessionId && it.isCurrent != true }
    LaunchedEffect(confirming == null) { if (confirming == null) confirmingSessionId = null }
    if (confirming != null && onRevoke != null) {
        ActiveSessionsConfirmDialog(
            action = "revoke",
            text =
                translate(
                    "user.sessions.revoke.confirm",
                    mapOf("device" to getSessionDeviceName(confirming, translate)),
                ),
            enabled = !busy,
            onConfirm = {
                confirmingSessionId = null
                onRevoke(confirming.id)
            },
            onDismiss = { confirmingSessionId = null },
        )
    }
}

/** Wraps [content] in a bordered card when [cardLayout] is set. */
@Composable
private fun ActiveSessionsFrame(
    cardLayout: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    if (!cardLayout) {
        Box(modifier = modifier) { content() }
        return
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

/**
 * The signed-in user's active sessions through `/users/me/sessions`, with the device, the IP address, when each
 * signed in and was last active, and the applications it reaches. The user can revoke any session but the current
 * one, or every other session at once, after confirming. The list loads again after each revoke.
 *
 * @param limit The most sessions to list, from 1 to 100. Defaults to the server's page size. Only this first page
 *   is listed; sessions beyond it can still be revoked with "revoke all others".
 * @param title Replaces the "Active sessions" heading. Pass an empty string to omit it.
 * @param cardLayout Wraps the list in a bordered card. Set it to `false` to render it without one.
 * @param content Renders custom UI in place of the built-in list. See [BaseActiveSessions].
 */
@Composable
fun ActiveSessions(
    modifier: Modifier = Modifier,
    limit: Int? = null,
    title: String? = null,
    cardLayout: Boolean = true,
    content: (@Composable (ActiveSessionsState) -> Unit)? = null,
) {
    val i18n = LocalThunderID.current.i18n
    val scope = rememberCoroutineScope()
    val list = rememberGetMeSessions(limit = limit)
    // One mutation for both revokes, so the error belongs to the last one that ran.
    val revoke =
        rememberResourceMutation<String?, ManagedSessionRevocationResponse>({ meSessionKeys() }) { client, sessionId ->
            if (sessionId != null) client.revokeMeSession(sessionId) else client.revokeMeSessions(excludeCurrent = true)
        }
    val queue = remember { SessionRevokeQueue() }
    val run = { sessionId: String? ->
        if (queue.add(sessionId)) {
            scope.launch {
                do {
                    revoke.mutate(queue.current)
                } while (queue.finish())
            }
        }
        Unit
    }
    BaseActiveSessions(
        sessions = list.data?.sessions.orEmpty(),
        modifier = modifier,
        totalResults = list.data?.totalResults,
        isLoading = list.isLoading,
        error =
            toManagementErrorMessage(i18n, revoke.error, "user.sessions.revoke.error")
                ?: toManagementErrorMessage(i18n, list.error, "user.sessions.load.error"),
        onRevoke = { run(it) },
        onRevokeOthers = { run(null) },
        revokingSessionId = if (queue.isRunning) queue.current else null,
        isRevokingOthers = queue.isRunning && queue.current == null,
        title = title,
        cardLayout = cardLayout,
        content = content,
    )
}

/**
 * Revokes run one at a time in call order; a repeat of the running or a waiting one is dropped. A `null` target is
 * every session but the current one.
 */
internal class SessionRevokeQueue {
    var isRunning by mutableStateOf(false)
        private set
    var current by mutableStateOf<String?>(null)
        private set
    private val waiting = ArrayDeque<String?>()

    /** Adds a revoke and returns `true` when it should start now; it waits instead while another runs. */
    fun add(target: String?): Boolean {
        if ((isRunning && current == target) || target in waiting) return false
        if (isRunning) {
            waiting.addLast(target)
            return false
        }
        current = target
        isRunning = true
        return true
    }

    /** Ends the revoke in flight and returns `true` when the next one, now [current], should start. */
    fun finish(): Boolean {
        if (waiting.isEmpty()) {
            isRunning = false
            current = null
            return false
        }
        current = waiting.removeFirst()
        return true
    }
}
