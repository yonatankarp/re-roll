package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The parchment of the page: its colour with a sheen near its middle, lit from the upper left, aged to the lower right. */
@Composable
fun Modifier.paper(): Modifier {
    val scheme = Palette
    return background(scheme.parchment).drawBehind {
        val reach = maxOf(size.width, size.height)
        drawRect(Brush.radialGradient(listOf(scheme.sheen, Color.Transparent), Offset(size.width * 0.6f, size.height * 0.4f), reach * 0.4f))
        drawRect(Brush.radialGradient(listOf(scheme.glow, Color.Transparent), Offset(size.width * 0.2f, size.height * 0.1f), reach * 0.6f))
        drawRect(Brush.radialGradient(listOf(scheme.age, Color.Transparent), Offset(size.width * 0.85f, size.height * 0.9f), reach * 0.55f))
    }
}
