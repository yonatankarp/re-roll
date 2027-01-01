package com.yonatankarp.reroll.ui.board

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.chosen
import com.yonatankarp.reroll.ui.look.Battle.friendHealth
import com.yonatankarp.reroll.ui.look.Battle.ownHealth
import com.yonatankarp.reroll.ui.look.Battle.turnRing
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * [fighter]'s token, [size] across: its [picture] in a disc, the face its content gives in it or else its middle, or
 * its initials where it has none (the first letters of its name's first two words, so "Goblin 1" and "Goblin 2" stay
 * apart) or, for one drawn as a silhouette, a plain head and shoulders, with the number its name ends in on a mark
 * at its lower left, so two of a kind stay apart. It is ringed in its side's colour, with an ink ring outside that
 * while it is its turn, a ring of the selection's colour outside that while it is chosen as a target, or while it is
 * the one an attack hits that the player is asked whether to react to, with how many times at its foot where it is
 * chosen more than once, and the [shield] it has against the player, if it is shown, on its shoulder. Inside the
 * gilt, a ring drained clockwise from the top tells how much of its hit points it has left, where the system shows
 * it, in gold for the player's [own], parchment for a companion and red for a foe, and a badge over its head for
 * each condition it is under. A fighter with none left is down: drawn faint and grey, with no ring or badges. The
 * ring drains as a blow lands, at once where the system asks for less motion. It is read out by its fighter's name,
 * then whether it is down, then whether it is chosen and how many times, then whether it makes or is hit by the
 * attack the player is asked to react to, then its conditions, then its cover's words while the shield shows, which
 * are read out as it shows.
 */
@Composable
fun Token(fighter: Combat.Fighter, picture: ImageBitmap?, size: Dp, modifier: Modifier = Modifier, shield: Combat.Cover? = null, own: Boolean = false, numberIn: DpOffset = DpOffset.Zero) {
    val scheme = Palette
    val side = when (fighter.side) {
        Combat.Side.Ally -> Battle.ally
        Combat.Side.Enemy -> scheme.danger
    }
    val drained = healthRing(fighter.side, own)
    val acting = if (fighter.acting) Modifier.border(Battle.actingRing, scheme.turnRing, CircleShape).padding(Battle.actingRing).border(Sizes.line, scheme.parchment, CircleShape).padding(Sizes.line) else Modifier
    // The one an attack hits, while the player is asked whether to react to it, is ringed as a target chosen is.
    val hit = fighter.strike == Combat.Fighter.Strike.Target
    val ringed = fighter.chosen > 0 || hit
    val marked = if (ringed) Modifier.border(Battle.chosenRing, scheme.chosen, CircleShape).padding(Battle.chosenRing) else Modifier
    val chosenSaid = when (fighter.chosen) {
        0 -> null
        1 -> CHOSEN
        else -> "$CHOSEN ${fighter.chosen} $TIMES"
    }
    val struck = when (fighter.strike) {
        null -> null
        Combat.Fighter.Strike.Attacker -> ATTACKING
        Combat.Fighter.Strike.Target -> BEING_HIT
    }
    val down = fighter.health == 0f
    // The ring drains to what is left as a blow lands, at once where the system asks for less motion.
    val left by animateFloatAsState(fighter.health ?: 0f, if (LocalStill.current) snap() else tween(DRAIN_MILLIS, easing = FastOutSlowInEasing))
    val health = fighter.health?.takeUnless { down }?.let {
        Modifier.drawBehind {
            val ring = Battle.healthRing.toPx()
            val inner = Size(this.size.width - ring, this.size.height - ring)
            val corner = Offset(ring / 2, ring / 2)
            drawArc(Battle.healthTrack, 0f, FULL_TURN, false, corner, inner, style = Stroke(ring))
            drawArc(drained, -QUARTER_TURN, FULL_TURN * left, false, corner, inner, style = Stroke(ring))
        }.padding(Battle.healthRing)
    } ?: dyingRing(fighter.dying && down)
    Box(
        modifier.size(size).clearAndSetSemantics {
            contentDescription = (listOfNotNull(fighter.name, DOWN.takeIf { down }, DYING.takeIf { down && fighter.dying }, chosenSaid, struck) + fighter.conditions.map { it.said } + listOfNotNull(shield?.said)).joinToString(", ")
            if (shield != null) liveRegion = LiveRegionMode.Polite
            this.ringed = ringed
        },
    ) {
        Box(
            Modifier.fillMaxSize().then(if (down) Modifier.alpha(Battle.DOWN_ALPHA) else Modifier).then(marked).then(acting).then(health)
                .border(Battle.tokenRing, side, CircleShape).padding(Battle.tokenRing)
                .clip(CircleShape).background(if (picture == null) side else scheme.vellum),
            contentAlignment = Alignment.Center,
        ) {
            when {
                picture != null -> Image(facing(picture, fighter.picture?.face), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (down) GREY else null)
                fighter.silhouette -> Icon(Glyph.Silhouette.vector, null, Modifier.fillMaxSize(), tint = scheme.parchment)
                // The initials are fitted to a share of the disc the rings leave, not to the player's text size, so a
                // zoomed board's stay in proportion and a small token's rings never crowd them out.
                else -> Box(Modifier.fillMaxSize(Battle.INITIAL_SHARE), contentAlignment = Alignment.Center) {
                    Text(
                        initials(fighter.name), style = MaterialTheme.typography.headlineMedium.copy(lineHeight = Battle.initialLine), color = scheme.parchment,
                        maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = Battle.leastInitial, maxFontSize = Battle.mostInitial),
                    )
                }
            }
        }
        if (down && fighter.dying) DyingBadge(Modifier.align(Alignment.TopCenter).offset(y = -Battle.badge / 2).wrapContentSize(unbounded = true))
        if (!down && fighter.conditions.isNotEmpty()) {
            Row(Modifier.align(Alignment.TopCenter).offset(y = -Battle.badge / 2).wrapContentSize(unbounded = true)) {
                fighter.conditions.forEach { Badge(it.mark) }
            }
        }
        if (fighter.chosen > 1) Count(fighter.chosen, Modifier.align(Alignment.BottomCenter).offset(y = Battle.shieldOut).wrapContentSize(unbounded = true))
        // Touching the token from outside, so it hides none of its rings, in the gap between it and its neighbours; over
        // the bare end of the count, so a small token's both are read. On the least tokens it hides the count's "×". At a
        // board's edge it is moved [numberIn], right and up, over a little of the ring, as a figure cut off is another number.
        if (fighter.silhouette) {
            numberOf(fighter.name)?.let {
                val out = numberOut(size)
                Badge(it, Modifier.align(Alignment.Center).offset(numberIn.x - out, out - numberIn.y).wrapContentSize(unbounded = true).alpha(if (down) Battle.DOWN_ALPHA else 1f), scheme.ink, Battle.NUMBER_SHARE)
            }
        }
        // On the token's shoulder, standing out past its ring so the face stays in view, and whole however small the token is.
        shield?.let { Shield(it, Modifier.align(Alignment.TopEnd).offset(x = Battle.shieldOut, y = -Battle.shieldOut).wrapContentSize(unbounded = true)) }
    }
}

/** The colour of the ring telling what a fighter on [side] has left of its hit points: gold for the player's [own], parchment for a companion, red for a foe. */
@Composable
internal fun healthRing(side: Combat.Side, own: Boolean) = when (side) {
    Combat.Side.Ally -> if (own) Palette.ownHealth else Palette.friendHealth
    Combat.Side.Enemy -> Battle.health
}

/** What a token draws of its [picture]: the square its [face] is in, or the whole of it where it gives none. */
@Composable
private fun facing(picture: ImageBitmap, face: Likeness.Face?): BitmapPainter = remember(picture, face) {
    face?.squareIn(picture.width, picture.height)?.let { BitmapPainter(picture, it.topLeft, it.size) } ?: BitmapPainter(picture)
}

/** The shield on a token, its [cover]'s mark on it, such as "+2". */
@Composable
private fun Shield(cover: Combat.Cover, modifier: Modifier) {
    Box(
        modifier.background(Battle.shield, Battle.shieldShape).border(Sizes.line, Palette.gilt, Battle.shieldShape)
            .padding(horizontal = Sizes.near / 2),
        contentAlignment = Alignment.Center,
    ) {
        Text(cover.mark, style = MaterialTheme.typography.labelSmall, color = Palette.vellum, softWrap = false)
    }
}

/** A badge, a condition's mark or a number ([words]) on a dark disc, [fill], edged in parchment, its letters [share] of its height. */
@Composable
private fun Badge(words: String, modifier: Modifier = Modifier, fill: Color = Battle.badgeFill, share: Float = Battle.BADGE_LETTER_SHARE) {
    val letter = with(LocalDensity.current) { (Battle.badge * share).toSp() }
    Box(
        modifier.size(Battle.badge).background(fill, CircleShape).border(Sizes.line, Palette.parchment, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(words, style = MaterialTheme.typography.labelSmall.copy(fontSize = letter, lineHeight = letter), color = Palette.parchment, softWrap = false)
    }
}

/** The dashed ring round a fighter down and dying, where it is ([dying]); nothing where it is not. */
private fun dyingRing(dying: Boolean): Modifier = if (!dying) Modifier else Modifier.drawBehind {
    val ring = Battle.healthRing.toPx()
    val dash = Battle.dash.toPx()
    drawCircle(Battle.health, (size.minDimension - ring) / 2, style = Stroke(ring, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}.padding(Battle.healthRing)

/** The Dying badge over a dying fighter's head: its drawn heart on a dark disc edged in parchment. */
@Composable
private fun DyingBadge(modifier: Modifier) {
    Box(
        modifier.size(Battle.badge).background(Battle.badgeFill, CircleShape).border(Sizes.line, Palette.parchment, CircleShape).padding(Sizes.line),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Glyph.Dying.vector, null, Modifier.fillMaxSize(), tint = Palette.parchment)
    }
}

/**
 * Whether a token is drawn with the ring of the selection's colour, chosen as a target or the one an attack hits, for a
 * test to tell; a screen reader says nothing of it.
 */
internal val Ringed = SemanticsPropertyKey<Boolean>("Ringed")

private var SemanticsPropertyReceiver.ringed by Ringed

/** What a fighter down and dying is read out as, after "down". */
internal const val DYING = "dying"

/** How a down fighter's picture is drawn: grey, its colours drained. */
private val GREY = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** How long a token's ring takes to drain as a blow lands, in milliseconds (the mocks' motion table). */
private const val DRAIN_MILLIS = 400

/** What a fighter with no hit points left is read out as. */
internal const val DOWN = "down"

/** A whole turn of a ring, in degrees. */
private const val FULL_TURN = 360f

/** A quarter turn, from where an arc starts to the top. */
private const val QUARTER_TURN = 90f

/** How many times a fighter is [chosen] as a target, on a mark at its token's foot. */
@Composable
private fun Count(chosen: Int, modifier: Modifier) {
    Box(modifier.background(Palette.ink, CircleShape).padding(horizontal = Sizes.near / 2), contentAlignment = Alignment.Center) {
        Text("×$chosen", style = MaterialTheme.typography.labelSmall, color = Palette.parchment, softWrap = false)
    }
}

/** What the token of the one making an attack that hits is read out as, while the player is asked whether to react to it. */
internal const val ATTACKING = "attacking"

/** What the token of the one an attack hits is read out as, while the player is asked whether to react to it. */
internal const val BEING_HIT = "being hit"

/** What a token chosen as a target is read out as, after its name. */
internal const val CHOSEN = "chosen"

/** What follows how many times a token is chosen, when read out. */
private const val TIMES = "times"

/** The first letters of up to the first two words of [name], in capitals. */
internal fun initials(name: String): String =
    name.split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase()

/** The number a fighter's [name] ends in, as "Goblin 4" ends in 4, or null where its last word is none. */
internal fun numberOf(name: String): String? = name.substringAfterLast(' ', "").takeIf { it.isNotEmpty() && it.all(Char::isDigit) }

/** How far left of and below the middle of a token [size] across the middle of its number's badge is. */
private fun numberOut(size: Dp): Dp = (size + Battle.badge) / 2 * DIAGONAL

/** How far past the left and the bottom of a token [size] across its number's badge reaches. */
internal fun numberReach(size: Dp): Dp = (numberOut(size) + Battle.badge / 2 - size / 2).coerceAtLeast(0.dp)

/** How far across and down a step of one goes on the diagonal. */
private const val DIAGONAL = 0.7071f
