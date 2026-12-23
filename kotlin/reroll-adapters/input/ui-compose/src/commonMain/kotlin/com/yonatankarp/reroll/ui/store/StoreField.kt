package com.yonatankarp.reroll.ui.store

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.yonatankarp.reroll.ui.creation.WithoutSuggestions
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A field of the Store's, on the page's panel: its [label] above what is written ([text]), [hint] in it while it is
 * empty, and under it why it was refused ([refusal]) or else what it is for ([help]). A [secret]'s letters are hidden,
 * behind a padlock, and never offered to the keyboard's suggestions. Return in it, or a phone keyboard's Done, sends what is written ([onDone]).
 */
// The field holds its text as a String, as the holder does, like the hero's name; the secure fields want a TextFieldState.
@Suppress("DEPRECATION")
@Composable
internal fun StoreField(
    label: String,
    text: String,
    onText: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    help: String? = null,
    refusal: FieldRefusal? = null,
    secret: Boolean = false,
    enabled: Boolean = true,
) = WithoutSuggestions {
    // A digit is the field's to write: its key goes no further, to open a store.
    val numbers = remember { NumberKeys() }
    OutlinedTextField(
        text,
        onText,
        modifier.fillMaxWidth().onPreviewKeyEvent { event ->
            when (event.key) {
                Key.Enter, Key.NumPadEnter -> {
                    if (event.type == KeyEventType.KeyDown) onDone()
                    true
                }
                else -> false
            }
        }.onKeyEvent { numbers.picked(it) != null },
        enabled = enabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        // The field's own colours tell a refusal: the styles' colours are left out so they do.
        label = { Text(label, style = MaterialTheme.typography.labelMedium.copy(color = Color.Unspecified)) },
        placeholder = hint?.let { { Text(it, style = MaterialTheme.typography.bodyLarge) } },
        leadingIcon = if (secret) {
            { Icon(Glyph.Lock.vector, null, Modifier.size(Sizes.icon), tint = Palette.label) }
        } else {
            null
        },
        supportingText = (refusal?.words ?: help)?.let { { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = Color.Unspecified)) } },
        isError = refusal != null,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = if (secret) KeyboardType.Password else KeyboardType.Uri,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Palette.panel,
            unfocusedContainerColor = Palette.panel,
            disabledContainerColor = Palette.panel,
            errorContainerColor = Palette.panel,
            focusedBorderColor = Palette.focus,
            unfocusedBorderColor = Palette.edge,
            errorBorderColor = Palette.danger,
            cursorColor = Palette.ink,
            focusedLabelColor = Palette.label,
            unfocusedLabelColor = Palette.label,
            errorLabelColor = Palette.danger,
            focusedPlaceholderColor = Palette.muted,
            unfocusedPlaceholderColor = Palette.muted,
            focusedSupportingTextColor = Palette.muted,
            unfocusedSupportingTextColor = Palette.muted,
            errorSupportingTextColor = Palette.danger,
        ),
    )
}
