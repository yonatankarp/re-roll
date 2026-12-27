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
 * sides, tumbles in and comes to rest on its natural roll, gilt on its highest face and dark on its lowest, with a die
 * rolled beside it and set aside drawn faint at its side; then what was added flies onto it and its face counts up to
 * the total, the sum ("13 + 6") small beside it; then the DM's one line of how it came out shows on a pill under it,
 * coloured by how it came out for the party ([Roll.verdict]). A while after they come to rest they are put away ([onDone]). Where the system asks
 * for less motion ([LocalStill]) the end frame shows from the first and they are put away sooner. A screen reader reads
 * each roll's line and sum as the dice come. They take no press: whatever is pressed beneath them is pressed.
 */
@Composable
fun ThrownDice(thrown: List<Roll>, onDone: () -> Unit, modifier: Modifier = Modifier) {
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
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = thrown.joinToString(" ") { it.read }
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(Sizes.apart),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        thrown.forEach { roll -> roll.kept?.let { Throw(roll, it, tumble.value, rise.value) } }
    }
}

/**
 * One roll's die [kept], [thrown] of the way to rest and [risen] of the way to its total, with the die set aside beside
 * it, the sum beside them once what was added has flown onto the die, and, once the total is reached, the pill under it.
 */
@Composable
private fun Throw(roll: Roll, kept: Roll.Kept, thrown: Float, risen: Float) {
    val rise = Rise.of(kept.face, roll.total, risen)
    val added = roll.bonus?.takeIf { it != 0 }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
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
                    shape, rise.written,
                )
                // What was added flies in from above and behind the die, and is gone as it lands.
                if (added != null && thrown == 1f && rise.flown < 1f) {
                    val away = 1 - rise.flown
                    Slip(signed(added), Modifier.align(Alignment.TopStart).offset(-Dice.flight * away, -Dice.flight * away))
                }
            }
            roll.setAside?.let { Die(it.face, thrown, bodyOf(it), Modifier.size(Dice.setAside).alpha(Dice.SET_ASIDE_ALPHA), shape) }
            if (added != null) Slip("${kept.face} ${spaced(added)}", Modifier.alpha(if (rise.flown == 1f) 1f else 0f))
        }
        Pill(roll, Modifier.alpha(if (risen == 1f) 1f else 0f))
    }
}

/** A little leather slip of figures beside the die: the bonus flying in, then the sum. */
@Composable
private fun Slip(figures: String, modifier: Modifier) {
    val shape = MaterialTheme.shapes.small
    Text(
        figures, modifier.background(Palette.leather, shape).padding(horizontal = Sizes.near, vertical = Sizes.near / 2),
        style = MaterialTheme.typography.bodyMedium, color = Palette.leatherInk,
    )
}

/**
 * How the roll came out, as the DM says it ([Roll.said]), none where nothing is said, on a pill coloured by its verdict, with its mark beside the words so
 * the colour is never the only cue. Drawn without a `Surface`, which would take the presses meant for what lies beneath.
 */
@Composable
private fun Pill(roll: Roll, modifier: Modifier) {
    val said = roll.said ?: return
    val pill = roll.verdict.pill(Palette)
    val shape = CircleShape
    val halo = pill.halo?.let { Modifier.background(it, shape).padding(Dice.verdictHalo) } ?: Modifier
    Row(
        modifier.widthIn(max = Dice.verdictWidth).then(halo).background(pill.fill, shape).border(Dice.verdictRim, pill.rim, shape)
            .padding(horizontal = Sizes.apart, vertical = Sizes.near),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        roll.verdict.glyph?.let { Icon(it.vector, null, Modifier.size(Sizes.icon), tint = pill.mark) }
        Text(said, style = MaterialTheme.typography.bodyLarge, color = pill.words)
    }
}

/** A number added, with its sign: "+6", "−2". */
private fun signed(added: Int): String = if (added < 0) "−${-added}" else "+$added"

/** A number added, as a sum writes it after the die: "+ 6", "− 2". */
private fun spaced(added: Int): String = if (added < 0) "− ${-added}" else "+ $added"

/** The roll read out as one: the DM's line, then the die, what was added and the total, where something was. */
private val Roll.read: String
    get() = listOfNotNull(said, bonus?.takeIf { it != 0 }?.let { "${kept?.face} ${spaced(it)} = $total." }).joinToString(" ")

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
