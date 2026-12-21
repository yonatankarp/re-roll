package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

/**
 * A printed plate: a painting ([content]) in a gilt moulding with a bevel, the light catching it from the top left, a
 * dark lip where it meets the painting, lifted a little off the page.
 */
@Composable
fun Plate(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val scheme = Palette
    val gilt = Brush.linearGradient(
        0f to scheme.giltLight, GILT_STEPS[0] to scheme.gilt, GILT_STEPS[1] to scheme.giltDeep, GILT_STEPS[2] to scheme.gilt, 1f to scheme.giltLight,
        start = Offset.Zero, end = Offset.Infinite,
    )
    Box(
        modifier.shadow(Sizes.lift, MOULDING, ambientColor = scheme.shade, spotColor = scheme.shade)
            .background(gilt, MOULDING)
            .padding(Sizes.moulding)
            .border(Sizes.line, scheme.giltDeep)
            .padding(Sizes.line)
            .clip(RoundedCornerShape(0)),
        content = content,
    )
}

/** Where the gilt's light and shade fall across the moulding, from its top left to its bottom right. */
private val GILT_STEPS = listOf(0.28f, 0.52f, 0.76f)

/** The moulding's corners, a little softened. */
private val MOULDING = RoundedCornerShape(Sizes.rule)
