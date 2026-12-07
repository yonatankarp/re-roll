package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A button of the book: [label] on it, [description] read out where the label alone says too little. It is at least
 * 48dp tall, a fingertip, and darkens while pressed, since on touch the press is all the feedback a player gets. With the
 * keyboard's focus it wears its look's ring, a thicker border, so a player moving by keyboard sees where they are.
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
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = description },
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed) look.pressed else look.rest,
            contentColor = look.text,
            disabledContainerColor = look.rest,
            disabledContentColor = look.text.copy(alpha = DISABLED),
        ),
        border = when {
            !enabled -> BorderStroke(1.dp, look.border.copy(alpha = DISABLED))
            focused -> BorderStroke(3.dp, look.ring)
            else -> BorderStroke(1.dp, look.border)
        },
        interactionSource = presses,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

private const val DISABLED = 0.5f
