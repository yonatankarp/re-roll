package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The page a phone or a tablet reads on, and every screen not yet laid in the book: paper, lighter where the light falls. */
@Composable
fun Modifier.paper(): Modifier {
    val scheme = Palette
    return drawBehind {
        drawRect(scheme.parchment)
        drawRect(Brush.radialGradient(listOf(scheme.pageCentre, Color.Transparent), Offset(size.width / 2, size.height * LIGHT), size.maxDimension * REACH))
    }
}

/** How far down the page the light falls hardest, and how far its light reaches. */
private const val LIGHT = 0.4f
private const val REACH = 0.6f
