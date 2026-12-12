package com.yonatankarp.reroll.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.yonatankarp.reroll.ui.look.LocalStill

/**
 * Fades what it is on in over a quarter of a second each time [shown] changes, as a new page or painting comes, the
 * book's quiet turn. Where the system asks for less motion ([LocalStill]), it is whole from the first frame.
 */
@Composable
fun Modifier.turnsIn(shown: Any?): Modifier = turnedBy(turnOf(shown))

/** How far [shown] has come in, from nothing to whole (1) over the book's quiet turn, begun afresh as it changes. */
@Composable
fun turnOf(shown: Any?): Animatable<Float, AnimationVector1D> {
    val still = LocalStill.current
    val seen = remember(shown) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(shown) { seen.animateTo(1f, tween(TURN_MILLIS)) }
    return seen
}

/** Fades what it is on in as far as [turn] has come. */
fun Modifier.turnedBy(turn: Animatable<Float, AnimationVector1D>): Modifier = graphicsLayer { alpha = turn.value }

/** How long a page or a painting takes to come in. */
const val TURN_MILLIS = 250
