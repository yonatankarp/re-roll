package com.yonatankarp.reroll.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.dice.D20
import com.yonatankarp.reroll.ui.dice.bodyOf
import com.yonatankarp.reroll.ui.dice.mark
import com.yonatankarp.reroll.ui.dice.said
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.slip
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * The [cues] of the last answer played over the board one after another, each over the [fighters] it names as [view]
 * places their squares, then put away ([onDone]): another fighter's d20 tumbling down between it and the one it rolled
 * at, or over it where it rolled at no one, with how it came out over that one; a blow's damage rising from the one it
 * landed on; a condition's word over the one that gained it. The player's own die is thrown on the table instead, so
 * only how it came out shows here. Where the system asks for less motion ([LocalStill]) nothing moves and each shows for
 * less time. A screen reader reads each out as it plays. They take no press.
 */
@Composable
internal fun Cues(cues: List<Cue>, fighters: List<Combat.Fighter>, view: Framing.View, onDone: () -> Unit) {
    if (cues.isEmpty()) return
    val still = LocalStill.current
    var playing by remember(cues) { mutableIntStateOf(0) }
    val shown = remember(cues) { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(cues) {
        cues.forEachIndexed { index, cue ->
            playing = index
            val pace = paceOf(cue)
            if (still) {
                shown.snapTo(1f)
                delay(minOf(pace, STILL_MILLIS).toLong())
            } else {
                shown.snapTo(0f)
                shown.animateTo(1f, tween(pace, easing = LinearEasing))
            }
        }
        done()
    }
    val cue = cues.getOrNull(playing) ?: return
    val middleOf = { id: ActorId? -> fighters.firstOrNull { it.id == id }?.square?.let { view.corner(it) + Offset(view.side / 2, view.side / 2) } }
    // A word or number stands over its token's head, rising as it plays.
    val over = { id: ActorId? -> middleOf(id)?.let { it - Offset(0f, view.side * (HEAD + Battle.CUE_RISE * shown.value)) } }
    when (cue) {
        is Cue.Rolled -> {
            val from = middleOf(cue.by)
            val kept = cue.roll.kept
            val landed = shown.value >= TUMBLE_SHARE
            if (!cue.roll.mine && kept != null && from != null) {
                val at = landingOf(from, middleOf(cue.at), view.side)
                D20(kept.face, (shown.value / TUMBLE_SHARE).coerceAtMost(1f), bodyOf(kept), Modifier.placedAt(at).size(Battle.cueDie))
            }
            Read(cue.roll.said)
            if (landed) cue.roll.mark?.let { mark -> over(cue.at ?: cue.by)?.let { Slip(mark.word, it, Palette.parchment) } }
        }
        is Cue.Hurt -> {
            Read(cue.said)
            over(cue.fighter)?.let { Slip("−${cue.amount}", it, Battle.health, MaterialTheme.typography.titleLarge) }
        }
        is Cue.Gained -> {
            Read(cue.said)
            over(cue.fighter)?.let { Slip(cue.condition, it, Palette.parchment) }
        }
    }
}

/**
 * Where a die rolled [from] a fighter's middle lands: halfway to the middle of the one it was rolled at ([target]), or a
 * square of [side] over the roller where it was rolled at no one on the board.
 */
internal fun landingOf(from: Offset, target: Offset?, side: Float): Offset = target?.let { (from + it) / 2f } ?: (from - Offset(0f, side))

/** [said] read out by a screen reader as it changes, drawing nothing. */
@Composable
private fun Read(said: String) {
    Box(Modifier.semantics {
        contentDescription = said
        liveRegion = LiveRegionMode.Polite
    })
}

/** [text] in [colour] on a dark slip whose middle stands at [at]. */
@Composable
private fun Slip(text: String, at: Offset, colour: Color, style: TextStyle = MaterialTheme.typography.labelLarge) {
    Text(
        text,
        Modifier.placedAt(at).background(Palette.slip, MaterialTheme.shapes.small).padding(horizontal = Sizes.near, vertical = Sizes.near / 4),
        style = style,
        color = colour,
        softWrap = false,
    )
}

/** This placed with its middle at [at], whatever size it takes. */
private fun Modifier.placedAt(at: Offset): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, placeable.height) {
        placeable.place((at.x - placeable.width / 2f).roundToInt(), (at.y - placeable.height / 2f).roundToInt())
    }
}

/** How long [cue] plays, in milliseconds. */
private fun paceOf(cue: Cue): Int = when (cue) {
    is Cue.Rolled -> ROLLED_MILLIS
    is Cue.Hurt -> HURT_MILLIS
    is Cue.Gained -> GAINED_MILLIS
}

/** How long a roll plays: the die tumbling down, then how it came out, within the mocks' 900ms for a die. */
private const val ROLLED_MILLIS = 900

/** How long a blow's damage plays. */
private const val HURT_MILLIS = 650

/** How long a condition gained plays. */
private const val GAINED_MILLIS = 550

/** The most any one shows where the system asks for less motion. */
private const val STILL_MILLIS = 600

/** How far over a token's middle its head is, as a share of a square. */
private const val HEAD = 0.5f

/** How much of a roll's time its die tumbles before it lands. */
private const val TUMBLE_SHARE = 0.55f
