// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.thunderid.android.R
import dev.thunderid.android.api.account.PASSKEY_NAME_MAX_LENGTH
import dev.thunderid.android.api.account.Passkey
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.management.AdminErrorBanner
import dev.thunderid.compose.components.management.adminTag

internal const val PASSKEYS = "passkeys"

/** The benefits listed when the user starts adding a passkey. */
internal val PASSKEY_BENEFIT_KEYS: List<String> =
    listOf("user.passkeys.add.intro.no_password", "user.passkeys.add.intro.phishing")

/** The step the add-a-passkey panel shows. */
internal enum class PasskeyAddStep {
    /** What a passkey is, with Cancel and Continue. */
    INTRO,

    /** The device is creating the passkey. */
    WAITING,

    /** The device created the passkey, and it waits for a name. */
    NAME,
}

/** The add panel's step: naming once the device created the passkey, waiting while it creates one. */
internal fun passkeyAddStep(
    isAdding: Boolean,
    isNaming: Boolean,
    isSaving: Boolean,
): PasskeyAddStep =
    when {
        isNaming || isSaving -> PasskeyAddStep.NAME
        isAdding -> PasskeyAddStep.WAITING
        else -> PasskeyAddStep.INTRO
    }

/** The name to show for [passkey]: its own, or [unnamed] when it has none. */
internal fun passkeyDisplayName(
    passkey: Passkey,
    unnamed: String,
): String = passkey.name?.takeIf { it.isNotBlank() } ?: unnamed

internal enum class PasskeysNoticeKind { SUCCESS, WARNING, INFO }

/** Wraps [content] in a bordered card when [cardLayout] is set. */
@Composable
internal fun PasskeysFrame(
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

/** A translated message that is not an error, announced to assistive technology when it appears. */
@Composable
internal fun PasskeysNotice(
    message: String,
    kind: PasskeysNoticeKind,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    val (container, onContainer) =
        when (kind) {
            PasskeysNoticeKind.SUCCESS -> colors.primaryContainer to colors.onPrimaryContainer
            PasskeysNoticeKind.WARNING -> colors.tertiaryContainer to colors.onTertiaryContainer
            PasskeysNoticeKind.INFO -> colors.secondaryContainer to colors.onSecondaryContainer
        }
    Surface(
        color = container,
        contentColor = onContainer,
        shape = RoundedCornerShape(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag(adminTag(PASSKEYS, tag))
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
    }
}

/**
 * One passkey: its name and, when [onRemove] is set, a remove button. Confirming opens in the row, with a warning
 * when [isLast] is set; only its remove button calls [onConfirm].
 */
@Composable
internal fun PasskeyRow(
    passkey: Passkey,
    displayName: String,
    isLast: Boolean,
    isConfirming: Boolean,
    isRemoving: Boolean,
    removeEnabled: Boolean,
    onRemove: (() -> Unit)?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = Modifier.fillMaxWidth().testTag(adminTag(PASSKEYS, "passkey", passkey.id))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_key_round),
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (onRemove != null && !isConfirming) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (isRemoving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(
                            onClick = onRemove,
                            enabled = removeEnabled,
                            modifier = Modifier.testTag(adminTag(PASSKEYS, "passkey", passkey.id, "remove")),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_trash),
                                contentDescription = i18n.resolve("user.passkeys.remove"),
                                tint = if (removeEnabled) MaterialTheme.colorScheme.error else muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        if (isConfirming) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, bottom = 12.dp)
                        .testTag(adminTag(PASSKEYS, "passkey", passkey.id, "confirm")),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    i18n.resolve("user.passkeys.remove.confirm.description").replace("{name}", displayName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
                if (isLast) {
                    PasskeysNotice(i18n.resolve("user.passkeys.remove.confirm.last"), PasskeysNoticeKind.WARNING, "last-warning")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag(adminTag(PASSKEYS, "passkey", passkey.id, "cancel")),
                    ) { Text(i18n.resolve("user.passkeys.cancel")) }
                    OutlinedButton(
                        onClick = onConfirm,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag(adminTag(PASSKEYS, "passkey", passkey.id, "confirm-remove")),
                    ) { Text(i18n.resolve("user.passkeys.remove")) }
                }
            }
        }
    }
}

/** The "Add a passkey" button that opens the add panel. */
@Composable
internal fun PasskeyAddButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag(adminTag(PASSKEYS, "add")),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(LocalThunderID.current.i18n.resolve("user.passkeys.add"))
    }
}

/** The add-a-passkey panel, showing [step]. [error] shows inside it while it is open. */
@Composable
internal fun PasskeyAddPanel(
    step: PasskeyAddStep,
    name: String,
    onNameChange: (String) -> Unit,
    error: String?,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag(adminTag(PASSKEYS, "panel")),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (step) {
                PasskeyAddStep.INTRO -> PasskeyAddIntro(error, onCancel, onContinue)
                PasskeyAddStep.WAITING -> PasskeyAddWaiting()
                PasskeyAddStep.NAME -> PasskeyAddName(name, onNameChange, error, isSaving, onSkip, onSave)
            }
        }
    }
}

@Composable
private fun PasskeyAddIntro(
    error: String?,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.size(40.dp).background(colors.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_key_round),
            contentDescription = null,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(22.dp),
        )
    }
    PanelHeading(i18n.resolve("user.passkeys.add"))
    PanelText(i18n.resolve("user.passkeys.add.intro.description"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PASSKEY_BENEFIT_KEYS.forEach { key ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CheckMark(colors.primary, Color.Transparent)
                Text(i18n.resolve(key), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
        }
    }
    error?.let { AdminErrorBanner(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.testTag(adminTag(PASSKEYS, "cancel"))) {
            Text(i18n.resolve("user.passkeys.cancel"))
        }
        Button(onClick = onContinue, modifier = Modifier.testTag(adminTag(PASSKEYS, "continue"))) {
            Text(i18n.resolve("user.passkeys.add.continue"))
        }
    }
}

@Composable
private fun PasskeyAddWaiting() {
    val i18n = LocalThunderID.current.i18n
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag(adminTag(PASSKEYS, "waiting"))
                .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
        PanelHeading(i18n.resolve("user.passkeys.add.waiting.heading"))
        PanelText(i18n.resolve("user.passkeys.add.waiting.description"))
    }
}

@Composable
private fun PasskeyAddName(
    name: String,
    onNameChange: (String) -> Unit,
    error: String?,
    isSaving: Boolean,
    onSkip: () -> Unit,
    onSave: () -> Unit,
) {
    val i18n = LocalThunderID.current.i18n
    val focus = remember { FocusRequester() }
    // The device has just created the passkey, so the name field takes focus.
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckMark(MaterialTheme.colorScheme.onPrimary, MaterialTheme.colorScheme.primary)
        PanelHeading(i18n.resolve("user.passkeys.add.created.heading"))
    }
    PanelText(i18n.resolve("user.passkeys.add.created.description"))
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        enabled = !isSaving,
        singleLine = true,
        label = { Text(i18n.resolve("user.passkeys.add.name.label")) },
        placeholder = { Text(i18n.resolve("user.passkeys.add.name.placeholder")) },
        supportingText = { Text("${name.length}/$PASSKEY_NAME_MAX_LENGTH") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSave() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(adminTag(PASSKEYS, "name")),
    )
    error?.let { AdminErrorBanner(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSkip, enabled = !isSaving, modifier = Modifier.testTag(adminTag(PASSKEYS, "skip"))) {
            Text(i18n.resolve("user.passkeys.add.skip"))
        }
        Button(
            onClick = onSave,
            enabled = !isSaving && name.isNotBlank(),
            modifier = Modifier.testTag(adminTag(PASSKEYS, "save")),
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(i18n.resolve("user.passkeys.add.save"))
        }
    }
}

@Composable
private fun CheckMark(
    tint: Color,
    background: Color,
) {
    Box(
        modifier = Modifier.size(20.dp).background(background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun PanelHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun PanelText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
