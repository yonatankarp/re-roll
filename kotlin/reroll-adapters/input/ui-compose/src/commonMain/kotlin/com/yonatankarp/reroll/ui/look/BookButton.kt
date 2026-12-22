package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A button of the book, a pill: [label] on it in bold capitals, [description] read out where the label alone says too
 * little. It is at least 48dp either way, a fingertip, and darkens while pressed, since on touch the press is all the
 * feedback a player gets. With the keyboard's focus it looks as it does pressed and wears its look's ring a little
 * outside it, so a player moving by keyboard sees where they are. One that is not [enabled] looks faded, is read out
 * as unavailable and does nothing when pressed, but keeps its place in the keyboard's order and the focus it has. One
 * with nothing to offer now ([unoffered], read out after its description) looks faded too, but is still pressed.
 * A [glyph] may lead its label, and a [keycap] follow it, naming the key that presses it too.
 */
@Composable
fun BookButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.Plain,
    enabled: Boolean = true,
    description: String = label,
    glyph: Glyph? = null,
    keycap: String? = null,
    unoffered: String? = null,
    command: FrameShortcut? = null,
) {
    // A key that would do nothing now is not named.
    val live = enabled && unoffered == null
    val names = LocalKeyNames.current
    val key = names?.let { if (command == null) keycap else it.command(command.letter) }
    val shown = key?.takeIf { live }
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val faded = if (enabled && unoffered == null) 1f else DISABLED
    Button(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .focusRing(focused, CircleShape, look.ring)
            .heightIn(min = Sizes.fingertip)
            .widthIn(min = look.least)
            .semantics {
                this[SemanticsProperties.ContentDescription] = listOfNotNull(description, shown.takeIf { names?.spoken == true })
                unoffered?.let { stateDescription = it }
                if (!enabled) disabled()
            },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if ((pressed || focused) && enabled) look.pressed else look.rest,
            contentColor = look.text.copy(alpha = faded),
        ),
        // A text button has no outline: a border of no width would still be drawn, a hairline.
        border = if (look.borderWidth > 0.dp) BorderStroke(look.borderWidth, (if (focused) look.lit else look.border).copy(alpha = faded)) else null,
        contentPadding = PaddingValues(horizontal = look.inset, vertical = Sizes.near),
        elevation = null,
        interactionSource = presses,
    ) {
        glyph?.let { Icon(it.vector, null, Modifier.padding(end = Sizes.near).size(Sizes.icon)) }
        // A text button's words are a quiet line, not a button's capitals.
        val words = if (look == ButtonLook.Text) MaterialTheme.typography.bodyMedium.copy(color = Color.Unspecified) else MaterialTheme.typography.labelLarge
        // A text button's short words keep to its start, as a column of them lines up; another's sit in its middle.
        val start = look == ButtonLook.Text && glyph == null
        Text(
            label,
            if (start) Modifier.widthIn(min = look.least - look.inset * 2) else Modifier,
            style = words,
            textAlign = if (start) TextAlign.Start else TextAlign.Center,
        )
        shown?.let { Keycap(name = it, modifier = Modifier.padding(start = Sizes.apart)) }
    }
}

private const val DISABLED = 0.5f
