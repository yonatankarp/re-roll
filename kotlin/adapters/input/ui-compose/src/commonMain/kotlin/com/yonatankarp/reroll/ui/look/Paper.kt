package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The parchment of the page: its colour, lit from the upper left and aged towards the lower right. */
fun Modifier.paper(): Modifier = background(Palette.parchment).drawBehind {
    val reach = maxOf(size.width, size.height)
    drawRect(Brush.radialGradient(listOf(Palette.glow, Color.Transparent), Offset(size.width * 0.2f, size.height * 0.1f), reach * 0.6f))
    drawRect(Brush.radialGradient(listOf(Palette.age, Color.Transparent), Offset(size.width * 0.85f, size.height * 0.9f), reach * 0.55f))
}
