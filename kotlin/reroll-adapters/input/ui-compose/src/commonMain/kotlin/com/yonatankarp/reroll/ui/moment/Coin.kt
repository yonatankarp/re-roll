package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** A gold coin, drawn beside money: a disc of the bar's gold edged in the card's border. It says nothing to a screen reader. */
@Composable
fun Coin(modifier: Modifier = Modifier) {
    val gold = Palette.leatherGold
    val edge = Palette.edge
    Canvas(modifier.size(Sizes.coin)) {
        val rim = Sizes.rule.toPx()
        drawCircle(gold, radius = size.minDimension / 2 - rim / 2)
        drawCircle(edge, radius = size.minDimension / 2 - rim / 2, style = Stroke(rim))
        drawCircle(edge, radius = size.minDimension / 3, style = Stroke(rim / 2))
    }
}
