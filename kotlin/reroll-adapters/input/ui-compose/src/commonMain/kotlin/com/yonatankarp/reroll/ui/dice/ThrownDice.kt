package com.yonatankarp.reroll.ui.dice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Dice
import com.yonatankarp.reroll.ui.look.Dice.highest
import com.yonatankarp.reroll.ui.look.Dice.lowest
import com.yonatankarp.reroll.ui.look.Dice.plain
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlinx.coroutines.delay

/**
 * The dice [thrown] on the table for the player's own rolls, one under another: each die, drawn in the shape of its
 * sides, tumbles in and comes to rest on the face that counted, gilt on its highest face and dark on its lowest, with a
 * die rolled beside it and set aside drawn faint at its side; once at rest, what was rolled and how it came out are
 * written under it. A while after they come to rest they are put away ([onDone]). Where the system asks for less motion
 * ([LocalStill]) they are at rest from the first frame and put away sooner. A screen reader reads each roll out as the
 * dice come, in the journal's words. They take no press: whatever is pressed beneath them is pressed.
 */
@Composable
fun ThrownDice(thrown: List<Roll>, onDone: () -> Unit, modifier: Modifier = Modifier) {
    if (thrown.isEmpty()) return
    val still = LocalStill.current
    val tumble = remember(thrown) { Animatable(if (still) 1f else 0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(thrown) {
        if (!still) tumble.animateTo(1f, tween(TUMBLE_MILLIS, easing = LinearEasing))
        delay(if (still) STILL_REST_MILLIS else REST_MILLIS)
        done()
    }
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = thrown.joinToString(". ") { it.said }
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(Sizes.apart),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        thrown.forEach { roll -> roll.kept?.let { Throw(roll, it, tumble.value) } }
    }
}

/** One roll's die [kept], [thrown] of the way to rest, with the die set aside beside it and, at rest, its note under it. */
@Composable
private fun Throw(roll: Roll, kept: Roll.Kept, thrown: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            val left = 1 - thrown
            val shape = DieShape.of(kept.sides) ?: return@Row
            Die(
                kept.face, thrown, bodyOf(kept),
                Modifier.size(Dice.thrown).graphicsLayer {
                    scaleX = 1 + DROP * left * left
                    scaleY = scaleX
                },
                shape,
            )
            roll.setAside?.let { Die(it.face, thrown, bodyOf(it), Modifier.size(Dice.setAside).alpha(Dice.SET_ASIDE_ALPHA), shape) }
        }
        Note(roll, Modifier.alpha(if (thrown == 1f) 1f else 0f))
    }
}

/**
 * What was rolled and how it came out, on a slip of leather: the roll's label, then its arithmetic and the outcome's mark.
 * Drawn without a `Surface`, which would take the presses meant for what lies beneath.
 */
@Composable
private fun Note(roll: Roll, modifier: Modifier) {
    val shape = MaterialTheme.shapes.small
    Column(
        modifier.shadow(Sizes.cardLift, shape).background(Palette.leather, shape).padding(horizontal = Sizes.apart, vertical = Sizes.near / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(roll.label, style = MaterialTheme.typography.titleSmall, color = Palette.leatherInk)
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
            Text(roll.math, style = MaterialTheme.typography.bodyMedium, color = Palette.leatherInk)
            roll.mark?.let {
                Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.leatherInk)
                Text(it.word, style = MaterialTheme.typography.titleSmall, color = Palette.leatherInk)
            }
        }
    }
}

/** A die's colours by the face it shows: gilt on its highest, dark leather on its lowest, the cover's dark on any other. */
@Composable
internal fun bodyOf(die: Roll.Kept): Dice.Body = when (die.face) {
    die.sides -> Palette.highest
    1 -> Palette.lowest
    else -> Palette.plain
}

/** How long a die tumbles before it comes to rest, in milliseconds: well within the 900 a throw may take. */
private const val TUMBLE_MILLIS = 800

/** How long the dice stay at rest before they are put away, in milliseconds. */
private const val REST_MILLIS = 1_400L

/** How long the dice stay where the system asks for less motion, in milliseconds. */
private const val STILL_REST_MILLIS = 600L

/** How much larger a die is drawn as it is thrown, falling to its size as it comes to rest. */
private const val DROP = 0.3f
