// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.thunderid.android.R
import dev.thunderid.android.api.management.AdminCredentialReset
import dev.thunderid.android.api.management.ManagedUser
import dev.thunderid.compose.LocalThunderID

/** The user type to read while verification or credential reset needs its schema. */
internal fun detailsUserTypeHandle(
    user: ManagedUser?,
    attributeVerification: Boolean,
    credentialReset: Boolean,
): String? = user?.takeIf { credentialReset || (attributeVerification && it.verifiedAttributes != null) }?.type

/**
 * What the user details offer for the credential reset: the [credentials] shown, whether the reset is [isHeld]
 * for the account's status, and the [send] action, `null` while held or [isBlocked].
 */
internal data class CredentialResetOffer(
    val credentials: List<String>,
    val isHeld: Boolean,
    val send: ((String) -> Unit)?,
)

/** Offers [resettableCredentials] only for a writable [user] with [onSend] set, and sends only an offered name. */
internal fun credentialResetOffer(
    user: ManagedUser?,
    resettableCredentials: List<String>,
    onSend: ((String) -> Unit)?,
    isBlocked: Boolean,
): CredentialResetOffer {
    val credentials = if (user != null && user.isReadOnly != true && onSend != null) resettableCredentials else emptyList()
    val isHeld = AdminCredentialReset.isHeld(user?.status?.value)
    val send =
        onSend
            .takeUnless { credentials.isEmpty() || isHeld || isBlocked }
            ?.let { action -> { name: String -> if (name in credentials) action(name) } }
    return CredentialResetOffer(credentials, isHeld, send)
}

/** The reset flow handle to send a link through, or `null` when the action is off or the server sets none. */
internal fun adminCredentialResetFlowHandle(
    enabled: Boolean,
    handle: String?,
): String? = handle?.takeIf { enabled && it.isNotEmpty() }

/**
 * The Credentials panel of the user details: one row per credential a reset link can be sent for. Each send
 * asks for confirmation first, since the current value stops working once the link is sent. Tagged
 * `<block>-credentials`, `<block>-credential-reset-<name>` and `<block>-credentials-held`.
 */
@Composable
internal fun UserCredentialResetPanel(
    block: String,
    userId: String,
    userName: String,
    credentials: List<String>,
    isHeld: Boolean,
    isSending: Boolean,
    isBusy: Boolean,
    onSend: (String) -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    var sendingName by remember(userId) { mutableStateOf<String?>(null) }
    AdminPanel(
        title = i18n.resolve("admin.users.details.credentials"),
        modifier = Modifier.testTag(adminTag(block, "credentials")),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            credentials.forEachIndexed { index, name ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                UserCredentialResetRow(
                    block = block,
                    userId = userId,
                    name = name,
                    confirmText =
                        i18n.translate(
                            "admin.users.details.credentials.reset_confirm",
                            "name" to userName,
                            "credential" to name,
                        ),
                    isSending = isSending && sendingName == name,
                    heldReason = if (isHeld) i18n.resolve("admin.users.details.credentials.held") else null,
                    enabled = !isHeld && !isSending && !isBusy,
                    onConfirm = {
                        sendingName = name
                        onSend(name)
                    },
                )
            }
            if (isHeld) {
                Text(
                    i18n.resolve("admin.users.details.credentials.held"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(adminTag(block, "credentials", "held")),
                )
            }
        }
    }
}

/** A credential with the action that sends the user a reset link for it, drawn like the Verify action. */
@Composable
private fun UserCredentialResetRow(
    block: String,
    userId: String,
    name: String,
    confirmText: String,
    isSending: Boolean,
    heldReason: String?,
    enabled: Boolean,
    onConfirm: () -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    var isConfirming by remember(userId, name) { mutableStateOf(false) }
    val label = i18n.resolve("admin.users.details.credentials.reset")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(
            onClick = { isConfirming = true },
            enabled = enabled,
            contentPadding = PaddingValues(start = 8.dp),
            modifier =
                Modifier
                    .testTag(adminTag(block, "credential-reset", name))
                    .semantics {
                        contentDescription = "$label $name"
                        heldReason?.let { stateDescription = it }
                    },
        ) {
            if (isSending) {
                CircularProgressIndicator(Modifier.size(16.dp).clearAndSetSemantics {}, strokeWidth = 2.dp)
            } else {
                Icon(painterResource(R.drawable.ic_send), contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(label, modifier = Modifier.clearAndSetSemantics {})
        }
    }
    if (isConfirming) {
        AdminConfirmDialog(
            block = block,
            action = "credential-reset-$name",
            text = confirmText,
            onConfirm = {
                isConfirming = false
                if (enabled) onConfirm()
            },
            onDismiss = { isConfirming = false },
        )
    }
}
