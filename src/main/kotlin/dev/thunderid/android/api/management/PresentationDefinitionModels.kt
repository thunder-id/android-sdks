// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.management

/**
 * An OpenID4VP presentation definition: what a verifier asks a wallet to present.
 *
 * @property handle The definition's unique handle.
 * @property ouId The organization unit that owns the definition.
 * @property ouHandle The handle of [ouId], resolved by the server for display.
 * @property vct The verifiable credential type URI.
 * @property format The credential format, such as `dc+sd-jwt`.
 * @property claimValues Accepted values per claim name.
 * @property trustedIssuers IDs of the `vc-issuer` connections the definition trusts.
 * @property canSignIn Whether holders can sign in with the definition: true when every trusted issuer shares one
 *     subject claim and that claim is mandatory. The server computes it on every read.
 */
data class PresentationDefinition(
    val id: String,
    val handle: String,
    val ouId: String,
    val vct: String,
    val format: String,
    val ouHandle: String? = null,
    val name: String? = null,
    val description: String? = null,
    val requestedClaims: List<String>? = null,
    val mandatoryClaims: List<String>? = null,
    val optionalClaims: List<String>? = null,
    val claimValues: Map<String, List<String>>? = null,
    val trustedIssuers: List<String>? = null,
    val canSignIn: Boolean? = null,
)

/** A presentation definition as a listing returns it. */
data class PresentationDefinitionSummary(
    val id: String,
    val handle: String,
    val ouId: String,
    val vct: String,
    val format: String,
    val ouHandle: String? = null,
    val name: String? = null,
)

/**
 * The payload used to create a presentation definition or to replace one.
 *
 * @property trustedIssuers IDs of the `vc-issuer` connections the definition trusts, 1 to 10. Each must be owned by
 *     or shared into [ouId]. The list replaces the stored one.
 * @property format The credential format. The server defaults it to `dc+sd-jwt`.
 */
data class PresentationDefinitionRequest(
    val handle: String,
    val ouId: String,
    val vct: String,
    val trustedIssuers: List<String>,
    val name: String? = null,
    val description: String? = null,
    val format: String? = null,
    val requestedClaims: List<String>? = null,
    val mandatoryClaims: List<String>? = null,
    val optionalClaims: List<String>? = null,
    val claimValues: Map<String, List<String>>? = null,
)
