package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role

/**
 * A card of the book to press, a sheet laid on the page holding [content]: an adventure to pick, or, when it says
 * whether it is [chosen], one option among others, read out as a radio button. It is at least a fingertip tall and
 * darkens while pressed. A chosen option is the darker parchment, edged in the headings' red; with the keyboard's
 * focus a card wears the red ring a plain button wears.
 */
@Composable
fun BookCard(onClick: () -> Unit, modifier: Modifier = Modifier, chosen: Boolean? = null, content: @Composable () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.medium
    val acting = when (chosen) {
        null -> Modifier.clickable(presses, null, role = Role.Button, onClick = onClick)
        else -> Modifier.selectable(chosen, presses, null, role = Role.RadioButton, onClick = onClick)
    }
    Surface(
        modifier.heightIn(min = Sizes.fingertip).clip(shape).then(acting),
        shape = shape,
        color = if (pressed || chosen == true) Palette.pressed else Palette.panel,
        border = when {
            focused -> BorderStroke(Sizes.ring, ButtonLook.Plain.ring)
            chosen == true -> BorderStroke(Sizes.rule, Palette.accent)
            else -> BorderStroke(Sizes.line, Palette.edge)
        },
        shadowElevation = Sizes.cardLift,
        content = content,
    )
}
