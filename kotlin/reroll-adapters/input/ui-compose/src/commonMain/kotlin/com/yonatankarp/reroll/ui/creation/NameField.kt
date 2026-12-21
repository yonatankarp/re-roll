package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.ui.look.Palette

/**
 * The hero's name to type, one line, holding [typed], labelled by what [name] asks and taking no longer a name than
 * it allows ([cut]), each change sent up ([onType]). Return, or a phone keyboard's Done, gives the name ([onGive]); Esc
 * leaves the field without giving it. A phone's keyboard capitalises each word and neither corrects nor suggests
 * ([WithoutSuggestions]), as a name is rarely a word.
 */
@Composable
internal fun NameField(name: Creation.Name, typed: String, onType: (String) -> Unit, onGive: () -> Unit) = WithoutSuggestions {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        typed,
        { onType(name.text.cut(it)) },
        Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
            when (event.key) {
                Key.Enter, Key.NumPadEnter -> {
                    if (event.type == KeyEventType.KeyDown) onGive()
                    true
                }
                Key.Escape -> {
                    if (event.type == KeyEventType.KeyDown) focus.clearFocus()
                    true
                }
                else -> false
            }
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(name.text.label, style = MaterialTheme.typography.bodyMedium) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, keyboardType = KeyboardType.Text, imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onGive() }),
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Palette.panel,
            unfocusedContainerColor = Palette.panel,
            focusedBorderColor = Palette.focus,
            unfocusedBorderColor = Palette.edge,
            cursorColor = Palette.ink,
            focusedLabelColor = Palette.accent,
            unfocusedLabelColor = Palette.muted,
        ),
    )
}

/**
 * The most of [text] this answer takes: no more than [TextAnswer.maxLength] UTF-16 units, as the answer counts its
 * length, so the field never holds a name the answer refuses for it, and never half of a character, such as an emoji,
 * whose two units would straddle the limit.
 */
internal fun TextAnswer.cut(text: String): String {
    val cut = text.take(maxLength)
    return if (cut.length < text.length && cut.last().isHighSurrogate()) cut.dropLast(1) else cut
}
