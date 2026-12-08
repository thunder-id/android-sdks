// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import dev.thunderid.android.R
import dev.thunderid.android.api.account.ManagedSession
import dev.thunderid.android.api.account.ManagedSessionParticipant
import dev.thunderid.android.api.account.describeUserAgent
import dev.thunderid.android.api.account.getSessionDeviceName
import dev.thunderid.android.api.account.getSessionIp
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.management.AdminDetailItem
import dev.thunderid.compose.components.management.AdminDetailList
import dev.thunderid.compose.components.management.AdminMuted
import dev.thunderid.compose.components.management.adminTag
import dev.thunderid.compose.components.management.formatTemplate
import dev.thunderid.compose.i18n.ThunderIDI18n
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale

internal const val ACTIVE_SESSIONS = "active-sessions"

/** Translates a `user.sessions.*` key for the session helpers, substituting each `{name}` placeholder. */
internal fun ThunderIDI18n.sessionTranslator(): (String, Map<String, String>) -> String =
    { key, params -> formatTemplate(resolve(key), params) }

/** Whether [os], as `describeUserAgent` names it, is a phone or tablet operating system. */
internal fun isMobileOs(os: String?): Boolean = os == "Android" || os == "iOS"

/** The name to show for a session's application: its name, or its ID when it has none. */
internal fun sessionAppLabel(participant: ManagedSessionParticipant): String =
    participant.appName?.takeIf { it.isNotBlank() } ?: participant.appId

/** The application's logo URL, only when it uses HTTPS. Any other URL from the server is not loaded. */
internal fun sessionAppLogoUrl(participant: ManagedSessionParticipant): String? =
    participant.appLogoUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

/** Up to two initials for an application without a logo. */
internal fun sessionAppInitials(label: String): String =
    label
        .split(' ', '-', '_')
        .filter { it.isNotEmpty() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }

/**
 * A server timestamp as a localized date and time in [zone], such as "Dec 8, 2026, 10:15 AM" for `en-US`. The
 * value is shown as it is when it cannot be read.
 */
internal fun formatSessionDateTime(
    value: String,
    locale: String,
    zone: ZoneId = ZoneId.systemDefault(),
): String =
    try {
        OffsetDateTime
            .parse(value)
            .atZoneSameInstant(zone)
            .format(
                DateTimeFormatter
                    .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(Locale.forLanguageTag(locale.replace('_', '-'))),
            )
    } catch (e: DateTimeParseException) {
        value
    }

/** The rows an opened session shows: its IP address, and when it signed in and was last active. */
internal fun activeSessionDetails(
    i18n: ThunderIDI18n,
    session: ManagedSession,
): List<AdminDetailItem> {
    val locale = i18n.activeLocale
    return listOf(
        AdminDetailItem(i18n.resolve("user.sessions.ip"), getSessionIp(session) ?: i18n.resolve("user.sessions.unknown")),
        AdminDetailItem(i18n.resolve("user.sessions.signed_in"), formatSessionDateTime(session.authenticatedAt, locale)),
        AdminDetailItem(i18n.resolve("user.sessions.last_active"), formatSessionDateTime(session.lastActiveAt, locale)),
    )
}

/**
 * One session of [BaseActiveSessions]: a row naming its device, which opens to show its details, its applications
 * and, when [onRevoke] is set, the revoke action.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveSessionRow(
    session: ManagedSession,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRevoke: (() -> Unit)?,
    isRevoking: Boolean,
    busy: Boolean,
) {
    val i18n = LocalThunderID.current.i18n
    val userAgent = describeUserAgent(session.userAgent)
    val device = getSessionDeviceName(session, i18n.sessionTranslator())
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = Modifier.fillMaxWidth().testTag(adminTag(ACTIVE_SESSIONS, "session", session.id))) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics {
                        if (expanded) {
                            collapse {
                                onToggle()
                                true
                            }
                        } else {
                            expand {
                                onToggle()
                                true
                            }
                        }
                    }.testTag(adminTag(ACTIVE_SESSIONS, "session", session.id, "toggle"))
                    .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(if (isMobileOs(userAgent.os)) R.drawable.ic_device_mobile else R.drawable.ic_device_desktop),
                contentDescription = userAgent.os,
                tint = muted,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    device,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (session.isCurrent == true) {
                    Text(
                        i18n.resolve("user.sessions.current"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, "session", session.id, "current")),
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(20.dp).rotate(if (expanded) 270f else 90f),
            )
        }
        if (expanded) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp, bottom = 12.dp)
                        .testTag(adminTag(ACTIVE_SESSIONS, "session", session.id, "details")),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AdminDetailList(activeSessionDetails(i18n, session))
                val label = i18n.resolve("user.sessions.applications")
                Text(label, style = MaterialTheme.typography.bodyMedium, color = muted)
                val participants = session.participants
                if (participants.isEmpty()) {
                    AdminMuted(i18n.resolve("user.sessions.unknown"))
                } else {
                    FlowRow(
                        modifier = Modifier.semantics { contentDescription = label },
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        participants.forEach { SessionAppChip(it) }
                    }
                }
                if (onRevoke != null) {
                    OutlinedButton(
                        onClick = onRevoke,
                        enabled = !busy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, "session", session.id, "revoke")),
                    ) {
                        if (isRevoking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(i18n.resolve("user.sessions.revoke_session"))
                    }
                }
            }
        }
    }
}

/** One application of a session: its logo, or its initials, and its name as plain text. */
@Composable
private fun SessionAppChip(participant: ManagedSessionParticipant) {
    val label = sessionAppLabel(participant)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SessionAppIcon(participant, label, 20.dp)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SessionAppIcon(
    participant: ManagedSessionParticipant,
    label: String,
    size: Dp,
) {
    val logoUrl = sessionAppLogoUrl(participant)
    if (logoUrl == null) {
        SessionAppInitials(label, size)
        return
    }
    // The initials stand in while the logo loads, and stay if it cannot be loaded.
    SubcomposeAsyncImage(
        model = logoUrl,
        contentDescription = null,
        modifier = Modifier.size(size).clip(RoundedCornerShape(4.dp)),
        loading = { SessionAppInitials(label, size) },
        error = { SessionAppInitials(label, size) },
    )
}

@Composable
private fun SessionAppInitials(
    label: String,
    size: Dp,
) {
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            sessionAppInitials(label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/**
 * Asks the user to confirm a revoke with [text]. Only the revoke button calls [onConfirm]; cancel and a dismissal
 * call [onDismiss]. The buttons are tagged `<action>-confirm` and `<action>-cancel` under the component's tag.
 */
@Composable
internal fun ActiveSessionsConfirmDialog(
    action: String,
    text: String,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = enabled,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, action, "confirm")),
            ) { Text(i18n.resolve("user.sessions.revoke")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(adminTag(ACTIVE_SESSIONS, action, "cancel")),
            ) { Text(i18n.resolve("user.sessions.cancel")) }
        },
    )
}
