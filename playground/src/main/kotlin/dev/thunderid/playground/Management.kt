// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.playground

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.thunderid.android.ThunderIDClient
import dev.thunderid.android.ThunderIDEndpoints
import dev.thunderid.android.ThunderIDFetcher
import dev.thunderid.android.ThunderIDHttpRequest
import dev.thunderid.android.ThunderIDHttpResponse
import dev.thunderid.android.VerifiedAttribute
import dev.thunderid.android.api.management.Agent
import dev.thunderid.android.api.management.AgentKind
import dev.thunderid.android.api.management.AgentOwner
import dev.thunderid.android.api.management.Application
import dev.thunderid.android.api.management.BasicAgent
import dev.thunderid.android.api.management.BasicApplication
import dev.thunderid.android.api.management.Group
import dev.thunderid.android.api.management.GroupMember
import dev.thunderid.android.api.management.GroupMemberType
import dev.thunderid.android.api.management.InboundAuthConfig
import dev.thunderid.android.api.management.ManagedUser
import dev.thunderid.android.api.management.MembershipGroup
import dev.thunderid.android.api.management.OAuth2Config
import dev.thunderid.android.api.management.PropertyDefinition
import dev.thunderid.android.api.management.Role
import dev.thunderid.android.api.management.RoleAssigneeType
import dev.thunderid.android.api.management.RoleAssignment
import dev.thunderid.android.api.management.RoleResourcePermissions
import dev.thunderid.android.api.management.RoleSummary
import dev.thunderid.android.api.management.UserAttributeVerificationResult
import dev.thunderid.compose.components.management.AdminOption
import dev.thunderid.compose.components.management.IdentityCandidate
import dev.thunderid.compose.components.management.PermissionCandidate

/**
 * A management collection and how the SDK addresses it. [override] reads the collection's entry in
 * [ThunderIDEndpoints]; a `null` entry falls back to `{baseUrl}/{path}`, which is the SDK's rule.
 * [probe] makes one real SDK call through the given fetcher, so the URL the SDK requests can be compared
 * with the one the playground expects.
 */
class ManagementCollection(
    val name: String,
    val path: String,
    val configKey: String,
    val override: (ThunderIDEndpoints) -> String?,
    val probe: suspend (ThunderIDClient, ThunderIDFetcher) -> Unit,
) {
    fun resolve(
        baseUrl: String,
        endpoints: ThunderIDEndpoints,
    ): String = override(endpoints) ?: "${baseUrl.trimEnd('/')}/$path"
}

val ManagementCollections =
    listOf(
        ManagementCollection("applications", "applications", "THUNDERID_ENDPOINT_APPLICATIONS", { it.applications }) { client, fetcher ->
            client.applications.list(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("users", "users", "THUNDERID_ENDPOINT_USERS", { it.users }) { client, fetcher ->
            client.users.list(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("userTypes", "user-types", "THUNDERID_ENDPOINT_USER_TYPES", { it.userTypes }) { client, fetcher ->
            client.users.listTypes(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("agents", "agents", "THUNDERID_ENDPOINT_AGENTS", { it.agents }) { client, fetcher ->
            client.agents.list(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("agentTypes", "agent-types", "THUNDERID_ENDPOINT_AGENT_TYPES", { it.agentTypes }) { client, fetcher ->
            client.agents.listTypes(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("groups", "groups", "THUNDERID_ENDPOINT_GROUPS", { it.groups }) { client, fetcher ->
            client.groups.list(limit = 1, fetcher = fetcher)
        },
        ManagementCollection("roles", "roles", "THUNDERID_ENDPOINT_ROLES", { it.roles }) { client, fetcher ->
            client.roles.list(limit = 1, fetcher = fetcher)
        },
    )

/**
 * A fetcher that records the request and answers with an empty page instead of reaching the network.
 * The endpoints check passes it to a single call, so it never replaces the configured transport.
 */
class RecordingFetcher : ThunderIDFetcher {
    var request: ThunderIDHttpRequest? = null
        private set

    override suspend fun fetch(request: ThunderIDHttpRequest): ThunderIDHttpResponse {
        this.request = request
        return ThunderIDHttpResponse(200, """{"totalResults":0,"startIndex":0,"count":0}""")
    }
}

/**
 * Identifiers the management checks discover, so the explorer's live details stories have something to
 * show without typing an ID. Selecting a row in a live list story fills them too.
 */
object ManagementFixtures {
    var groupId by mutableStateOf("")
    var roleId by mutableStateOf("")
    var userId by mutableStateOf("")
    var agentId by mutableStateOf("")
    var applicationId by mutableStateOf("")
}

/**
 * Permissions the admin components need. The catalog is the playground's own, taken from the server's
 * `system:{resource}[:view]` naming: the SDK has no list of them, and the admin components do not gate on
 * permissions themselves.
 */
val AdminPermissions =
    listOf(
        "system:user:view" to "UserList · UserDetails",
        "system:user" to "UserCreate · edit and delete users",
        "system:usertype:view" to "UserCreate type picker",
        "system:group:view" to "GroupList · GroupDetails · GroupMembers",
        "system:group" to "GroupCreate · edit members · delete groups",
        "system:role:view" to "RoleList · RoleDetails · RolePermissions · RoleAssignments",
        "system:role" to "RoleCreate · assign roles · delete roles",
        "system:agent" to "AgentList · AgentDetails · AgentCreate",
        "system" to "ApplicationList · ApplicationDetails · ApplicationCreate (no narrower permission guards applications)",
    )

/** Sample data for the Base stories, which render without a server. */
object AdminSamples {
    val groups =
        listOf(
            Group(id = "grp-eng", name = "Engineering", ouId = "ou-root", description = "Product engineering"),
            Group(id = "grp-sup", name = "Support", ouId = "ou-root", description = "Customer support"),
            Group(id = "grp-fin", name = "Finance", ouId = "ou-root"),
        )

    val members =
        listOf(
            GroupMember(id = "usr-1", type = GroupMemberType.USER, display = "Liam Chen"),
            GroupMember(id = "usr-2", type = GroupMemberType.USER, display = "Ada Park"),
            GroupMember(id = "agt-1", type = GroupMemberType.AGENT, display = "Billing assistant"),
            GroupMember(id = "grp-sup", type = GroupMemberType.GROUP, display = "Support"),
        )

    val memberCandidates =
        mapOf(
            GroupMemberType.USER to listOf(IdentityCandidate("usr-3", "Maya Singh"), IdentityCandidate("usr-4", "Noah Silva")),
            GroupMemberType.AGENT to listOf(IdentityCandidate("agt-2", "Support triage")),
            GroupMemberType.GROUP to listOf(IdentityCandidate("grp-fin", "Finance")),
        )

    val roles =
        listOf(
            RoleSummary(id = "rol-admin", name = "Administrator", ouId = "ou-root", description = "Full access", isReadOnly = true),
            RoleSummary(id = "rol-viewer", name = "Viewer", ouId = "ou-root", description = "Read only"),
            RoleSummary(id = "rol-billing", name = "Billing manager", ouId = "ou-root"),
        )

    val permissions =
        listOf(
            RoleResourcePermissions("rs-system", listOf("system:user:view", "system:group:view", "system:role:view")),
            RoleResourcePermissions("rs-billing", listOf("invoices:read", "invoices:write")),
        )

    val role =
        Role(
            id = "rol-viewer",
            name = "Viewer",
            ouId = "ou-root",
            permissions = permissions,
            description = "Read only",
            ouHandle = "root",
        )

    val resourceServerNames = mapOf("rs-system" to "System API", "rs-billing" to "Billing API")

    /** The resource servers and permissions an editable RolePermissions story offers. */
    val permissionCandidates =
        listOf(
            PermissionCandidate(
                "rs-system",
                "System API",
                listOf("system:user:view", "system:user:manage", "system:group:view", "system:role:view"),
            ),
            PermissionCandidate("rs-billing", "Billing API", listOf("invoices:read", "invoices:write", "invoices:refund")),
            PermissionCandidate("rs-reports", "Reports API", listOf("reports:view", "reports:export")),
        )

    val assignments =
        listOf(
            RoleAssignment(id = "usr-1", type = RoleAssigneeType.USER, display = "Liam Chen"),
            RoleAssignment(id = "grp-eng", type = RoleAssigneeType.GROUP, display = "Engineering"),
            RoleAssignment(id = "agt-1", type = RoleAssigneeType.AGENT, display = "Billing assistant"),
        )

    val assigneeCandidates =
        mapOf(
            RoleAssigneeType.USER to listOf(IdentityCandidate("usr-2", "Ada Park"), IdentityCandidate("usr-3", "Maya Singh")),
            RoleAssigneeType.GROUP to listOf(IdentityCandidate("grp-sup", "Support")),
            RoleAssigneeType.AGENT to listOf(IdentityCandidate("agt-2", "Support triage")),
        )

    val users =
        listOf(
            ManagedUser(
                id = "usr-1",
                ouId = "ou-root",
                type = "customer",
                display = "Liam Chen",
                attributes = mapOf("given_name" to "Liam", "family_name" to "Chen", "email" to "liam@example.com", "username" to "liam"),
            ),
            ManagedUser(
                id = "usr-2",
                ouId = "ou-root",
                type = "employee",
                display = "Ada Park",
                attributes = mapOf("given_name" to "Ada", "family_name" to "Park", "email" to "ada@example.com", "username" to "ada"),
            ),
        )

    val userVerificationSchema =
        mapOf(
            "email" to PropertyDefinition(type = "email"),
            "mobile_number" to PropertyDefinition(type = "mobile"),
            "workEmail" to PropertyDefinition(type = "email"),
            "password" to PropertyDefinition(type = "string", credential = true),
        )

    /** The sample user has a verified mobile and a work email ready for verification. */
    fun verifiableUser(emailVerified: Boolean): ManagedUser =
        users.first().copy(
            attributes = users.first().attributes.orEmpty() + mapOf("mobile_number" to "+94770000021", "workEmail" to "liam@work.example"),
            verifiedAttributes =
                buildMap {
                    val record = VerifiedAttribute("2026-11-03T10:00:00Z")
                    put("mobile_number", record)
                    if (emailVerified) put("email", record)
                },
        )

    /** What a sent sample verification link reports. */
    val sentVerification = UserAttributeVerificationResult(channel = "email", emailSent = true, maskedDestination = "l•••@example.com")

    val userGroups =
        listOf(
            MembershipGroup(id = "grp-eng", name = "Engineering", ouId = "ou-root"),
            MembershipGroup(id = "grp-sup", name = "Support", ouId = "ou-root"),
        )

    val agents =
        listOf(
            BasicAgent(
                id = "agt-1",
                ouId = "ou-root",
                type = "assistant",
                display = "Billing assistant",
                description = "Answers billing questions",
                clientId = "billing-assistant",
            ),
            BasicAgent(id = "agt-2", ouId = "ou-root", type = "assistant", display = "Support triage", clientId = "support-triage"),
            BasicAgent(
                id = "agt-3",
                ouId = "ou-root",
                type = "assistant",
                display = "Spending assistant",
                clientId = "spend-assistant",
                kind = AgentKind.PERSONAL,
            ),
        )

    val agent =
        Agent(
            id = "agt-1",
            ouId = "ou-root",
            type = "assistant",
            display = "Billing assistant",
            description = "Answers billing questions",
            owner = AgentOwner("usr-1"),
            clientId = "billing-assistant",
        )

    val agentRoles = listOf("Billing manager", "Viewer")

    val userTypes = listOf(AdminOption("Customer", "customer"), AdminOption("Employee", "employee"))

    val agentTypes = listOf(AdminOption("Assistant", "assistant"), AdminOption("Workflow", "workflow"))

    val applications =
        listOf(
            BasicApplication(id = "app-1", name = "Customer portal", template = "react", clientId = "customer-portal"),
            BasicApplication(id = "app-2", name = "Billing API", type = "m2m", clientId = "billing-api"),
            BasicApplication(id = "app-3", name = "Field app", type = "mobile", clientId = "field-app"),
        )

    val application =
        Application(
            id = "app-1",
            name = "Customer portal",
            description = "Self-service portal for customers",
            url = "https://portal.example.com",
            template = "react",
            ouId = "ou-root",
            inboundAuthConfig =
                listOf(
                    InboundAuthConfig(
                        config =
                            OAuth2Config(
                                grantTypes = listOf("authorization_code", "refresh_token"),
                                responseTypes = listOf("code"),
                                clientId = "customer-portal",
                                redirectUris = listOf("https://portal.example.com/callback"),
                                tokenEndpointAuthMethod = "client_secret_basic",
                                publicClient = false,
                            ),
                    ),
                ),
        )

    /** A sample secret for the Base stories. Never a real one. */
    const val SAMPLE_SECRET = "sample-secret-not-real-0123456789"
}
