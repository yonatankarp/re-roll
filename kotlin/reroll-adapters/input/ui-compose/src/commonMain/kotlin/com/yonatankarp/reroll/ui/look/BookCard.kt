package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
 * a fingertip tall; one that [checks], such as one of several picks to have or not, is read out as a checkbox instead. Pressed, it goes down onto the page and darkens; with the keyboard's focus its cut edge darkens
 * and it wears the ring a button wears. A chosen option is deep oxblood leather with a gold foil check at its top
 * right; its words are the caller's to strike in [Scheme.foil]. With a [number], the wax seal of the key that picks it
 * sits on its top left corner, standing out past it, read out with it.
 */
@Composable
fun BookCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chosen: Boolean? = null,
    number: Int? = null,
    checks: Boolean = false,
    content: @Composable () -> Unit,
) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    val shape = MaterialTheme.shapes.medium
    val acting = when {
        chosen == null -> Modifier.clickable(presses, null, role = Role.Button, onClick = onClick)
        checks -> Modifier.toggleable(chosen, presses, null, role = Role.Checkbox) { onClick() }
        else -> Modifier.selectable(chosen, presses, null, role = Role.RadioButton, onClick = onClick)
    }
    val ground = when {
        chosen == true -> Brush.linearGradient(0f to scheme.selectedLight, LEATHER_MIDDLE to scheme.selected, 1f to scheme.selectedDeep)
        pressed -> SolidColor(scheme.band)
        else -> Brush.verticalGradient(listOf(scheme.vellum, scheme.panel))
    }
    val (edgeWidth, edge) = when {
        chosen == true -> Sizes.rule to scheme.selectedEdge
        focused -> Sizes.line to scheme.edge
        else -> Sizes.line to scheme.cardEdge
    }
    Box(modifier.heightIn(min = Sizes.fingertip).then(acting)) {
        Box(
            Modifier.matchParentSize()
                .focusRing(focused, shape, scheme.focus)
                .shadow(if (pressed) 0.dp else Sizes.lift, shape, ambientColor = scheme.shade, spotColor = scheme.shade)
                .clip(shape)
                .background(ground)
                .border(edgeWidth, edge, shape),
        )
        Box(Modifier.clip(shape)) { content() }
        if (chosen == true) {
            Icon(Glyph.Check.vector, null, Modifier.align(Alignment.TopEnd).padding(Sizes.near).size(Sizes.icon), tint = scheme.foil)
        }
        if (number != null) {
            Seal(
                number,
                Modifier.align(Alignment.TopStart).offset(-Sizes.sealOut, -Sizes.sealOut)
                    .border(Sizes.rule, scheme.parchment, CircleShape).padding(Sizes.rule),
                small = true,
            )
        }
    }
}

/** Where the light leaves the chosen leather for its middle, from its top left. */
private const val LEATHER_MIDDLE = 0.55f
