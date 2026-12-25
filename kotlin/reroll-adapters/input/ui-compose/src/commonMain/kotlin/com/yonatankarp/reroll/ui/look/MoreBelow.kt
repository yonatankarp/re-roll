package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Words that [scroll] on past their foot fade out into the page there, so a line cut short reads as more to come
 * rather than as words clipped; once scrolled to the end they stand whole.
 */
fun Modifier.fadedWhereMore(scroll: ScrollState): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.canScrollForward) {
            val fade = Sizes.wide.toPx() * 2
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = size.height - fade, endY = size.height), blendMode = BlendMode.DstOut)
        }
    }
