package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

/**
 * The ring a control wears while it has the keyboard's focus ([focused]): a line of [colour] following its [shape] a
 * small gap outside it, so it reads against the ground the control stands on whatever the control's own colour.
 */
fun Modifier.focusRing(focused: Boolean, shape: Shape, colour: Color): Modifier = drawWithContent {
    drawContent()
    if (focused) {
        val out = (Sizes.ringGap + Sizes.ring / 2).toPx()
        val outline = shape.createOutline(Size(size.width + out * 2, size.height + out * 2), layoutDirection, this)
        translate(-out, -out) { drawOutline(outline, colour, style = Stroke(Sizes.ring.toPx())) }
    }
}
