package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage

/** The colour a control is filled with: the one most of its pixels are, its label and border being thinner. */
fun SemanticsNodeInteraction.fill(): Color {
    val pixels = captureToImage().toPixelMap()
    return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
        .groupingBy { it }.eachCount().maxBy { it.value }.key
}
