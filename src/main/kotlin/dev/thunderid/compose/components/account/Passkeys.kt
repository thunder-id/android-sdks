// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.thunderid.android.api.account.PASSKEY_NAME_MAX_LENGTH
import dev.thunderid.android.api.account.Passkey
import dev.thunderid.android.api.account.isPasskeyCreationSupported
import dev.thunderid.android.api.account.passkeyNameOf
import dev.thunderid.android.api.account.resolvePasskeyErrorKey
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.management.AdminErrorBanner
import dev.thunderid.compose.components.management.AdminLoading
import dev.thunderid.compose.components.management.AdminMuted
import dev.thunderid.compose.components.management.AdminSection
import dev.thunderid.compose.components.management.adminTag
import dev.thunderid.compose.management.PendingMePasskey
import dev.thunderid.compose.management.SaveMePasskeyInput
import dev.thunderid.compose.management.rememberCreateMePasskey
import dev.thunderid.compose.management.rememberDeleteMePasskey
import dev.thunderid.compose.management.rememberGetMePasskeys
import dev.thunderid.compose.management.rememberSaveMePasskey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a success message, or an error from adding or removing a passkey, stays before it clears. */
private const val MESSAGE_TIMEOUT_MS = 5000L

/**
 * What [BasePasskeys] hands its `content` lambda, so the passkeys can be shown with any UI.
 *
 * @property passkeys The passkeys to list.
 * @property error A translated message, such as a failed load, add or remove, or `null` when there is nothing to
 *   report.
 * @property success A translated message once an add or remove succeeds, or `null`.
 * @property isAdding Whether the device is creating a passkey.
 * @property isNaming Whether the device has created a passkey that is waiting for [onSave].
 * @property isSaving Whether the created passkey is being saved.
 * @property removingPasskeyId The passkey whose removal is in flight.
 * @property isSupported Whether this device can create passkeys.
 * @property nameMaxLength The longest name the server accepts, for a custom name field.
 * @property getDisplayName The name to show for a passkey: its own, or a translated "Passkey" when it has none.
 * @property onAdd Asks the device to create a passkey. `null` when adding is not offered or not supported.
 * @property onSave Saves the passkey the device created. The name is trimmed, and an empty one saves the passkey
 *   without a name.
 * @property onRemove Removes a passkey by its ID. `null` when removing is not offered. It does not ask for
 *   confirmation, so a custom render must.
 */
data class PasskeysState(
    val passkeys: List<Passkey>,
    val isLoading: Boolean,
    val error: String?,
    val success: String?,
    val isAdding: Boolean,
    val isNaming: Boolean,
    val isSaving: Boolean,
    val removingPasskeyId: String?,
    val isSupported: Boolean,
    val nameMaxLength: Int,
    val getDisplayName: (Passkey) -> String,
    val onAdd: (() -> Unit)?,
    val onSave: ((String) -> Unit)?,
    val onRemove: ((String) -> Unit)?,
)

/**
 * The signed-in user's passkeys, rendered from the data it is given. Adding one walks through a panel in the card:
 * an introduction, a wait while the device creates the passkey, and a step to name it. Removing one asks for
 * confirmation in the passkey's row, with a warning when it is the last one. It makes no requests: it reports an
 * add through [onAdd] and [onSave], and a confirmed remove through [onRemove]. [Passkeys] loads the data and runs
 * the actions for you.
 *
 * @param error A translated message to show, such as a failed load, add or remove. It shows in the add panel while
 *   that is open, and above the list otherwise.
 * @param success A translated message to show once an add or remove succeeds. A new message closes the add panel.
 * @param isAdding Whether the device is creating a passkey.
 * @param isNaming Whether the device has created a passkey that is waiting for a name.
 * @param isSaving Whether the created passkey is being saved.
 * @param removingPasskeyId The passkey whose removal is in flight.
 * @param isSupported Whether this device can create passkeys. When `false`, adding is replaced by an explanation.
 * @param onAdd Called once the user continues past the introduction, to have the device create a passkey. The add
 *   button shows only when this is set.
 * @param onSave Called with the name the user typed, or an empty string when they skip naming, to save the passkey
 *   the device created.
 * @param onRemove Called with a passkey's ID once the user confirms removing it. The remove buttons show only when
 *   this is set.
 * @param title Replaces the "Passkeys" heading. Pass an empty string to omit it.
 * @param description Replaces the description under the heading. Pass an empty string to omit it.
 * @param cardLayout Wraps the passkeys in a bordered card.
 * @param content Renders custom UI in place of the built-in card, from the passkeys, the loading, error and success
 *   state, and the add, save and remove actions.
 */
@Composable
fun BasePasskeys(
    passkeys: List<Passkey>,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    error: String? = null,
    success: String? = null,
    isAdding: Boolean = false,
    isNaming: Boolean = false,
    isSaving: Boolean = false,
    removingPasskeyId: String? = null,
    isSupported: Boolean = true,
    onAdd: (() -> Unit)? = null,
    onSave: ((String) -> Unit)? = null,
    onRemove: ((String) -> Unit)? = null,
    title: String? = null,
    description: String? = null,
    cardLayout: Boolean = true,
    content: (@Composable (PasskeysState) -> Unit)? = null,
) {
    val i18n = LocalThunderID.current.i18n
    val getDisplayName = { passkey: Passkey -> passkeyDisplayName(passkey, i18n.resolve("user.passkeys.unnamed")) }
    if (content != null) {
        Box(modifier = modifier) {
            content(
                PasskeysState(
                    passkeys = passkeys,
                    isLoading = isLoading,
                    error = error,
                    success = success,
                    isAdding = isAdding,
                    isNaming = isNaming,
                    isSaving = isSaving,
                    removingPasskeyId = removingPasskeyId,
                    isSupported = isSupported,
                    nameMaxLength = PASSKEY_NAME_MAX_LENGTH,
                    getDisplayName = getDisplayName,
                    onAdd = onAdd.takeIf { isSupported },
                    onSave = onSave,
                    onRemove = onRemove,
                ),
            )
        }
        return
    }
    var addOpen by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var confirmingId by remember { mutableStateOf<String?>(null) }
    // A new success message means the add or remove finished, so the add panel closes.
    LaunchedEffect(success) {
        if (success != null) {
            addOpen = false
            name = ""
        }
    }
    // The add panel stays open while the device or the server is working, so the flow can't be lost.
    val addPanelOpen = addOpen || isAdding || isNaming || isSaving
    val busy = isAdding || isNaming || isSaving || removingPasskeyId != null
    PasskeysFrame(cardLayout, modifier) {
        AdminSection(
            block = PASSKEYS,
            title = title ?: i18n.resolve("user.passkeys.heading"),
            description = description ?: i18n.resolve("user.passkeys.description"),
        ) {
            if (!addPanelOpen) error?.let { AdminErrorBanner(it) }
            success?.let { PasskeysNotice(it, PasskeysNoticeKind.SUCCESS, "success") }
            when {
                passkeys.isEmpty() && isLoading -> {
                    AdminLoading()
                }

                passkeys.isEmpty() -> {
                    Box(modifier = Modifier.testTag(adminTag(PASSKEYS, "empty"))) {
                        AdminMuted(i18n.resolve("user.passkeys.empty"))
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxWidth().testTag(adminTag(PASSKEYS, "list"))) {
                        passkeys.forEachIndexed { index, passkey ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            PasskeyRow(
                                passkey = passkey,
                                displayName = getDisplayName(passkey),
                                isLast = passkeys.size == 1,
                                isConfirming = confirmingId == passkey.id,
                                isRemoving = removingPasskeyId == passkey.id,
                                removeEnabled = !busy && !addPanelOpen && confirmingId == null,
                                onRemove = onRemove?.let { { confirmingId = passkey.id } },
                                onConfirm = {
                                    confirmingId = null
                                    onRemove?.invoke(passkey.id)
                                },
                                onCancel = { confirmingId = null },
                            )
                        }
                    }
                }
            }
            if (onAdd != null) {
                when {
                    !isSupported -> {
                        PasskeysNotice(i18n.resolve("user.passkeys.error.unsupported"), PasskeysNoticeKind.INFO, "unsupported")
                    }

                    addPanelOpen -> {
                        PasskeyAddPanel(
                            step = passkeyAddStep(isAdding = isAdding, isNaming = isNaming, isSaving = isSaving),
                            name = name,
                            onNameChange = { name = it.take(PASSKEY_NAME_MAX_LENGTH) },
                            error = error,
                            isSaving = isSaving,
                            onCancel = { addOpen = false },
                            onContinue = onAdd,
                            onSkip = { onSave?.invoke("") },
                            onSave = { if (name.isNotBlank()) onSave?.invoke(name) },
                        )
                    }

                    else -> {
                        PasskeyAddButton(enabled = !busy && confirmingId == null, onClick = { addOpen = true })
                    }
                }
            }
        }
    }
    // A passkey that leaves the list can't be removed, so its confirmation closes.
    LaunchedEffect(confirmingId, passkeys) {
        if (confirmingId != null && passkeys.none { it.id == confirmingId }) confirmingId = null
    }
}

/**
 * The signed-in user's passkeys through `/users/me/passkeys`. The user can add a passkey, which the device creates
 * through Credential Manager and the user then names, and remove one after confirming. The list loads again after
 * each add or remove.
 *
 * Removing a passkey does not tell the user's passkey provider, as the JavaScript SDK does through the WebAuthn
 * Signal API: Credential Manager has no stable equivalent yet, so the passkey stays in the provider until the user
 * deletes it there.
 *
 * @param relyingPartyId The relying party ID to create passkeys for. When `null`, the server uses the passkey relying
 *   party ID of the application the token was issued to. The app must be associated with that domain through
 *   Digital Asset Links, or Credential Manager refuses to create the passkey.
 * @param title Replaces the "Passkeys" heading. Pass an empty string to omit it.
 * @param description Replaces the description under the heading. Pass an empty string to omit it.
 * @param cardLayout Wraps the passkeys in a bordered card. Set it to `false` to render them without one.
 * @param onAdd Called with the new passkey once it has been added.
 * @param onRemove Called with a passkey's ID once it has been removed.
 * @param content Renders custom UI in place of the built-in card. See [BasePasskeys].
 */
@Composable
fun Passkeys(
    modifier: Modifier = Modifier,
    relyingPartyId: String? = null,
    title: String? = null,
    description: String? = null,
    cardLayout: Boolean = true,
    onAdd: ((Passkey) -> Unit)? = null,
    onRemove: ((String) -> Unit)? = null,
    content: (@Composable (PasskeysState) -> Unit)? = null,
) {
    val thunderState = LocalThunderID.current
    val i18n = thunderState.i18n
    val scope = rememberCoroutineScope()
    val list = rememberGetMePasskeys()
    val create = rememberCreateMePasskey()
    val save = rememberSaveMePasskey()
    val remove = rememberDeleteMePasskey()
    // What the component holds belongs to the signed-in user, so it starts over when another user signs in.
    val userKey = thunderState.user?.sub
    var pending by remember(userKey) { mutableStateOf<PendingMePasskey?>(null) }
    var actionErrorKey by remember(userKey) { mutableStateOf<String?>(null) }
    var successKey by remember(userKey) { mutableStateOf<String?>(null) }
    var removingPasskeyId by remember(userKey) { mutableStateOf<String?>(null) }
    // Passkeys the server has removed. They leave the list at once, before it loads again, so the list never offers
    // to remove one twice or misses the warning for the last one, even when that load is slow or fails.
    var removedIds by remember(userKey) { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(successKey) {
        if (successKey != null) {
            delay(MESSAGE_TIMEOUT_MS)
            successKey = null
        }
    }
    LaunchedEffect(actionErrorKey) {
        if (actionErrorKey != null) {
            delay(MESSAGE_TIMEOUT_MS)
            actionErrorKey = null
        }
    }
    val handleAdd = handleAdd@{
        if (create.isLoading || pending != null) return@handleAdd
        actionErrorKey = null
        successKey = null
        scope.launch {
            try {
                pending = create.mutateThrowing(relyingPartyId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionErrorKey = resolvePasskeyErrorKey(e, "user.passkeys.error.add")
            }
        }
        Unit
    }
    val handleSave = handleSave@{ name: String ->
        val passkey = pending ?: return@handleSave
        if (save.isLoading) return@handleSave
        actionErrorKey = null
        scope.launch {
            try {
                val saved = save.mutateThrowing(SaveMePasskeyInput(passkey, passkeyNameOf(name)))
                pending = null
                successKey = "user.passkeys.add.success"
                onAdd?.invoke(saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The registration can't be finished once it fails, so drop it and show the error.
                pending = null
                actionErrorKey = resolvePasskeyErrorKey(e, "user.passkeys.error.add")
            }
        }
        Unit
    }
    val handleRemove = handleRemove@{ passkeyId: String ->
        if (removingPasskeyId != null) return@handleRemove
        actionErrorKey = null
        successKey = null
        removingPasskeyId = passkeyId
        scope.launch {
            try {
                remove.mutateThrowing(passkeyId)
                removedIds = removedIds + passkeyId
                successKey = "user.passkeys.remove.success"
                onRemove?.invoke(passkeyId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionErrorKey = resolvePasskeyErrorKey(e, "user.passkeys.error.remove")
            } finally {
                removingPasskeyId = null
            }
        }
        Unit
    }
    val errorKey = actionErrorKey ?: list.error?.let { resolvePasskeyErrorKey(it, "user.passkeys.error.load") }
    BasePasskeys(
        passkeys = withoutRemoved(list.data?.passkeys.orEmpty(), removedIds),
        modifier = modifier,
        isLoading = list.isLoading,
        error = errorKey?.let(i18n::resolve),
        success = successKey?.let(i18n::resolve),
        isAdding = create.isLoading,
        isNaming = pending != null && !save.isLoading,
        isSaving = save.isLoading,
        removingPasskeyId = removingPasskeyId,
        isSupported = isPasskeyCreationSupported(),
        onAdd = handleAdd,
        onSave = handleSave,
        onRemove = handleRemove,
        title = title,
        description = description,
        cardLayout = cardLayout,
        content = content,
    )
}

/** [passkeys] without the ones in [removedIds], which the server has already removed. */
internal fun withoutRemoved(
    passkeys: List<Passkey>,
    removedIds: Set<String>,
): List<Passkey> = if (removedIds.isEmpty()) passkeys else passkeys.filterNot { it.id in removedIds }
