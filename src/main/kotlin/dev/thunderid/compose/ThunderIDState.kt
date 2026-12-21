// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.thunderid.android.AttributeSchema
import dev.thunderid.android.SelfFlows
import dev.thunderid.android.ThunderIDClient
import dev.thunderid.android.ThunderIDConfig
import dev.thunderid.android.User
import dev.thunderid.android.UserProfile
import dev.thunderid.android.UsersMeMetaResponse
import dev.thunderid.android.api.management.Project
import dev.thunderid.compose.i18n.ThunderIDI18n
import dev.thunderid.compose.management.ResourceInvalidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Reactive auth state for Compose. Held inside [rememberThunderIDState]. */
@Stable
class ThunderIDState(
    val client: ThunderIDClient,
    val i18n: ThunderIDI18n,
    private val scope: CoroutineScope,
) {
    var user by mutableStateOf<User?>(null)
        internal set
    var isLoading by mutableStateOf(false)
        internal set
    var isInitialized by mutableStateOf(false)
        internal set
    var error by mutableStateOf<String?>(null)
        internal set

    // Bumped on every mergeUserProfile() call so avatar image loads can bust their cache
    // deterministically on an explicit profile update, even when the updated content is
    // byte-identical to a claims-content hash (e.g. a picture URL that serves different bytes
    // on each request behind the same address). A content hash alone cannot detect that case.
    var profileVersion by mutableStateOf(0)
        internal set

    /** Mirrors [dev.thunderid.android.ThunderIDConfig.fetchUserProfile]. */
    var fetchUserProfileEnabled: Boolean = true
        internal set

    /** The user type schema from `GET /users/me/meta`, shared by every mounted component that needs
     * it (e.g. [dev.thunderid.compose.components.account.UserProfile]
     * and [dev.thunderid.compose.components.account.ChangeCredential]), so a screen
     * that mounts several of them issues one request instead of one per component. */
    var userSchema by mutableStateOf<Map<String, AttributeSchema>?>(null)
        internal set

    /** The self-service flows the server names, cached from the same `GET /users/me/meta` read as
     * [userSchema]. */
    var selfFlows by mutableStateOf<SelfFlows?>(null)
        internal set

    /** Advanced when the cache is cleared, so a read started before that does not refill it. */
    private var metaGeneration = 0
    private val schemaMutex = Mutex()

    val isSignedIn: Boolean get() = user != null

    /**
     * The project the app is working in, chosen with [setCurrentProject] or a
     * [dev.thunderid.compose.components.management.ProjectSwitcher]. It is client-side context only: it signs
     * nothing in and changes no token. [dev.thunderid.compose.components.management.ApplicationList] and
     * [dev.thunderid.compose.components.management.AgentList] list the project's resources, and
     * [dev.thunderid.compose.components.management.ApplicationCreate] and
     * [dev.thunderid.compose.components.management.AgentCreate] create in it when the app passes no organization
     * unit. A project's id is not an organization unit id. Held in memory for the life of this state.
     */
    val currentProject: Project? get() = currentProjectState
    private var currentProjectState by mutableStateOf<Project?>(null)

    /** Makes [project] the current project, or clears it with `null`. */
    fun setCurrentProject(project: Project?) {
        currentProjectState = project
    }

    /** Reports an event the app names. See [ThunderIDClient.track]. */
    fun track(
        name: String,
        data: Map<String, String> = emptyMap(),
    ) = client.track(name, data)

    /** Reports a screen view from its route pattern. See [ThunderIDClient.trackPageView]. */
    fun trackPageView(pattern: String) = client.trackPageView(pattern)

    /** Reports a link that leaves the app. See [ThunderIDClient.trackLink]. */
    fun trackLink(url: String) = client.trackLink(url)

    /** Coordinates refetching between the management queries and mutations under this state. */
    val invalidator = ResourceInvalidator()

    internal suspend fun initialize(config: ThunderIDConfig) {
        isLoading = true
        try {
            fetchUserProfileEnabled = config.fetchUserProfile
            client.initialize(config)
            if (client.isBackendMode()) clearUserWhenSessionEnds()
            val signedIn = runCatching { client.isSignedIn() }.getOrDefault(false)
            user = if (signedIn) runCatching { client.getUser() }.getOrNull() else null
            if (signedIn && fetchUserProfileEnabled) launchUserProfileSync()
            isInitialized = true
            error = null
        } catch (e: Exception) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    suspend fun refresh() {
        if (!isInitialized) return
        isLoading = true
        try {
            val signedIn = client.isSignedIn()
            user = if (signedIn) client.getUser() else null
            userSchema = null
            selfFlows = null
            metaGeneration++
            if (signedIn && fetchUserProfileEnabled) launchUserProfileSync()
            error = null
        } catch (e: Exception) {
            error = e.message
        } finally {
            isLoading = false
        }
    }

    /** Returns the cached user type schema, fetching it once on first access. Concurrent callers
     * during that first fetch share the same in-flight request rather than issuing their own. */
    suspend fun getUserSchema(): Map<String, AttributeSchema> = userSchema ?: getUserMeta().schema

    /** Returns the cached self-service flows the server names, from the same request as the schema. */
    suspend fun getSelfFlows(): SelfFlows = selfFlows ?: getUserMeta().flows

    private suspend fun getUserMeta(): UsersMeMetaResponse =
        schemaMutex.withLock {
            val schema = userSchema
            val flows = selfFlows
            if (schema != null && flows != null) {
                UsersMeMetaResponse(schema, flows)
            } else {
                val generation = metaGeneration
                client.getUserMeta().also {
                    if (generation == metaGeneration) {
                        userSchema = it.schema
                        selfFlows = it.flows
                    }
                }
            }
        }

    /** Merges [profile]'s attributes into [user]'s claims and syncs the client's cache to match. */
    internal fun mergeUserProfile(profile: UserProfile) {
        val current = user ?: return
        val merged = current.copy(claims = current.claims + profile.attributes)
        user = merged
        client.setCachedUser(merged)
        profileVersion++
    }

    /** Re-reads `/users/me` and merges it into [user]. Returns `null` when the read fails. */
    internal suspend fun reloadUserProfile(): UserProfile? {
        val profile =
            try {
                client.getUserProfile()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return null
            }
        mergeUserProfile(profile)
        return profile
    }

    // Launched on scope rather than awaited inline, since initialize()/refresh() are called
    // from screens (e.g. SignIn) that unmount and cancel their own rememberCoroutineScope()
    // right as user becomes non-null, which would cancel this fetch before it completes.
    private fun launchUserProfileSync() {
        scope.launch {
            val profile = runCatching { client.getUserProfile() }.getOrNull() ?: return@launch
            mergeUserProfile(profile)
        }
    }

    // A backend session can end elsewhere: another app signs the user out, or it times out.
    private fun clearUserWhenSessionEnds() {
        scope.launch {
            client.sessionEnded.collect {
                user = null
                userSchema = null
                selfFlows = null
                metaGeneration++
            }
        }
    }

    fun setLocale(locale: String) {
        i18n.setLocale(locale)
    }
}
