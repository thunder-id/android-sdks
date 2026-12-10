// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.playground

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thunderid.android.api.account.Passkey
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.account.BasePasskeys
import dev.thunderid.compose.components.account.Passkeys
import dev.thunderid.compose.components.account.PasskeysState

/** Sample passkeys for the sample stories: one named, one the user did not name. */
private val SAMPLE_PASSKEYS =
    listOf(
        Passkey(id = "cred-pixel", name = "Pixel 8"),
        Passkey(id = "cred-manager"),
    )

private val PASSKEY_STORIES =
    listOf(
        Story("sample", "Sample", emptyMap()),
        Story("empty", "Empty", emptyMap()),
        Story("last", "Last passkey", emptyMap()),
        Story("waiting", "Waiting for the device", emptyMap()),
        Story("naming", "Naming", emptyMap()),
        Story("error", "Error", emptyMap()),
        Story("unsupported", "Unsupported", emptyMap()),
        Story("live", "Signed-in user", emptyMap()),
        Story("custom", "Custom rendering", emptyMap()),
    )

/** Stories for the signed-in user's own passkeys. */
val PasskeySpecs: List<ComponentSpec> =
    listOf(
        ComponentSpec(
            id = "passkeys",
            group = "User",
            name = "Passkeys",
            controls = listOf(Control.Bool("cardLayout"), Control.Text("relyingPartyId")),
            defaults = mapOf("cardLayout" to true, "relyingPartyId" to ""),
            stories = PASSKEY_STORIES,
            code = { story, props -> passkeysSnippet(story, props) },
        ),
    )

/** The sample passkeys a story previews. */
private fun storyPasskeys(storyId: String): List<Passkey> =
    when (storyId) {
        "empty" -> emptyList()
        "last" -> SAMPLE_PASSKEYS.take(1)
        else -> SAMPLE_PASSKEYS
    }

private const val STORY_ERROR = "Couldn't load your passkeys. Please try again."

/**
 * The code for the selected story: `Passkeys` for the signed-in user's own passkeys, and the `BasePasskeys` call each
 * other story previews, with its sample passkeys and state.
 */
private fun passkeysSnippet(
    story: String,
    props: Map<String, Any>,
): String {
    val card = "cardLayout = false".takeIf { !props.flag("cardLayout") }
    if (story == "live") {
        val relyingPartyId = props.text("relyingPartyId").takeIf { it.isNotBlank() }?.let { "relyingPartyId = \"$it\"" }
        return "Passkeys(${listOfNotNull(relyingPartyId, card).joinToString(", ")})"
    }
    val passkeys =
        storyPasskeys(story).joinToString(", ", "listOf(", ")") { passkey ->
            passkey.name?.let { "Passkey(id = \"${passkey.id}\", name = \"$it\")" } ?: "Passkey(id = \"${passkey.id}\")"
        }
    val args =
        listOfNotNull(
            "passkeys = ${if (story == "empty") "emptyList()" else passkeys}",
            "error = \"$STORY_ERROR\"".takeIf { story == "error" },
            "isAdding = true".takeIf { story == "waiting" },
            "isNaming = true".takeIf { story == "naming" },
            "isSupported = false".takeIf { story == "unsupported" },
            "onAdd = { }",
            "onSave = { name -> }",
            "onRemove = { passkeyId -> }",
            card,
        )
    val call = "BasePasskeys(\n${args.joinToString(",\n") { "    $it" }}\n)"
    if (story != "custom") return call
    return call +
        " { state ->\n" +
        "    Column {\n" +
        "        state.passkeys.forEach { passkey -> Text(state.getDisplayName(passkey)) }\n" +
        "    }\n" +
        "}"
}

@Composable
fun PasskeyStoryPreview(
    storyId: String,
    props: Map<String, Any>,
    onTap: () -> Unit,
) {
    val modifier = Modifier.fillMaxWidth()
    val cardLayout = props.flag("cardLayout")
    if (storyId == "live") {
        if (!LocalThunderID.current.isSignedIn) {
            Text("Sign in to show the signed-in user's own passkeys.", fontSize = 12.5.sp, color = Pg.TextMuted)
        } else {
            Passkeys(
                modifier = modifier,
                relyingPartyId = props.text("relyingPartyId").ifBlank { null },
                cardLayout = cardLayout,
                onAdd = { EventLog.info("passkeys:add", it.id, source = "explorer") },
                onRemove = { EventLog.info("passkeys:remove", it, source = "explorer") },
            )
        }
        return
    }
    val event = { name: String, detail: String ->
        EventLog.info(name, detail, source = "explorer")
        onTap()
    }
    BasePasskeys(
        passkeys = storyPasskeys(storyId),
        modifier = modifier,
        error = if (storyId == "error") STORY_ERROR else null,
        isAdding = storyId == "waiting",
        isNaming = storyId == "naming",
        isSupported = storyId != "unsupported",
        onAdd = { event("passkeys:add", "") },
        onSave = { event("passkeys:save", it) },
        onRemove = { event("passkeys:remove", it) },
        cardLayout = cardLayout,
        content = if (storyId == "custom") ({ CustomPasskeys(it) }) else null,
    )
}

/** A custom render: each passkey as one line with its own remove action, which asks before it runs. */
@Composable
private fun CustomPasskeys(state: PasskeysState) {
    var confirming by remember { mutableStateOf<Passkey?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.passkeys.forEach { passkey ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(state.getDisplayName(passkey), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                if (state.onRemove != null) {
                    TextButton(onClick = { confirming = passkey }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        state.onAdd?.let { add -> TextButton(onClick = add) { Text("Add a passkey") } }
    }
    confirming?.let { passkey ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            text = { Text("Remove ${state.getDisplayName(passkey)}?") },
            confirmButton = {
                TextButton(onClick = {
                    confirming = null
                    state.onRemove?.invoke(passkey.id)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirming = null }) { Text("Cancel") } },
        )
    }
}
