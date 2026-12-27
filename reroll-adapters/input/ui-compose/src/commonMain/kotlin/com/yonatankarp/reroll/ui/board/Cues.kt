package com.yonatankarp.reroll.ui.board

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.dice.Die
import com.yonatankarp.reroll.ui.dice.bodyOf
import com.yonatankarp.reroll.ui.dice.mark
import com.yonatankarp.reroll.ui.dice.readOut
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.route
import com.yonatankarp.reroll.ui.look.Battle.slip
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The [cues] of the last answer played over the board one after another, [from] the one at that place, each over the [fighters] it names as [view]
 * places their squares, each told to [onPlaying] by its place as it begins, then put away ([onDone]): another fighter's
 * d20 tumbling down between it and the one it rolled at, or over it where it rolled at no one, with how it came out over
 * that one; a blow's damage rising from the one it landed on, a heal's points, "Down!", a condition's word, a save
 * resisted, a legendary action or Legendary Resistance over the one it names; a glow round a fighter casting a spell,
 * taking a legendary action or rising again, with who rose across the board, an attack lost told across it, the lair's shadow round the board; and a banner across the board as the fight begins, with
 * who is surprised, ends, or its lair acts. The player's own die is thrown on the table instead, so only how it came out
 * shows here; the turn passing and a step show on the tokens themselves. Where the system asks for less motion
 * ([LocalStill]) nothing moves and each shows for less time. A screen reader reads each out as it plays, in the system's
 * words where it gives them, an attack's words across the board at [captionAt], clear of the zooms. They take no press.
 */
@Composable
internal fun Cues(play: CuesPlaying, fighters: List<Combat.Fighter>, view: Framing.View, onPlaying: (Int) -> Unit, onDone: () -> Unit, captionAt: Alignment) {
    val cues = play.cues
    if (cues.isEmpty()) return
    val still = LocalStill.current
    val shown = play.shown
    val done by rememberUpdatedState(onDone)
    val begins by rememberUpdatedState(onPlaying)
    LaunchedEffect(play) {
        // A board drawn again goes on from the cue that was playing.
        cues.withIndex().drop(play.playing).forEach { (index, cue) ->
            play.playing = index
            begins(index)
            val pace = paceOf(cue)
            if (still) {
                shown.snapTo(1f)
                delay(minOf(stillPaceOf(cue) ?: pace, STILL_MILLIS).toLong())
            } else {
                shown.snapTo(0f)
                shown.animateTo(1f, tween(pace, easing = LinearEasing))
            }
        }
        done()
    }
    val cue = play.cue ?: return
    val side = view.side
    val nameOf = { id: ActorId -> fighters.firstOrNull { it.id == id }?.name }
    val middleOf = { id: ActorId? -> fighters.firstOrNull { it.id == id }?.square?.let { view.corner(it) + Offset(side / 2, side / 2) } }
    // A word or number stands over its token's head, rising as it plays.
    val over = { id: ActorId? -> middleOf(id)?.let { it - Offset(0f, side * (HEAD + Battle.CUE_RISE * shown.value)) } }
    val rising: @Composable (ActorId, String, Color) -> Unit = { id, text, colour -> over(id)?.let { Slip(text, it, colour) } }
    val glowing: @Composable (ActorId, Color) -> Unit = { id, colour -> middleOf(id)?.let { Glow(it, side, colour, shown.value) } }
    when (cue) {
        is Cue.Rolled -> {
            val from = middleOf(cue.by)
            val kept = cue.roll.kept
            val landed = shown.value >= TUMBLE_SHARE
            if (!cue.roll.mine && kept != null && from != null) {
                val at = landingOf(from, middleOf(cue.at), side)
                Die(kept.face, (shown.value / TUMBLE_SHARE).coerceAtMost(1f), bodyOf(kept), Modifier.placedAt(at).size(Battle.cueDie))
            }
            play.flightOf(fighters, view, still)?.let { Missile(it) }
            Read(cue.roll.readOut)
            cue.attack?.let { attack -> nameOf(cue.by)?.let { by -> Caption(listOfNotNull(by, ATTACKS, cue.at?.let(nameOf), WITH, attack.name).joinToString(" "), captionAt) } }
            if (landed) cue.roll.mark?.let { mark -> over(cue.at ?: cue.by)?.let { Slip(mark.word, it, Palette.parchment) } }
        }
        is Cue.Hurt -> {
            Read(cue.said)
            over(cue.fighter)?.let { Slip("−${cue.amount}", it, Battle.health, MaterialTheme.typography.titleLarge) }
            // The dice the attack rolled for the blow, and what they came to, under the one it landed on.
            cue.dice?.let { dice -> middleOf(cue.fighter)?.let { Slip("$dice = ${cue.amount}", it + Offset(0f, side * UNDER), Palette.parchment) } }
        }
        is Cue.Healed -> {
            Read(cue.said)
            over(cue.fighter)?.let { Slip("+${cue.amount}", it, Battle.healed, MaterialTheme.typography.titleLarge) }
        }
        is Cue.Down -> {
            Read(cue.said)
            rising(cue.fighter, FALLEN, Battle.health)
        }
        // Brought back: a heal's glow swelling round the one risen, which less motion leaves out, and who rose across the board.
        is Cue.Rose -> {
            Read(cue.said)
            if (!still) middleOf(cue.fighter)?.let { Glow(it, side, Battle.healed, shown.value, Modifier.testTag(RISING)) }
            nameOf(cue.fighter)?.let { Caption("$it $RISES", captionAt) }
        }
        is Cue.Lost -> {
            Read(cue.said)
            nameOf(cue.fighter)?.let { Caption("$it$ATTACK_LOST", captionAt) }
        }
        is Cue.Gained -> {
            Read(cue.said)
            rising(cue.fighter, cue.condition, Palette.parchment)
        }
        is Cue.Resisted -> {
            Read(cue.said)
            rising(cue.fighter, "$RESISTS ${cue.what}", Palette.parchment)
        }
        is Cue.Cast -> {
            (cue.said ?: nameOf(cue.fighter)?.let { "$it $CASTS" })?.let { Read(it) }
            glowing(cue.fighter, Battle.castGlow)
        }
        is Cue.Legendary -> {
            Read(cue.said)
            glowing(cue.fighter, Battle.legendaryGlow)
            rising(cue.fighter, cue.action, Battle.legendaryGlow)
        }
        is Cue.LegendaryResistance -> {
            Read(cue.said)
            rising(cue.fighter, "$LEGENDARY_RESISTANCE (${cue.left} left)", Battle.legendaryGlow)
        }
        is Cue.Began -> {
            // A side surprised is told after the start, in the second half of its time; with less motion both at once.
            val surprise = cue.surprised?.let(::surprisedWords)
            val words = when {
                surprise == null -> ROLL_FOR_INITIATIVE
                still -> "$ROLL_FOR_INITIATIVE\n$surprise"
                shown.value >= HALF -> surprise
                else -> ROLL_FOR_INITIATIVE
            }
            Read(listOfNotNull(ROLL_FOR_INITIATIVE, surprise).joinToString(" "))
            Banner(words, shown.value)
        }
        is Cue.Ended -> {
            val words = endedWords(cue.outcome)
            Read(words)
            Banner(words, shown.value)
        }
        is Cue.Lair -> {
            Read(cue.said)
            Shadow(shown.value)
            Banner("$LAIR_ACTION: ${cue.action}", shown.value)
        }
        // The turn passing and a step are drawn by the tokens themselves, the turn's ring and the token's square.
        is Cue.Turned -> nameOf(cue.fighter)?.let { Read("$it$TURNS") }
        is Cue.Moved -> {
            nameOf(cue.fighter)?.let { Read("$it $MOVES") }
            // With less motion the walker stands on its last square at once, the way it walked drawn behind it.
            if (still && cue.route.size > 1) Walked(cue.route, view)
        }
    }
}

/**
 * Where a die rolled [from] a fighter's middle lands: halfway to the middle of the one it was rolled at ([target]), or a
 * square of [side] over the roller where it was rolled at no one on the board.
 */
internal fun landingOf(from: Offset, target: Offset?, side: Float): Offset = target?.let { (from + it) / 2f } ?: (from - Offset(0f, side))

/** What a banner says of the side [surprised] as a fight begins. */
private fun surprisedWords(surprised: Cue.Surprised): String = when (surprised) {
    Cue.Surprised.Party -> SURPRISED
    Cue.Surprised.Foes -> CAUGHT_BY_SURPRISE
}

/** What a banner says of a fight ended as [outcome] says. */
private fun endedWords(outcome: Cue.Outcome): String = when (outcome) {
    Cue.Outcome.Victory -> VICTORY
    Cue.Outcome.Defeat -> DEFEAT
    Cue.Outcome.Over -> THE_FIGHT_IS_OVER
}

/**
 * [words] across the board on a dark slip, at its top or its foot ([at]), who does what while an attack plays: wrapped to
 * two lines where one is too narrow, as on a phone, and cut short only past them.
 */
@Composable
private fun Caption(words: String, at: Alignment) {
    Box(Modifier.fillMaxSize().padding(Sizes.near), contentAlignment = at) {
        Text(
            words,
            Modifier.background(Palette.slip, CircleShape).padding(horizontal = Sizes.margin, vertical = Sizes.near / 2),
            style = MaterialTheme.typography.bodyLarge,
            color = Palette.parchment,
            textAlign = TextAlign.Center,
            maxLines = Battle.CAPTION_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The dashed way a token walked along [route], through the middle of each square as [view] places it. */
@Composable
private fun Walked(route: List<Combat.Square>, view: Framing.View) {
    val colour = Palette.route
    Canvas(Modifier.fillMaxSize()) {
        val half = Offset(view.side / 2, view.side / 2)
        val way = Path().apply {
            route.forEachIndexed { index, square ->
                val at = view.corner(square) + half
                if (index == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
            }
        }
        val dash = Battle.dash.toPx()
        drawPath(way, colour, style = Stroke(Battle.routeLine.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
    }
}

/** An arrow or a spell's bolt in [flight], drawn as the old board drew it, and read out as nothing. */
@Composable
private fun Missile(flight: CuesPlaying.Flight) {
    Canvas(Modifier.fillMaxSize().testTag(MISSILE)) {
        when (flight.style) {
            Cue.Rolled.Attack.Style.Spell -> {
                val radius = Battle.bolt.toPx() / 2
                val glow = radius + Battle.boltGlowReach.toPx()
                val shine = { alpha: Float -> Battle.boltGlow.copy(alpha = alpha) }
                drawCircle(Brush.radialGradient(*GLOW.map { (at, alpha) -> at to shine(alpha) }.toTypedArray(), center = flight.at, radius = glow), glow, flight.at)
                drawCircle(
                    Brush.radialGradient(0f to Battle.boltHeart, BOLT_HEART to Battle.boltHeart, BOLT_RIM to Battle.boltRim, 1f to Battle.boltFade, center = flight.at, radius = radius),
                    radius, flight.at,
                )
            }
            else -> rotate(flight.angle * DEGREES, flight.at) {
                val length = Battle.arrowLength.toPx()
                val shaft = Battle.arrowShaftWidth.toPx()
                val tail = flight.at - Offset(length / 2, 0f)
                val tip = tail + Offset(length * ARROW_WOOD, 0f)
                drawLine(Battle.arrowShaft, tail, tip, shaft)
                drawLine(Battle.arrowHead, tip, tail + Offset(length, 0f), shaft)
                val head = Path().apply {
                    moveTo(tail.x + length + shaft * 2, tail.y)
                    lineTo(tail.x + length - shaft, tail.y - shaft * 5 / 3)
                    lineTo(tail.x + length - shaft, tail.y + shaft * 5 / 3)
                    close()
                }
                drawPath(head, Battle.arrowHead)
            }
        }
    }
}

/** [said] read out by a screen reader as it changes, drawing nothing. */
@Composable
private fun Read(said: String) {
    Box(
        Modifier.semantics {
            contentDescription = said
            liveRegion = LiveRegionMode.Polite
        },
    )
}

/** [text] in [colour] on a dark slip whose middle stands at [at]. */
@Composable
private fun Slip(text: String, at: Offset, colour: Color, style: TextStyle = MaterialTheme.typography.titleSmall) {
    Text(
        text,
        Modifier.placedAt(at).background(Palette.slip, MaterialTheme.shapes.small).padding(horizontal = Sizes.near, vertical = Sizes.near / 4),
        style = style,
        color = colour,
        softWrap = false,
    )
}

/** A glow of [colour] round the token whose middle stands at [at], a square of [side] across, swelling and fading as it plays ([shown]). */
@Composable
private fun Glow(at: Offset, side: Float, colour: Color, shown: Float, modifier: Modifier = Modifier) {
    val across = with(LocalDensity.current) { (side * Battle.GLOW_SHARE).toDp() }
    Box(
        modifier.placedAt(at).size(across).alpha(1f - shown)
            .background(Brush.radialGradient(listOf(colour, colour.copy(alpha = 0f))), CircleShape),
    )
}

/** The lair's shadow closing in round the board's edges and lifting as it plays ([shown]). */
@Composable
private fun Shadow(shown: Float) {
    Box(
        Modifier.fillMaxSize().alpha(1f - abs(shown * 2 - 1))
            .background(Brush.radialGradient(listOf(Color.Transparent, Battle.lairShadow))),
    )
}

/** [words] across the middle of the board on a dark slip, coming in as it plays ([shown]). */
@Composable
private fun Banner(words: String, shown: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            words,
            Modifier.alpha((shown / BANNER_IN_SHARE).coerceAtMost(1f)).background(Palette.slip, MaterialTheme.shapes.medium)
                .padding(horizontal = Sizes.margin, vertical = Sizes.near),
            style = MaterialTheme.typography.headlineMedium,
            color = Palette.parchment,
            textAlign = TextAlign.Center,
        )
    }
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
    // An attack lost takes the time of the roll it stands for, a rising that of a heal.
    is Cue.Rolled, is Cue.Lost -> ROLLED_MILLIS
    is Cue.Hurt, is Cue.Healed, is Cue.Rose -> HURT_MILLIS
    is Cue.Gained, is Cue.Resisted -> GAINED_MILLIS
    is Cue.Down -> DOWN_MILLIS
    is Cue.Began -> if (cue.surprised == null) BANNER_MILLIS else BANNER_MILLIS * 2
    is Cue.Ended -> ENDED_MILLIS
    is Cue.Lair -> BANNER_MILLIS
    is Cue.Cast -> STEP_MILLIS
    // A walk takes a square at a time, up to its most; a step with no route plays as a spell's glow does.
    is Cue.Moved -> if (cue.route.size > 1) minOf((cue.route.size - 1) * WALK_SQUARE_MILLIS, WALK_MILLIS) else STEP_MILLIS
    is Cue.Turned -> TURNED_MILLIS
    is Cue.Legendary, is Cue.LegendaryResistance -> LEGENDARY_MILLIS
}

/** How long [cue] plays where the system asks for less motion, where it is not the least of its own time and the most any shows. */
private fun stillPaceOf(cue: Cue): Int? = (cue as? Cue.Moved)?.takeIf { it.route.size > 1 }?.let { WALK_STILL_MILLIS }

/**
 * How much of a bolt is white at its heart, and where its violet rim lies, as shares of its radius: the old CSS
 * gradient's 25% and 45% measured to the corner of its 22px box (15.6px), so 3.9px and 7px of its 11px radius.
 */
private const val BOLT_HEART = 0.35f
private const val BOLT_RIM = 0.64f

/**
 * A bolt's glow, as the old box-shadow of 18px blur and 8px spread at 0.6 falls off: its alpha at each share of the way
 * out, 0.6 near the middle, half that at the spread's edge (19px of 37), nothing by the blur's end.
 */
private val GLOW = listOf(0f to 0.6f, 0.27f to 0.6f, 0.51f to 0.3f, 1f to 0f)

/** How much of an arrow is its wooden shaft, the rest its steel. */
private const val ARROW_WOOD = 0.8f

/** Degrees in a radian. */
private const val DEGREES = (180 / kotlin.math.PI).toFloat()

/** How long a walk takes over each square of its route. */
private const val WALK_SQUARE_MILLIS = 60

/** The longest a walk takes, however far. */
private const val WALK_MILLIS = 600

/** How long a walk's way shows behind the walker where the system asks for less motion. */
private const val WALK_STILL_MILLIS = 400

/** How far under a token's middle the dice of a blow stand, as a share of a square. */
private const val UNDER = 0.85f

/** The tag of the glow round a fighter rising again. */
internal const val RISING = "rising"

/** The tag of a missile in flight. */
internal const val MISSILE = "missile"

/** What the words over an attack say between the attacker and the one it attacks. */
internal const val ATTACKS = "attacks"

/** What the words over an attack say before what it is made with. */
internal const val WITH = "with"

/** How long a roll plays: the die tumbling down, then how it came out, within the mocks' 900ms for a die. */
private const val ROLLED_MILLIS = 900

/** How long a blow's damage, or a heal's points, plays. */
private const val HURT_MILLIS = 650

/** How long a condition gained, or a save resisted, plays. */
private const val GAINED_MILLIS = 550

/** How long a fighter going down plays. */
private const val DOWN_MILLIS = 700

/** How long a banner across the board plays: the fight's start, each side surprised, the lair acting. */
private const val BANNER_MILLIS = 1100

/** How long the fight's end plays. */
private const val ENDED_MILLIS = 1300

/** How long a spell's glow or a step plays. */
private const val STEP_MILLIS = 450

/** How long the turn passing plays. */
private const val TURNED_MILLIS = 250

/** How long a legendary action or Legendary Resistance plays. */
private const val LEGENDARY_MILLIS = 900

/** The most any one shows where the system asks for less motion. */
private const val STILL_MILLIS = 600

/** How far over a token's middle its head is, as a share of a square. */
private const val HEAD = 0.5f

/** How much of a roll's time its die tumbles before it lands. */
private const val TUMBLE_SHARE = LANDED_SHARE

/** How much of a banner's time it takes to come in. */
private const val BANNER_IN_SHARE = 0.25f

/** Half a cue's time. */
private const val HALF = 0.5f

/** What a fighter casting a spell is read out as, after its name, where the system gives no words. */
internal const val CASTS = "casts a spell"

/** What the turn passing to a fighter is read out as, after its name. */
internal const val TURNS = "'s turn"

/** What a fighter stepping to a square is read out as, after its name. */
internal const val MOVES = "moves"

/** What the words across the board say of a fighter brought back, after its name. */
internal const val RISES = "rises"

/** What the words across the board say of an attack lost, after its maker's name. */
internal const val ATTACK_LOST = "'s attack is lost"

/** What rises over a fighter going down. */
internal const val FALLEN = "Down!"

/** What a banner says as a fight begins. */
internal const val ROLL_FOR_INITIATIVE = "Roll for initiative!"

/** What a banner says as the party is caught by surprise. */
internal const val SURPRISED = "Surprised!"

/** What a banner says as the party catches its foes by surprise. */
internal const val CAUGHT_BY_SURPRISE = "You catch them by surprise!"

/** What a banner says as every foe is down. */
internal const val VICTORY = "Victory!"

/** What a banner says as the whole party is down. */
internal const val DEFEAT = "Defeat"

/** What a banner says as a fight ends with both sides standing. */
internal const val THE_FIGHT_IS_OVER = "The fight is over"

/** What a banner says before the lair's action. */
internal const val LAIR_ACTION = "Lair action"

/** What rises over a fighter before what it resisted by its save. */
internal const val RESISTS = "Resists"

/** What rises over a legendary creature turning a save aside, before the uses left. */
internal const val LEGENDARY_RESISTANCE = "Legendary Resistance"
