// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.management

import dev.thunderid.android.FlowError
import dev.thunderid.android.FlowType

/** Which credentials an administrator can send a reset link for, and when. */
object AdminCredentialReset {
    /**
     * Names of the credentials in a user type's [schema] that a reset link can be sent for, sorted. Only a text
     * credential qualifies: the reset flow refuses a number credential.
     */
    fun resettableCredentials(schema: Map<String, PropertyDefinition>?): List<String> =
        schema
            .orEmpty()
            .filter { (_, definition) -> definition.type.equals("string", ignoreCase = true) && definition.credential == true }
            .keys
            .sorted()

    /**
     * Whether an account in [status] cannot be sent a reset link. The server refuses the reset for a suspended or
     * expired account; a locked account stays eligible, since a new credential is how it recovers.
     */
    fun isHeld(status: String?): Boolean = status == AccessStatusValue.SUSPENDED || status == AccessStatusValue.EXPIRED
}

internal const val SEND_CREDENTIAL_RESET_OPERATION = "sendUserCredentialReset"

/** The body of `POST /flow/execute` that starts the administrator-initiated reset flow. */
internal fun adminInitiatedCredentialResetRequest(
    handle: String,
    userId: String,
    credential: String,
): Map<String, Any> =
    linkedMapOf(
        "flowType" to FlowType.ADMIN_INITIATED.value,
        "handle" to handle,
        "inputs" to
            linkedMapOf(
                AdministrationFlowInput.SUBJECT to userId,
                AdministrationFlowInput.CREDENTIAL to credential,
            ),
        "verbose" to true,
    )

/**
 * Accepts only `INCOMPLETE` with `emailSent` set to `"true"`. An `ERROR` step throws [AdministrationFlowError]
 * with the step's code; any other answer throws it with `sendUserCredentialReset-UnexpectedStateError-001`.
 */
internal fun AdministrationFlowExecutionResponse?.checkSentCredentialReset() {
    val emailSent =
        this
            ?.data
            ?.additionalData
            ?.get(AdministrationFlowData.EMAIL_SENT)
            ?.toString()
    if (this?.flowStatus == "INCOMPLETE" && emailSent == "true") return
    if (this?.flowStatus == "ERROR") {
        val flowError = error ?: FlowError()
        throw AdministrationFlowError(
            flowError.code ?: "$SEND_CREDENTIAL_RESET_OPERATION-FlowError-001",
            flowError.message?.defaultValue ?: flowError.description?.defaultValue ?: "The reset link was not sent.",
            flowError,
        )
    }
    throw AdministrationFlowError(
        "$SEND_CREDENTIAL_RESET_OPERATION-UnexpectedStateError-001",
        "The credential reset flow did not report a sent link. The credential may already be removed, so send " +
            "the link again.",
    )
}
