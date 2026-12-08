// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.thunderid.android.api.management.AccountLifecycleAction
import dev.thunderid.android.api.management.AccountLifecycleSubjectKind
import dev.thunderid.android.api.management.AdminCredentialReset
import dev.thunderid.android.api.management.AdministrationFlowConfigKey
import dev.thunderid.android.api.management.AdministrationMode
import dev.thunderid.android.api.management.ManagedUser
import dev.thunderid.android.api.management.MembershipGroup
import dev.thunderid.android.api.management.PropertyDefinition
import dev.thunderid.android.api.management.UpdateManagedUserRequest
import dev.thunderid.android.api.management.UserAttributeVerificationResult
import dev.thunderid.android.api.management.UserQueryKeys
import dev.thunderid.android.api.management.resolveManagedIdentityName
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.management.ADMINISTRATION_FLOWS_QUERY_KEY
import dev.thunderid.compose.management.rememberAccountLifecycle
import dev.thunderid.compose.management.rememberDeleteUser
import dev.thunderid.compose.management.rememberGetUser
import dev.thunderid.compose.management.rememberGetUserGroups
import dev.thunderid.compose.management.rememberResourceQuery
import dev.thunderid.compose.management.rememberSendUserAttributeVerification
import dev.thunderid.compose.management.rememberSendUserCredentialReset
import dev.thunderid.compose.management.rememberUpdateUser
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Presents one user: its attributes and the groups it belongs to. Holds no data of its own.
 *
 * Delete and edit are shown only when [onDelete] and [onUpdate] are set, and never for a read-only user.
 * Delete asks for confirmation first. The user's access status is shown as a translated label. When the server
 * reports verified attributes, stored email and mobile fields show their verification status. With [onSendVerification],
 * an unverified email of a writable user offers a verification link. With [onSendCredentialReset], each name in
 * [resettableCredentials] offers a reset link in a Credentials panel; each send asks for confirmation first, and
 * the action is disabled while the account is suspended or expired.
 *
 * @param error A translated message to show.
 * @param hiddenAttributes Attributes never shown or edited.
 * @param onUpdate Receives every attribute of the user, with the edited text attributes replaced.
 * @param lifecycleActions The account lifecycle actions to offer (suspend, unsuspend, unlock), shown only with
 *   [onLifecycleAction]. They change only runtime state, so they apply to read-only users too.
 * @param onLifecycleAction Runs an account lifecycle action. Suspending and unsuspending ask for confirmation
 *   first, and a suspension takes an optional operator note.
 * @param sentVerification What the last sent verification link reported. Its masked destination is shown in a
 *   success message.
 * @param onSendVerification Sends the user a link to verify the given attribute.
 * @param resettableCredentials The credentials a reset link can be sent for, such as from
 *   [AdminCredentialReset.resettableCredentials]. Shown only with [onSendCredentialReset].
 * @param sentCredentialReset The credential the last reset link was sent for, shown in a success message.
 * @param onSendCredentialReset Sends the user a link to set a new value for the given credential.
 * @param userSchema The user's type schema. Without it, only server-recorded verified status is shown.
 * @param actions Controls rendered next to the user's name.
 * @param content Renders custom UI in place of the default view, from the user, their visible attributes and
 *   groups, their verification status, the credentials a reset link can be sent for, the loading and error state,
 *   and the allowed actions.
 */
@Composable
fun BaseUserDetails(
    user: ManagedUser?,
    modifier: Modifier = Modifier,
    groups: List<MembershipGroup> = emptyList(),
    error: String? = null,
    hiddenAttributes: List<String> = listOf("password"),
    isLoading: Boolean = false,
    isDeleting: Boolean = false,
    isUpdating: Boolean = false,
    onDelete: (() -> Unit)? = null,
    onUpdate: ((Map<String, Any?>) -> Unit)? = null,
    lifecycleActions: List<AccountLifecycleAction> = emptyList(),
    isRunningLifecycleAction: Boolean = false,
    onLifecycleAction: AccountLifecycleHandler? = null,
    isSendingVerification: Boolean = false,
    sentVerification: UserAttributeVerificationResult? = null,
    onSendVerification: ((String) -> Unit)? = null,
    userSchema: Map<String, PropertyDefinition>? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    resettableCredentials: List<String> = emptyList(),
    isSendingCredentialReset: Boolean = false,
    sentCredentialReset: String? = null,
    onSendCredentialReset: ((String) -> Unit)? = null,
    content: (@Composable (UserDetailsState) -> Unit)? = null,
) {
    val i18n = LocalThunderID.current.i18n
    // A save, send, lifecycle action or deletion in flight blocks the others.
    val isBusy = isUpdating || isSendingVerification || isSendingCredentialReset || isRunningLifecycleAction || isDeleting
    val reset = credentialResetOffer(user, resettableCredentials, onSendCredentialReset, isBlocked = isLoading || isBusy)
    var draft by remember(user?.id) { mutableStateOf<Map<String, String>?>(null) }
    var sendingAttribute by remember(user?.id) { mutableStateOf<String?>(null) }
    val verifiableAttributes = adminVerifiableAttributes(user, hiddenAttributes, userSchema)
    val sendableAttributes =
        if (onSendVerification != null) sendableVerificationAttributes(user, verifiableAttributes, userSchema) else emptyList()
    if (content != null) {
        val send = onSendVerification.takeUnless { sendableAttributes.isEmpty() || isLoading || isBusy }
        Box(modifier = modifier) {
            content(
                UserDetailsState(
                    user = user,
                    displayName = user?.let { resolveManagedIdentityName(it) }.orEmpty(),
                    attributes = visibleAttributes(user?.attributes, hiddenAttributes).toMap(),
                    groups = groups,
                    isLoading = isLoading,
                    error = error,
                    isDeleting = isDeleting,
                    isUpdating = isUpdating,
                    onDelete = onDelete.takeIf { user != null && user.isReadOnly != true },
                    onUpdate = onUpdate.takeIf { user != null && user.isReadOnly != true },
                    lifecycleActions = offeredLifecycleActions(lifecycleActions, onLifecycleAction, user != null),
                    isRunningLifecycleAction = isRunningLifecycleAction,
                    onLifecycleAction = onLifecycleAction.takeIf { user != null },
                    verifiableAttributes = verifiableAttributes,
                    verifiedAttributes = user?.verifiedAttributes,
                    onSendVerification = send?.let { action -> { name -> if (name in sendableAttributes) action(name) } },
                    isSendingVerification = isSendingVerification,
                    sentVerification = sentVerification,
                    sendableAttributes = sendableAttributes,
                    resettableCredentials = reset.credentials,
                    credentialResetHeld = reset.isHeld,
                    onSendCredentialReset = reset.send,
                    isSendingCredentialReset = isSendingCredentialReset,
                    sentCredentialReset = sentCredentialReset,
                ),
            )
        }
        return
    }

    if (user == null) {
        AdminSection(block = "user-details", modifier = modifier) {
            if (isLoading) AdminLoading() else AdminErrorBanner(error ?: i18n.resolve("admin.common.errors.not_found"))
        }
        return
    }

    val displayName = resolveManagedIdentityName(user)
    val attributes = visibleAttributes(user.attributes, hiddenAttributes)
    val editable = editableAttributes(attributes)
    val canChange = user.isReadOnly != true
    AdminSection(
        block = "user-details",
        modifier = modifier,
        title = displayName,
        description = i18n.translate("admin.users.details.subtitle", "type" to user.type),
        actions = {
            actions?.invoke(this)
            if (onLifecycleAction != null) {
                AdminAccountLifecycleButtons(
                    block = "user-details",
                    actions = lifecycleActions,
                    name = displayName,
                    onAction = onLifecycleAction,
                    isRunning = isRunningLifecycleAction,
                    collectsOperatorNote = true,
                )
            }
            if (onDelete != null && canChange) {
                AdminConfirmButton(
                    block = "user-details",
                    label = i18n.resolve("admin.users.details.delete.action"),
                    confirmText = i18n.translate("admin.users.details.delete.confirm", "name" to displayName),
                    onConfirm = onDelete,
                    isLoading = isDeleting,
                )
            }
        },
    ) {
        when {
            error != null -> {
                AdminErrorBanner(error)
            }

            sentVerification?.emailSent == false -> {
                AdminErrorBanner(i18n.resolve("admin.users.details.verification.error"))
            }

            sentVerification != null -> {
                AdminSuccessNotice(
                    verificationSentMessage(i18n, sentVerification),
                    Modifier.testTag(adminTag("user-details", "verification", "sent")),
                )
            }

            sentCredentialReset != null -> {
                AdminSuccessNotice(
                    i18n.translate("admin.users.details.credentials.sent", "credential" to sentCredentialReset),
                    Modifier.testTag(adminTag("user-details", "credential-reset", "sent")),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminMuted(user.ouHandle ?: user.ouId)
            AdminAccessStatus("user-details", user.status?.value)
        }
        AdminPanel(
            title = i18n.resolve("admin.users.details.attributes"),
            actions =
                if (onUpdate != null && canChange && draft == null && editable.isNotEmpty()) {
                    {
                        OutlinedButton(
                            onClick = { draft = editable },
                            enabled = !isBusy,
                            modifier = Modifier.testTag(adminTag("user-details", "edit")),
                        ) { Text(i18n.resolve("admin.users.details.edit.action")) }
                    }
                } else {
                    null
                },
        ) {
            val current = draft
            when {
                current != null -> {
                    current.forEach { (name, value) ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { draft = current + (name to it) },
                            label = { Text(name) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag(adminTag("user-details", "field", name)),
                        )
                    }
                    AdminFormActions(
                        block = "user-details",
                        submitLabel = i18n.resolve("admin.users.details.edit.save"),
                        canSubmit = !isBusy,
                        isSubmitting = isUpdating,
                        onCancel = { draft = null },
                        onSubmit = {
                            onUpdate?.invoke(user.attributes.orEmpty() + current)
                            draft = null
                        },
                    )
                }

                attributes.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        attributes.forEachIndexed { index, (name, value) ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (name in verifiableAttributes) {
                                UserAttributeVerificationRow(
                                    block = "user-details",
                                    name = name,
                                    value = stringifyAttribute(value),
                                    isVerified = user.verifiedAttributes?.get(name) != null,
                                    isSending = isSendingVerification && sendingAttribute == name,
                                    isUpdating = isLoading || isBusy,
                                    onSend =
                                        onSendVerification?.takeIf { name in sendableAttributes }?.let { send ->
                                            {
                                                sendingAttribute = name
                                                send(name)
                                            }
                                        },
                                )
                            } else {
                                AdminDetailList(
                                    listOf(AdminDetailItem(name, stringifyAttribute(value))),
                                    valueAlignment = TextAlign.End,
                                )
                            }
                        }
                    }
                }

                else -> {
                    AdminMuted(i18n.resolve("admin.users.details.no_attributes"))
                }
            }
        }
        AdminPanel(title = i18n.resolve("admin.users.details.groups")) {
            AdminChipList(
                label = i18n.resolve("admin.users.details.groups"),
                emptyText = i18n.resolve("admin.users.details.no_groups"),
                items = groups.map { AdminChip(it.id, it.name) },
            )
        }
        if (reset.credentials.isNotEmpty()) {
            UserCredentialResetPanel(
                block = "user-details",
                userId = user?.id.orEmpty(),
                userName = displayName,
                credentials = reset.credentials,
                isHeld = reset.isHeld,
                isSending = isSendingCredentialReset,
                isBusy = isLoading || isBusy,
                onSend = { reset.send?.invoke(it) },
            )
        }
    }
}

/** Whether to offer the Verify action: it is on and the server configures the flow to run. */
internal fun offersVerificationLink(
    enabled: Boolean,
    handle: String?,
): Boolean = enabled && !handle.isNullOrEmpty()

/**
 * Shows one user, loaded through the user management operations, with the groups it belongs to.
 *
 * @param deletable Shows a delete action, which asks for confirmation. Off by default.
 * @param editable Lets the user's text attributes be edited in place. Off by default.
 * @param lifecycleActions Lets the user be suspended, unsuspended and unlocked from this view. Each action runs
 *   through its administration flow and is offered only when the server configures that flow and the user's
 *   status allows it. Reading the configured flows needs a token that may read the server configuration, and
 *   happens only while this is on. Off by default.
 * @param attributeVerification Lets a verification link be sent to the user's unverified email from this view. It
 *   runs the administrator-initiated verification flow the server configures, and is offered only when it
 *   configures one (reading it needs a token that may read the server configuration). The user's type, whose
 *   schema tells which attributes can be verified, is read only while this or [credentialReset] is on. The user finishes from the link,
 *   and is read again afterwards. Off by default.
 * @param credentialReset Lets a link be sent to the user to set a new value for a text credential in their type,
 *   such as a password. It runs the administrator-initiated reset flow the server configures under
 *   `adminUserCredentialResetFlow`, and is offered only when it configures one (reading it needs a token that may
 *   read the server configuration). Sending needs a `baseUrl` and permission to update the user, and asks for
 *   confirmation first, since the current value stops working once the link is sent. Off by default.
 * @param administrationMode How the delete runs: [AdministrationMode.FLOW] runs the user deletion flow the server
 *   configures, which revokes the user's grants and ends their sessions before the record goes. Defaults to
 *   [AdministrationMode.NATIVE], which calls the API directly.
 * @param onDeleted Called once the user is deleted, for example to navigate away.
 * @param content Renders custom UI in place of the default view. See [BaseUserDetails].
 */
@Composable
fun UserDetails(
    userId: String,
    modifier: Modifier = Modifier,
    deletable: Boolean = false,
    editable: Boolean = false,
    lifecycleActions: Boolean = false,
    attributeVerification: Boolean = false,
    administrationMode: AdministrationMode = AdministrationMode.NATIVE,
    onDeleted: (() -> Unit)? = null,
    hiddenAttributes: List<String> = listOf("password"),
    actions: (@Composable RowScope.() -> Unit)? = null,
    credentialReset: Boolean = false,
    content: (@Composable (UserDetailsState) -> Unit)? = null,
) {
    val i18n = LocalThunderID.current.i18n
    val scope = rememberCoroutineScope()
    val user = rememberGetUser(userId)
    val groups = rememberGetUserGroups(userId, limit = 100)
    val deletion = rememberDeleteUser(administrationMode = administrationMode)
    val update = rememberUpdateUser()
    val verificationFlow =
        rememberResourceQuery(listOf(ADMINISTRATION_FLOWS_QUERY_KEY, "attribute-verification"), attributeVerification) {
            it.administration.resolveFlowHandles(listOf(AdministrationFlowConfigKey.ADMIN_ATTRIBUTE_VERIFICATION))[
                AdministrationFlowConfigKey.ADMIN_ATTRIBUTE_VERIFICATION,
            ]
        }
    val verificationHandle = verificationFlow.data
    val verification = key(userId, verificationHandle) { rememberSendUserAttributeVerification(verificationHandle) }
    val resetFlow =
        rememberResourceQuery(listOf(ADMINISTRATION_FLOWS_QUERY_KEY, "credential-reset"), credentialReset) {
            it.administration.resolveFlowHandles(listOf(AdministrationFlowConfigKey.ADMIN_USER_CREDENTIAL_RESET))[
                AdministrationFlowConfigKey.ADMIN_USER_CREDENTIAL_RESET,
            ]
        }
    val resetHandle = adminCredentialResetFlowHandle(credentialReset, resetFlow.data)
    val reset = key(userId, resetHandle) { rememberSendUserCredentialReset(resetHandle) }
    val loaded = user.data
    val typeHandle = detailsUserTypeHandle(loaded, attributeVerification, credentialReset)
    val userType =
        rememberResourceQuery(listOf(UserQueryKeys.USER_TYPES, "handle=${typeHandle.orEmpty()}"), enabled = typeHandle != null) {
            it.userTypes.findByHandle(requireNotNull(typeHandle))
        }
    val lifecycle =
        rememberAccountLifecycle(
            kind = AccountLifecycleSubjectKind.USER,
            subject = userId,
            status = loaded?.status?.value,
            enabled = lifecycleActions,
            invalidatedKeys = listOf(listOf(UserQueryKeys.USER, userId), listOf(UserQueryKeys.USERS)),
        )
    val schema = userType.data?.takeIf { userType.error == null && it.handle == loaded?.type }?.schema
    val isBusy =
        update.isLoading || user.isLoading || verification.isLoading || reset.isLoading || lifecycle.isRunning ||
            deletion.isLoading
    // Claimed before the launch, so a second call before recomposition sends nothing.
    val sendInFlight = remember(userId) { AtomicBoolean(false) }

    fun launchSend(send: suspend () -> Unit) {
        if (isBusy || !sendInFlight.compareAndSet(false, true)) return
        scope.launch {
            try {
                send()
            } finally {
                sendInFlight.set(false)
            }
        }
    }
    BaseUserDetails(
        user = loaded,
        userSchema = schema.takeIf { attributeVerification },
        modifier = modifier,
        groups = groups.data?.groups.orEmpty(),
        error =
            toManagementErrorMessage(i18n, user.error, "admin.users.details.error")
                ?: toManagementErrorMessage(i18n, deletion.error, "admin.users.details.delete.error")
                ?: toManagementErrorMessage(i18n, update.error, "admin.users.details.edit.error")
                ?: toManagementErrorMessage(i18n, verification.error, "admin.users.details.verification.error")
                ?: toManagementErrorMessage(i18n, reset.error, "admin.users.details.credentials.error")
                ?: toManagementErrorMessage(i18n, lifecycle.error, "admin.common.lifecycle.error")
                ?: toManagementErrorMessage(i18n, lifecycle.loadError, "admin.common.lifecycle.load_error")
                ?: toManagementErrorMessage(
                    i18n,
                    verificationFlow.error ?: userType.error.takeIf { attributeVerification },
                    "admin.users.details.verification.load_error",
                )
                ?: toManagementErrorMessage(
                    i18n,
                    resetFlow.error ?: userType.error.takeIf { credentialReset },
                    "admin.users.details.credentials.load_error",
                ),
        hiddenAttributes = hiddenAttributes,
        isLoading = user.isLoading,
        isDeleting = deletion.isLoading,
        isUpdating = update.isLoading,
        onDelete =
            if (deletable) {
                { scope.launch { deletion.mutate(userId)?.let { onDeleted?.invoke() } } }
            } else {
                null
            },
        onUpdate =
            if (editable && loaded != null) {
                { attributes ->
                    scope.launch {
                        verification.reset()
                        reset.reset()
                        update.mutate(
                            userId to UpdateManagedUserRequest(ouId = loaded.ouId, type = loaded.type, attributes = attributes),
                        )
                    }
                }
            } else {
                null
            },
        lifecycleActions = lifecycle.actions,
        isRunningLifecycleAction = lifecycle.isRunning,
        onLifecycleAction = if (lifecycleActions) lifecycle.run else null,
        isSendingVerification = verification.isLoading,
        sentVerification = verification.data,
        onSendVerification =
            if (offersVerificationLink(attributeVerification, verificationHandle)) {
                { attribute ->
                    launchSend {
                        update.reset()
                        reset.reset()
                        verification.reset()
                        verification.mutate(userId to attribute)
                    }
                }
            } else {
                null
            },
        resettableCredentials = AdminCredentialReset.resettableCredentials(schema),
        isSendingCredentialReset = reset.isLoading,
        sentCredentialReset = reset.data,
        onSendCredentialReset =
            if (resetHandle != null) {
                { credential ->
                    launchSend {
                        update.reset()
                        verification.reset()
                        reset.reset()
                        reset.mutate(userId to credential)
                    }
                }
            } else {
                null
            },
        actions = actions,
        content = content,
    )
}
