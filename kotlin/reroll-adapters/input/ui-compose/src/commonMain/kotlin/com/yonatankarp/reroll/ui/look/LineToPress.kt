package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * A line of the page to press, flat and straight, on a hairline: a choice the page offers, holding [content]. It is at
 * least a fingertip tall; pressed, it darkens to the band; with the keyboard's focus it wears the ring a button wears.
 * Its [presses] tell a caller when it is hovered or focused.
 */
@Composable
fun LineToPress(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    presses: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.heightIn(min = Sizes.fingertip)
            .focusRing(focused, shape, Palette.focus)
            .then(if (pressed) Modifier.background(Palette.band, shape) else Modifier)
            .clickable(presses, null, role = Role.Button, onClick = onClick),
    ) {
        content()
        HorizontalDivider(thickness = Sizes.line, color = Palette.cardEdge)
    }
}
