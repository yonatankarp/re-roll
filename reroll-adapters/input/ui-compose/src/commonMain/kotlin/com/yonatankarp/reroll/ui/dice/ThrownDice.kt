package com.yonatankarp.reroll.ui.dice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Dice
import com.yonatankarp.reroll.ui.look.Dice.highest
import com.yonatankarp.reroll.ui.look.Dice.lowest
import com.yonatankarp.reroll.ui.look.Dice.plain
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * The dice [thrown] on the table for the player's own rolls, one under another: each die, drawn in the shape of its
 * sides, tumbles in and comes to rest on its natural roll, which it keeps, gilt on its highest face and dark on its
 * lowest, with a die rolled beside it and set aside drawn faint at its side; then what was added flies onto it and the
 * sum beside it counts up to the total ("13 + 6 = 19"); then the DM's one line of how it came out shows on a pill, with
 * the sum after it, coloured and marked by how it came out for the party ([Roll.verdict]). The pills stand under the
 * dice where they cover none of the [tokens] nor the [controls] given, in the frame [modifier] gives them; else as near
 * as they cover no control; else under the dice. A while after they come to rest they are put away ([onDone]). Where
 * the system asks for less motion ([LocalStill]) the end frame shows from the first and they are put away sooner. A
 * screen reader reads each roll's line and sum as the dice come. They take no press: whatever is pressed beneath them
 * is pressed.
 */
@Composable
fun ThrownDice(thrown: List<Roll>, onDone: () -> Unit, modifier: Modifier = Modifier, tokens: List<Rect> = emptyList(), controls: List<Rect> = emptyList()) {
    if (thrown.isEmpty()) return
    val still = LocalStill.current
    val tumble = remember(thrown) { Animatable(if (still) 1f else 0f) }
    val rise = remember(thrown) { Animatable(if (still) 1f else 0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(thrown) {
        if (!still) {
            tumble.animateTo(1f, tween(TUMBLE_MILLIS, easing = LinearEasing))
            rise.animateTo(1f, tween(RISE_MILLIS, easing = LinearEasing))
        }
        delay(if (still) STILL_REST_MILLIS else REST_MILLIS)
        done()
    }
    val step = with(LocalDensity.current) { Sizes.near.toPx() }
    Layout(
        content = {
            Column(
                Modifier.clearAndSetSemantics {
                    contentDescription = thrown.joinToString(" ") { it.read }
                    liveRegion = LiveRegionMode.Polite
                },
                verticalArrangement = Arrangement.spacedBy(Sizes.apart),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                thrown.forEach { roll -> roll.kept?.let { Throw(roll, it, tumble.value, rise.value) } }
            }
            Column(
                // Read out with the dice, so only found by its tag.
                Modifier.clearAndSetSemantics { testTag = PILLS }.alpha(if (rise.value == 1f) 1f else 0f),
                verticalArrangement = Arrangement.spacedBy(Sizes.near),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                thrown.forEach { roll -> Pill(roll) }
            }
        },
        modifier = modifier,
    ) { (dice, pills), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val diceDrawn = dice.measure(loose)
        val pillsDrawn = pills.measure(loose)
        val gap = step.roundToInt()
        val width = maxOf(constraints.minWidth, diceDrawn.width, pillsDrawn.width)
        val height = maxOf(constraints.minHeight, diceDrawn.height + gap + pillsDrawn.height)
        layout(width, height) {
            val diceAt = IntOffset((width - diceDrawn.width) / 2, (height - diceDrawn.height - gap - pillsDrawn.height) / 2)
            diceDrawn.place(diceAt)
            val under = Offset((width - pillsDrawn.width) / 2f, (diceAt.y + diceDrawn.height + gap).toFloat())
            val diceRect = Rect(diceAt.toOffset(), Size(diceDrawn.width.toFloat(), diceDrawn.height.toFloat()))
            val frame = Size(width.toFloat(), height.toFloat())
            val pillSize = Size(pillsDrawn.width.toFloat(), pillsDrawn.height.toFloat())
            pillsDrawn.place(pillAt(frame, pillSize, under, controls + diceRect, tokens, step).round())
        }
    }
}

/**
 * One roll's die [kept], [thrown] of the way to rest and [risen] of the way to its total, with the die set aside beside
 * it, what was added flying onto it, and the sum beside them counting up to the total until the pill takes it.
 */
@Composable
private fun Throw(roll: Roll, kept: Roll.Kept, thrown: Float, risen: Float) {
    val rise = Rise.of(kept.face, roll.total, risen)
    val added = roll.bonus?.takeIf { it != 0 }
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        val left = 1 - thrown
        val shape = DieShape.of(kept.sides) ?: return@Row
        Box {
            Die(
                kept.face, thrown, bodyOf(kept),
                Modifier.size(Dice.thrown).graphicsLayer {
                    scaleX = 1 + DROP * left * left
                    scaleY = scaleX
                },
                shape,
            )
            // What was added flies in from above and behind the die, and is gone as it lands.
            if (added != null && thrown == 1f && rise.flown < 1f) {
                val away = 1 - rise.flown
                Slip(signed(added), Modifier.align(Alignment.TopStart).offset(-Dice.flight * away, -Dice.flight * away))
            }
        }
        roll.setAside?.let { Die(it.face, thrown, bodyOf(it), Modifier.size(Dice.setAside).alpha(Dice.SET_ASIDE_ALPHA), shape) }
        // Held in its place once the pill takes the sum, so the dice do not move.
        if (added != null) Slip(sum(kept.face, added, rise.written), Modifier.alpha(if (rise.flown == 1f && risen < 1f) 1f else 0f))
    }
}

/** A little leather slip of figures beside the die: the bonus flying in, then the sum counting. */
@Composable
private fun Slip(figures: String, modifier: Modifier) {
    val shape = MaterialTheme.shapes.small
    Text(
        figures, modifier.background(Palette.leather, shape).padding(horizontal = Sizes.near, vertical = Sizes.near / 2),
        style = MaterialTheme.typography.bodyMedium, color = Palette.leatherInk,
    )
}

/**
 * How the roll came out, as the DM says it ([Roll.said]), none where nothing is said, then its sum where something was
 * added, on a pill of the treasure card's and the letter's paper, rimmed, worded and marked by its verdict as the
 * journal marks the same outcome, the mark beside the words so the colour is never the only cue, and a Critical Hit
 * ringed in gilt with a glow round it. Drawn without a `Surface`, which would take the presses meant for what lies
 * beneath.
 */
@Composable
internal fun Pill(roll: Roll, modifier: Modifier = Modifier) {
    val said = roll.said ?: return
    val pill = roll.verdict.pill(Palette)
    val shape = CircleShape
    val halo = pill.halo?.let { Modifier.background(it.glow, shape).padding(Dice.glowWidth).background(it.ring, shape).padding(Dice.ringWidth) } ?: Modifier
    Row(
        modifier.widthIn(max = Dice.pillWidth).then(halo).background(Palette.panel, shape).border(Sizes.line, pill.rim, shape)
            .padding(horizontal = Sizes.apart, vertical = Sizes.near),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        roll.glyph?.let { Icon(it.vector, null, Modifier.size(Sizes.icon), tint = pill.mark) }
        Text(said, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge, color = pill.words)
        roll.added?.let { added -> Text(sum(roll.kept?.face, added, roll.total), style = MaterialTheme.typography.bodyMedium, color = pill.words) }
    }
}

/** What was added to the die that counted, none where nothing was. */
private val Roll.added: Int? get() = bonus?.takeIf { it != 0 && kept != null }

/** A number added, with its sign: "+6", "−2". */
private fun signed(added: Int): String = if (added < 0) "−${-added}" else "+$added"

/** A sum as it is written after the die: "13 + 6 = 19", "11 − 2 = 9". */
private fun sum(face: Int?, added: Int, total: Int?): String = "$face ${if (added < 0) "− ${-added}" else "+ $added"} = $total"

/** The roll read out as one: the DM's line, then the die, what was added and the total, where something was. */
private val Roll.read: String
    get() = listOfNotNull(said, added?.let { "${sum(kept?.face, it, total)}." }).joinToString(" ")

/** The tag the pills are found by in tests, as they are read out with the dice. */
internal const val PILLS = "pills"

/** A die's colours by the face it shows: gilt on its highest, dark leather on its lowest, the cover's dark on any other. */
@Composable
internal fun bodyOf(die: Roll.Kept): Dice.Body = when (die.face) {
    die.sides -> Palette.highest
    1 -> Palette.lowest
    else -> Palette.plain
}

/** How long a die tumbles before it comes to rest, in milliseconds: well within the 900 a throw may take. */
private const val TUMBLE_MILLIS = 800

/** How long the total takes to rise out of the roll once the die is at rest, in milliseconds. */
private const val RISE_MILLIS = 600

/** How long the dice stay at rest before they are put away, in milliseconds. */
private const val REST_MILLIS = 1_400L

/** How long the dice stay where the system asks for less motion, in milliseconds. */
private const val STILL_REST_MILLIS = 600L

/** How much larger a die is drawn as it is thrown, falling to its size as it comes to rest. */
private const val DROP = 0.3f
