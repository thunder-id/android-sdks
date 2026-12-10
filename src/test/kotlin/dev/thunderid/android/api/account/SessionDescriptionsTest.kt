// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.android.api.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDescriptionsTest {
    /** Echoes the key and its parameters, so a test sees exactly what was asked for. */
    private val translate: (String, Map<String, String>) -> String = { key, params ->
        if (params.isEmpty()) key else "$key $params"
    }

    private val app = ManagedSessionParticipant(appId = "app-1", appName = "Quickstart", firstJoinedAt = "", lastActiveAt = "")

    private fun session(
        id: String = "sess-1",
        isCurrent: Boolean? = null,
        userAgent: String? = null,
        participants: List<ManagedSessionParticipant> = emptyList(),
        creationIp: String? = null,
        lastActiveIp: String? = null,
    ) = ManagedSession(
        id = id,
        subjectId = "user-1",
        type = "SSO",
        createdAt = "",
        authenticatedAt = "",
        lastActiveAt = "",
        participants = participants,
        isCurrent = isCurrent,
        userAgent = userAgent,
        creationIp = creationIp,
        lastActiveIp = lastActiveIp,
    )

    @Test
    fun `describeUserAgent recognizes the common browsers and the mobile SDKs`() {
        val cases =
            listOf(
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/129.0.0.0 Safari/537.36" to UserAgentDescription(browser = "Chrome", os = "macOS"),
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 " +
                    "Safari/537.36 Edg/129.0.0.0" to UserAgentDescription(browser = "Edge", os = "Windows"),
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) " +
                    "Version/18.0 Mobile/15E148 Safari/604.1" to UserAgentDescription(browser = "Safari", os = "iOS"),
                "Mozilla/5.0 (Android 14; Mobile; rv:131.0) Gecko/131.0 Firefox/131.0" to
                    UserAgentDescription(browser = "Firefox", os = "Android"),
                "ThunderID-Android/1.4.0 (Android 11; Redmi Note 8 Pro)" to
                    UserAgentDescription(device = "Redmi Note 8 Pro", os = "Android"),
                "ThunderID-iOS/1.4.0 (iOS 15.8; iPhone 7)" to UserAgentDescription(device = "iPhone 7", os = "iOS"),
                "ThunderID-iOS/1.4.0 (iOS 15.8)" to UserAgentDescription(os = "iOS"),
                "curl/8.7.1" to UserAgentDescription(),
            )

        cases.forEach { (userAgent, expected) -> assertEquals(userAgent, expected, describeUserAgent(userAgent)) }
    }

    @Test
    fun `describeUserAgent returns nothing for a missing User-Agent`() {
        assertEquals(UserAgentDescription(), describeUserAgent(null))
        assertEquals(UserAgentDescription(), describeUserAgent(""))
    }

    @Test
    fun `getSessionDeviceName names the browser and the operating system`() {
        val windowsChrome =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Safari/537.36"

        assertEquals(
            "user.sessions.device {browser=Chrome, os=Windows}",
            getSessionDeviceName(session(userAgent = windowsChrome, participants = listOf(app)), translate),
        )
    }

    @Test
    fun `getSessionDeviceName puts the first application in place of the browser a mobile SDK does not name`() {
        assertEquals(
            "user.sessions.device {browser=Quickstart, os=Google Pixel 8}",
            getSessionDeviceName(
                session(userAgent = "ThunderID-Android/1.4.0 (Android 14; Google Pixel 8)", participants = listOf(app)),
                translate,
            ),
        )
    }

    @Test
    fun `getSessionDeviceName falls back to what it knows, then to an unknown device`() {
        assertEquals("Quickstart", getSessionDeviceName(session(participants = listOf(app)), translate))
        assertEquals("user.sessions.unknown_device", getSessionDeviceName(session(), translate))
    }

    @Test
    fun `getSessionIp prefers where the session was last used, then where it signed in`() {
        assertEquals("203.0.113.7", getSessionIp(session(creationIp = "198.51.100.1", lastActiveIp = "203.0.113.7")))
        assertEquals("198.51.100.1", getSessionIp(session(creationIp = "198.51.100.1")))
        assertNull(getSessionIp(session()))
    }

    @Test
    fun `describeSessionList lists the current session first and keeps the server order for the rest`() {
        val description =
            describeSessionList(
                listOf(session("a", false), session("b", true), session("c", false)),
                3,
                translate,
            )

        assertEquals(listOf("b", "a", "c"), description.sessions.map { it.id })
    }

    @Test
    fun `describeSessionList counts every session the server reports, not only the listed page`() {
        val description = describeSessionList(listOf(session("a", true)), 12, translate)

        assertEquals("user.sessions.summary {count=12}", description.summary)
        assertEquals(12, description.totalResults)
    }

    @Test
    fun `describeSessionList says a lone current session is the only one, and nothing for a lone other session`() {
        assertEquals("user.sessions.summary.only", describeSessionList(listOf(session("a", true)), null, translate).summary)
        assertNull(describeSessionList(listOf(session("a", false)), null, translate).summary)
        assertNull(describeSessionList(emptyList(), null, translate).summary)
    }

    @Test
    fun `describeSessionList offers revoking the others only when there are some and the current one is known`() {
        assertTrue(describeSessionList(listOf(session("a", true), session("b", false)), 2, translate).hasOtherSessions)
        assertFalse(describeSessionList(listOf(session("a", true)), 1, translate).hasOtherSessions)
        // The current session is on another page.
        assertTrue(describeSessionList(listOf(session("b", false)), 2, translate).hasOtherSessions)
        // No session is the current one, so revoking "the others" would revoke them all.
        assertFalse(describeSessionList(listOf(session("a", false), session("b", false)), 2, translate).hasOtherSessions)
    }

    @Test
    fun `describeSessionList leaves the given list unchanged`() {
        val list = listOf(session("a", false), session("b", true))

        describeSessionList(list, 2, translate)

        assertEquals(listOf("a", "b"), list.map { it.id })
    }
}
