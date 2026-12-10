package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A slip of vellum to press, laid on the page and lifted a little off it, holding [content]: an adventure to pick, a
 * choice, or, when it says whether it is [chosen], one option among others, read out as a radio button. It is at least
 * a fingertip tall. Pressed, it goes down onto the page and darkens; with the keyboard's focus its cut edge darkens
 * and it wears the ring a button wears. A chosen option is the darker band, edged in oxblood.
 */
@Composable
fun BookCard(onClick: () -> Unit, modifier: Modifier = Modifier, chosen: Boolean? = null, content: @Composable () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    val shape = MaterialTheme.shapes.medium
    val acting = when (chosen) {
        null -> Modifier.clickable(presses, null, role = Role.Button, onClick = onClick)
        else -> Modifier.selectable(chosen, presses, null, role = Role.RadioButton, onClick = onClick)
    }
    val ground = if (pressed || chosen == true) SolidColor(scheme.band) else Brush.verticalGradient(listOf(scheme.vellum, scheme.panel))
    val (edgeWidth, edge) = when {
        chosen == true -> Sizes.rule to scheme.accent
        focused -> Sizes.line to scheme.edge
        else -> Sizes.line to scheme.cardEdge
    }
    Box(
        modifier.heightIn(min = Sizes.fingertip)
            .focusRing(focused, shape, scheme.focus)
            .shadow(if (pressed) 0.dp else Sizes.lift, shape, ambientColor = scheme.shade, spotColor = scheme.shade)
            .clip(shape)
            .background(ground)
            .border(edgeWidth, edge, shape)
            .then(acting),
    ) { content() }
}
