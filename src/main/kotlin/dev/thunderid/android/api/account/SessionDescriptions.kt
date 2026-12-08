// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

/**
 * The browser and operating system a User-Agent names, or the operating system and device a mobile SDK's names.
 * A part the string does not reveal is `null`.
 */
data class UserAgentDescription(
    val browser: String? = null,
    val device: String? = null,
    val os: String? = null,
)

/**
 * What a session list shows, worked out the same way by every SDK's `ActiveSessions`.
 *
 * @property hasOtherSessions Whether there are sessions to revoke with "revoke all others": some session other than
 *   the current one, while the current one is listed or is on another page. The server keeps the current session
 *   either way.
 * @property sessions The sessions, the current one first and the rest in the server's order.
 * @property summary The line under the heading, already translated. `null` for a lone session that is not this
 *   device, since "your only active session" would be wrong there.
 * @property totalResults How many sessions the user has in all, not only the listed page.
 */
data class SessionListDescription(
    val hasOtherSessions: Boolean,
    val sessions: List<ManagedSession>,
    val summary: String?,
    val totalResults: Int,
)

// The User-Agent the mobile SDKs send: `ThunderID-Android/1.4.0 (Android 14; Google Pixel 8)`, or the iOS
// equivalent. The first word of the comment is the operating system, the part after `;` the device.
private val NATIVE_SDK = Regex("""\bThunderID-(?:Android|iOS)/\S*\s*\((\w+)[^;)]*(?:;\s*([^)]+))?\)""")

// Checked in order: several browsers also carry the tokens of the ones they derive from, so Edge, Opera and
// Samsung Internet come before Chrome, and Chrome before Safari.
private val BROWSERS: List<Pair<Regex, String>> =
    listOf(
        Regex("""\bEdg(?:e|A|iOS)?/""") to "Edge",
        Regex("""\b(?:OPR|Opera)/""") to "Opera",
        Regex("""\bSamsungBrowser/""") to "Samsung Internet",
        Regex("""\b(?:Firefox|FxiOS)/""") to "Firefox",
        Regex("""\b(?:Chrome|CriOS)/""") to "Chrome",
        Regex("""\bVersion/[\d.]+.*\bSafari/""") to "Safari",
    )

private val OPERATING_SYSTEMS: List<Pair<Regex, String>> =
    listOf(
        Regex("""\bWindows\b""") to "Windows",
        Regex("""\b(?:iPhone|iPad|iPod)\b""") to "iOS",
        Regex("""\bAndroid\b""") to "Android",
        Regex("""\bCrOS\b""") to "ChromeOS",
        Regex("""\bMac OS X\b|\bMacintosh\b""") to "macOS",
        Regex("""\bLinux\b""") to "Linux",
    )

private fun firstMatch(
    userAgent: String,
    patterns: List<Pair<Regex, String>>,
): String? = patterns.firstOrNull { (pattern) -> pattern.containsMatchIn(userAgent) }?.second

/**
 * Reads the browser and operating system from a User-Agent, or the device from a mobile SDK's, for showing a
 * session as, for example, "Chrome on macOS". It recognizes the common browsers only, and is for display, never
 * for decisions.
 */
fun describeUserAgent(userAgent: String?): UserAgentDescription {
    if (userAgent.isNullOrEmpty()) return UserAgentDescription()
    NATIVE_SDK.find(userAgent)?.let { native ->
        return UserAgentDescription(
            device = native.groupValues[2].trim().ifEmpty { null },
            os = native.groupValues[1],
        )
    }
    return UserAgentDescription(browser = firstMatch(userAgent, BROWSERS), os = firstMatch(userAgent, OPERATING_SYSTEMS))
}

/**
 * Names the device a session was created on from its User-Agent, such as "Chrome on Windows". A mobile SDK's
 * User-Agent names no browser, so the session's first application stands in for one.
 *
 * @param translate Resolves the `user.sessions.device` and `user.sessions.unknown_device` keys, substituting each
 *   `{name}` placeholder from the map it is given.
 * @return The device's name, as plain text.
 */
fun getSessionDeviceName(
    session: ManagedSession,
    translate: (key: String, params: Map<String, String>) -> String,
): String {
    val description = describeUserAgent(session.userAgent)
    val client = description.browser ?: session.participants.firstOrNull()?.appName
    val place = description.device ?: description.os
    if (client != null && place != null) {
        return translate("user.sessions.device", mapOf("browser" to client, "os" to place))
    }
    return client ?: place ?: translate("user.sessions.unknown_device", emptyMap())
}

/**
 * The IP address to show for a session: where it was last used, or where it signed in when no later use was
 * recorded. `null` when the server recorded none.
 */
fun getSessionIp(session: ManagedSession): String? = session.lastActiveIp ?: session.creationIp

/**
 * Describes a page of the signed-in user's sessions for display: their order, the summary line and whether
 * revoking every other session applies.
 *
 * @param totalResults How many sessions the user has in all, when [sessions] is one page of them. Defaults to the
 *   number of [sessions].
 * @param translate Resolves the `user.sessions.summary` and `user.sessions.summary.only` keys, substituting each
 *   `{name}` placeholder from the map it is given.
 */
fun describeSessionList(
    sessions: List<ManagedSession>,
    totalResults: Int?,
    translate: (key: String, params: Map<String, String>) -> String,
): SessionListDescription {
    val total = totalResults ?: sessions.size
    val currentListed = sessions.any { it.isCurrent == true }
    val summary =
        when {
            total > 1 -> translate("user.sessions.summary", mapOf("count" to total.toString()))
            sessions.firstOrNull()?.isCurrent == true -> translate("user.sessions.summary.only", emptyMap())
            else -> null
        }
    return SessionListDescription(
        hasOtherSessions = sessions.any { it.isCurrent != true } && (currentListed || total > sessions.size),
        sessions = sessions.sortedByDescending { it.isCurrent == true },
        summary = summary,
        totalResults = total,
    )
}
