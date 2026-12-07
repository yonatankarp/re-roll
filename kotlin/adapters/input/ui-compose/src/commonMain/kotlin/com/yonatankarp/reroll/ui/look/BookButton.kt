package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics

/**
 * A button of the book: [label] on it, [description] read out where the label alone says too little. It is at least
 * 48dp either way, a fingertip, and darkens while pressed, since on touch the press is all the feedback a player gets.
 * With the keyboard's focus it wears its look's ring, a thicker border, so a player moving by keyboard sees where they
 * are. One that is not [enabled] looks faded, is read out as unavailable and does nothing when pressed, but keeps its
 * place in the keyboard's order and the focus it has.
 */
@Composable
fun BookButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Plain,
    enabled: Boolean = true,
    description: String = label,
) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    Button(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .heightIn(min = Sizes.fingertip)
            .widthIn(min = Sizes.fingertip)
            .semantics {
                contentDescription = description
                if (!enabled) disabled()
            },
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed && enabled) look.pressed else look.rest,
            contentColor = if (enabled) look.text else look.text.copy(alpha = DISABLED),
        ),
        border = when {
            focused -> BorderStroke(Sizes.ring, look.ring)
            enabled -> BorderStroke(Sizes.line, look.border)
            else -> BorderStroke(Sizes.line, look.border.copy(alpha = DISABLED))
        },
        contentPadding = PaddingValues(horizontal = Sizes.margin, vertical = Sizes.near),
        interactionSource = presses,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

private const val DISABLED = 0.5f
