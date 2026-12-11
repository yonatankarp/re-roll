package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * A button of the bar: a disc sunk into the leather with its [glyph], a fingertip across, read out as [description],
 * and a gilt disc while what it opens is [open]. One not [enabled] is faded, read out as unavailable and does nothing,
 * but keeps its place and the keyboard's focus; one with nothing to offer now ([unoffered], read out after its
 * name) is faded as if it were, and still pressed, to say why.
 */
@Composable
fun BarButton(
    glyph: Glyph,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    open: Boolean = false,
    enabled: Boolean = true,
    unoffered: String? = null,
) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val scheme = Palette
    val disc = when {
        open -> scheme.gold
        (pressed || focused) && enabled -> scheme.leather
        else -> scheme.leatherDeep
    }
    val faded = if (enabled && unoffered == null) 1f else FADED
    Box(
        modifier.focusRing(focused, CircleShape, scheme.focusDark)
            .size(Sizes.fingertip)
            .background(disc, CircleShape)
            .border(Sizes.line, if (focused) scheme.gold else scheme.leatherRing, CircleShape)
            .clickable(presses, indication = null) { if (enabled) onClick() }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                (if (open) OPEN else unoffered)?.let { stateDescription = it }
                if (!enabled) disabled()
                onClick { if (enabled) onClick(); enabled }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = (if (open) scheme.leather else scheme.leatherInk).copy(alpha = faded))
    }
}

/** What a bar button whose drawer or menu is open says of it. */
internal const val OPEN = "Open"

private const val FADED = 0.5f
