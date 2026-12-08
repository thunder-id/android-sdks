// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.playground

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thunderid.android.api.account.ManagedSession
import dev.thunderid.android.api.account.ManagedSessionParticipant
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.account.ActiveSessions
import dev.thunderid.compose.components.account.ActiveSessionsState
import dev.thunderid.compose.components.account.BaseActiveSessions

/** Sample sessions for the sample stories. */
private object SessionSamples {
    private fun app(
        id: String,
        name: String,
    ) = ManagedSessionParticipant(appId = id, appName = name, firstJoinedAt = "2026-12-01T08:00:00Z", lastActiveAt = "2026-12-08T09:30:00Z")

    val sessions =
        listOf(
            ManagedSession(
                id = "sess-laptop",
                subjectId = "usr-liam",
                type = "SSO",
                createdAt = "2026-12-01T08:00:00Z",
                authenticatedAt = "2026-12-01T08:00:00Z",
                lastActiveAt = "2026-12-08T09:30:00Z",
                participants = listOf(app("app-console", "Console"), app("app-myaccount", "My Account")),
                lastActiveIp = "203.0.113.7",
                userAgent =
                    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/129.0.0.0 Safari/537.36",
            ),
            ManagedSession(
                id = "sess-phone",
                subjectId = "usr-liam",
                type = "SSO",
                createdAt = "2026-12-07T18:00:00Z",
                authenticatedAt = "2026-12-07T18:00:00Z",
                lastActiveAt = "2026-12-08T10:15:00Z",
                participants = listOf(app("app-quickstart", "Quickstart")),
                isCurrent = true,
                creationIp = "198.51.100.1",
                userAgent = "ThunderID-Android/1.19.0 (Android 14; Google Pixel 8)",
            ),
        )
}

private val SESSION_STORIES =
    listOf(
        Story("sample", "Sample", emptyMap()),
        Story("empty", "Empty", emptyMap()),
        Story("error", "Error", emptyMap()),
        Story("live", "Signed-in user", emptyMap()),
        Story("custom", "Custom rendering", emptyMap()),
    )

/** Stories for the signed-in user's own sessions. */
val SessionSpecs: List<ComponentSpec> =
    listOf(
        ComponentSpec(
            id = "activeSessions",
            group = "User",
            name = "ActiveSessions",
            controls = listOf(Control.Bool("cardLayout")),
            defaults = mapOf("cardLayout" to true),
            stories = SESSION_STORIES,
            code = { story, props ->
                val card = if (props.flag("cardLayout")) "" else "cardLayout = false"
                if (story != "custom") {
                    "ActiveSessions($card)"
                } else {
                    """
                    |ActiveSessions($card) { sessions ->
                    |    Column {
                    |        sessions.sessions.forEach { session -> Text(session.userAgent.orEmpty()) }
                    |    }
                    |}
                    """.trimMargin()
                }
            },
        ),
    )

@Composable
fun SessionStoryPreview(
    storyId: String,
    props: Map<String, Any>,
    onTap: () -> Unit,
) {
    val modifier = Modifier.fillMaxWidth()
    val cardLayout = props.flag("cardLayout")
    if (storyId == "live") {
        if (!LocalThunderID.current.isSignedIn) {
            Text("Sign in to show the signed-in user's own sessions.", fontSize = 12.5.sp, color = Pg.TextMuted)
        } else {
            ActiveSessions(modifier = modifier, cardLayout = cardLayout)
        }
        return
    }
    val event = { name: String, detail: String ->
        EventLog.info(name, detail, source = "explorer")
        onTap()
    }
    val sessions = if (storyId == "empty") emptyList() else SessionSamples.sessions
    BaseActiveSessions(
        sessions = sessions,
        modifier = modifier,
        error = if (storyId == "error") "An error occurred while loading your sessions. Please try again." else null,
        onRevoke = { event("sessions:revoke", it) },
        onRevokeOthers = { event("sessions:revokeOthers", "") },
        cardLayout = cardLayout,
        content = if (storyId == "custom") ({ CustomActiveSessions(it) }) else null,
    )
}

/** A custom render: each session as one line with its own revoke action, which asks before it runs. */
@Composable
private fun CustomActiveSessions(state: ActiveSessionsState) {
    var confirming by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.sessions.forEach { session ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (session.isCurrent == true) "${session.id} (this phone)" else session.id,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (session.isCurrent != true && state.onRevoke != null) {
                    TextButton(onClick = { confirming = session.id }) { Text("Sign out", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    confirming?.let { id ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            text = { Text("Sign out $id?") },
            confirmButton = {
                TextButton(onClick = {
                    confirming = null
                    state.onRevoke?.invoke(id)
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirming = null }) { Text("Cancel") } },
        )
    }
}
