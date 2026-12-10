// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.components.account

import dev.thunderid.android.api.account.Passkey
import dev.thunderid.compose.i18n.ThunderIDI18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasskeysComponentsTest {
    private val i18n = ThunderIDI18n()

    @Test
    fun `an unnamed passkey shows the translated name for a passkey`() {
        assertEquals("Work laptop", passkeyDisplayName(Passkey("cred-1", "Work laptop"), "Passkey"))
        assertEquals("Passkey", passkeyDisplayName(Passkey("cred-1"), i18n.resolve("user.passkeys.unnamed")))
        assertEquals("Passkey", passkeyDisplayName(Passkey("cred-1", " "), "Passkey"))
        assertEquals("Clé d'accès", ThunderIDI18n(language = "fr-FR").resolve("user.passkeys.unnamed"))
    }

    @Test
    fun `the add panel moves from the introduction to the wait, then to naming`() {
        assertEquals(PasskeyAddStep.INTRO, passkeyAddStep(isAdding = false, isNaming = false, isSaving = false))
        assertEquals(PasskeyAddStep.WAITING, passkeyAddStep(isAdding = true, isNaming = false, isSaving = false))
        assertEquals(PasskeyAddStep.NAME, passkeyAddStep(isAdding = false, isNaming = true, isSaving = false))
        // The name step stays while the passkey is saved, so its field and buttons stay in place.
        assertEquals(PasskeyAddStep.NAME, passkeyAddStep(isAdding = false, isNaming = false, isSaving = true))
    }

    @Test
    fun `a removed passkey leaves the list before it loads again`() {
        val pixel = Passkey("cred-pixel", "Pixel 8")
        val manager = Passkey("cred-manager")

        assertEquals(listOf(pixel, manager), withoutRemoved(listOf(pixel, manager), emptySet()))
        // The one left is the last passkey, so removing it warns, even while the list still holds the removed one.
        assertEquals(listOf(manager), withoutRemoved(listOf(pixel, manager), setOf("cred-pixel")))
        assertEquals(listOf(manager), withoutRemoved(listOf(manager), setOf("cred-pixel")))
    }

    @Test
    fun `the passkey strings are in every shipped locale`() {
        val keys = ThunderIDI18n.builtInStrings("en-US")!!.keys.filter { it.startsWith("user.passkeys.") }

        assertEquals(35, keys.size)
        assertTrue(keys.containsAll(PASSKEY_BENEFIT_KEYS))
        ThunderIDI18n.BUILT_IN_LOCALES.forEach { locale ->
            val strings = ThunderIDI18n.builtInStrings(locale)!!
            keys.forEach { key ->
                assertTrue("$locale lacks $key", strings.containsKey(key))
                assertFalse("$locale $key has a dash", strings.getValue(key).contains("—") || strings.getValue(key).contains("--"))
            }
            assertTrue("$locale names the passkey", strings.getValue("user.passkeys.remove.confirm.description").contains("{name}"))
        }
        assertNotEquals(ThunderIDI18n(language = "ja-JP").resolve("user.passkeys.heading"), i18n.resolve("user.passkeys.heading"))
    }

    @Test
    fun `the unsupported message names the device, not a browser`() {
        assertEquals("This device doesn't support passkeys.", i18n.resolve("user.passkeys.error.unsupported"))
    }
}
