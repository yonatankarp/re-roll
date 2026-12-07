package com.yonatankarp.reroll.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Fades what it is on in over a quarter of a second each time [shown] changes, as a new page or painting comes, the
 * book's quiet turn. The platform's own setting to remove motion, where it gives one, finishes the fade at once.
 */
@Composable
fun Modifier.turnsIn(shown: Any?): Modifier {
    val seen = remember(shown) { Animatable(0f) }
    LaunchedEffect(shown) { seen.animateTo(1f, tween(TURN_MILLIS)) }
    return graphicsLayer { alpha = seen.value }
}

/** How long a page or a painting takes to come in. */
const val TURN_MILLIS = 250
