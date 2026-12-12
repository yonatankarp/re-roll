package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage

/** The colour a control is filled with: the one most of its pixels are, its label and border being thinner. */
fun SemanticsNodeInteraction.fill(): Color {
    val pixels = captureToImage().toPixelMap()
    return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
        .groupingBy { it }.eachCount().maxBy { it.value }.key
}

/** Every colour a control is drawn in, pixel by pixel. */
fun SemanticsNodeInteraction.colours(): Set<Color> {
    val pixels = captureToImage().toPixelMap()
    return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }.toSet()
}

/** Whether what is drawn is dark on the whole: its pixels' mean luminance below the middle. */
fun SemanticsNodeInteraction.isDark(): Boolean {
    val pixels = captureToImage().toPixelMap()
    val luminances = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y].luminance() } }
    return luminances.average() < HALFWAY
}

private const val HALFWAY = 0.5
