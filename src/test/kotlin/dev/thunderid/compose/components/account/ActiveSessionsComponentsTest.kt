// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import dev.thunderid.android.api.account.ManagedSession
import dev.thunderid.android.api.account.ManagedSessionParticipant
import dev.thunderid.android.api.account.getSessionDeviceName
import dev.thunderid.compose.i18n.ThunderIDI18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ActiveSessionsComponentsTest {
    private val i18n = ThunderIDI18n()

    private fun participant(
        appName: String? = "Quickstart",
        appLogoUrl: String? = null,
    ) = ManagedSessionParticipant(appId = "app-1", appName = appName, appLogoUrl = appLogoUrl, firstJoinedAt = "", lastActiveAt = "")

    private val session =
        ManagedSession(
            id = "sess-1",
            subjectId = "user-1",
            type = "SSO",
            createdAt = "2026-10-14T09:00:00Z",
            authenticatedAt = "2026-10-14T09:00:00Z",
            lastActiveAt = "2026-10-14T09:05:00Z",
            creationIp = "198.51.100.1",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/129.0.0.0 Safari/537.36",
        )

    @Test
    fun `names the device from the translation bundle`() {
        assertEquals("Chrome on Windows", getSessionDeviceName(session, i18n.sessionTranslator()))
        assertEquals(
            "Chrome sur Windows",
            getSessionDeviceName(session, ThunderIDI18n(language = "fr-FR").sessionTranslator()),
        )
    }

    @Test
    fun `an opened session shows its IP address and when it signed in and was last active`() {
        val rows = activeSessionDetails(i18n, session).associate { it.label to it.value }

        assertEquals(setOf("IP address", "Signed in", "Last active"), rows.keys)
        assertEquals("198.51.100.1", rows["IP address"])
        assertEquals("Unknown", activeSessionDetails(i18n, session.copy(creationIp = null)).first().value)
    }

    @Test
    fun `formats a timestamp for the locale, and shows one it cannot read as it is`() {
        assertEquals("Oct 14, 2026, 9:05 AM", formatSessionDateTime("2026-10-14T09:05:00Z", "en-US", ZoneOffset.UTC).replace(' ', ' '))
        assertEquals("not a date", formatSessionDateTime("not a date", "en-US", ZoneOffset.UTC))
        assertEquals(
            formatSessionDateTime("2026-10-14T09:05:00Z", "fr-FR", ZoneOffset.UTC),
            formatSessionDateTime("2026-10-14T09:05:00Z", "fr_FR", ZoneOffset.UTC),
        )
    }

    @Test
    fun `loads an application's logo only over HTTPS, and names it by its ID when it has no name`() {
        assertEquals("https://cdn.example.com/a.png", sessionAppLogoUrl(participant(appLogoUrl = "https://cdn.example.com/a.png")))
        assertNull(sessionAppLogoUrl(participant(appLogoUrl = "http://cdn.example.com/a.png")))
        assertNull(sessionAppLogoUrl(participant(appLogoUrl = "javascript:alert(1)")))
        assertNull(sessionAppLogoUrl(participant()))
        assertEquals("app-1", sessionAppLabel(participant(appName = null)))
        assertEquals("app-1", sessionAppLabel(participant(appName = " ")))
    }

    @Test
    fun `an application without a logo shows up to two initials`() {
        assertEquals("MA", sessionAppInitials("My account app"))
        assertEquals("Q", sessionAppInitials("quickstart"))
        assertEquals("?", sessionAppInitials(" "))
    }

    @Test
    fun `a phone operating system gets the mobile icon`() {
        assertTrue(isMobileOs("Android"))
        assertTrue(isMobileOs("iOS"))
        assertFalse(isMobileOs("macOS"))
        assertFalse(isMobileOs(null))
    }

    @Test
    fun `the session strings are in every shipped locale`() {
        val keys = ThunderIDI18n.builtInStrings("en-US")!!.keys.filter { it.startsWith("user.sessions.") }

        assertEquals(22, keys.size)
        ThunderIDI18n.BUILT_IN_LOCALES.forEach { locale ->
            val strings = ThunderIDI18n.builtInStrings(locale)!!
            keys.forEach { key ->
                assertTrue("$locale lacks $key", strings.containsKey(key))
                assertFalse("$locale $key has a dash", strings.getValue(key).contains("—") || strings.getValue(key).contains("--"))
            }
        }
        assertTrue(ThunderIDI18n(language = "ja-JP").resolve("user.sessions.heading") != i18n.resolve("user.sessions.heading"))
    }

    @Test
    fun `revokes started while one runs wait in call order, and repeats are dropped`() {
        val queue = SessionRevokeQueue()

        assertTrue(queue.add("a"))
        assertFalse(queue.add("b"))
        assertFalse(queue.add(null))
        assertFalse(queue.add("a"))
        assertFalse(queue.add("b"))
        assertTrue(queue.isRunning)
        assertEquals("a", queue.current)

        assertTrue(queue.finish())
        assertEquals("b", queue.current)
        assertTrue(queue.finish())
        assertNull(queue.current)
        assertTrue(queue.isRunning)
        assertFalse(queue.finish())
        assertFalse(queue.isRunning)

        assertTrue("a revoke after the queue drains starts at once", queue.add("a"))
    }
}
