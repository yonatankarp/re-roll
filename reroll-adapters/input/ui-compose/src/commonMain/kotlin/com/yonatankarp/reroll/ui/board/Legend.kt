package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.riskyRoute
import com.yonatankarp.reroll.ui.look.Battle.routeHalo
import com.yonatankarp.reroll.ui.look.Battle.safe
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The key to the marks on [board] now, only those it has: each a swatch drawn as the mark is on a square, so none needs
 * pointing at to be read, and its words beside it, the dotted line of a shorter way that gives a foe an Opportunity
 * Attack among them where a square has one; first, while there are squares to walk to, those the one whose turn it
 * is ([acting], by name) can reach.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(board: Combat.Board, acting: String?, modifier: Modifier = Modifier) {
    val here = Combat.Square(0, 0)
    // A square that answers with a cost is one walked to; one an area is aimed at costs nothing to tell.
    val walk = board.spots.firstOrNull { it.cost != null }
    val reaching = walk?.let { spot ->
        acting?.let { "$it$CAN_REACH" to Combat.Board(1, 1, null, emptySet(), emptyList(), emptySet(), listOf(spot.copied(here))) }
    }
    // Where the safe squares are the ones marked, the key names them in place of the risky.
    val risky = when (board.safeSquares) {
        null -> RISKY.takeIf { board.risky.isNotEmpty() }?.let { it to Combat.Board(1, 1, null, emptySet(), emptyList(), setOf(here)) }
        else -> SAFE to Combat.Board(1, 1, null, emptySet(), emptyList(), emptySet())
    }
    val shorter = SHORTER.takeIf { board.spots.any { it.shorter != null } }?.let { it to Combat.Board(1, 1, null, emptySet(), emptyList(), emptySet()) }
    // The light read brightest first: bright light beside dim light, then darkness.
    val kinds = Combat.Board.Ground.Kind.entries.sortedBy { it == Combat.Board.Ground.Kind.Dim || it == Combat.Board.Ground.Kind.Dark }
    val shown = listOfNotNull(reaching) + listOfNotNull(risky) + listOfNotNull(shorter) +
        kinds.filter { kind -> board.ground.any { it.kind == kind } }.map { kind ->
            kind.said to Combat.Board(1, 1, null, emptySet(), listOf(Combat.Board.Ground(here, kind)), emptySet())
        }
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
        val scheme = Palette
        shown.forEach { (said, swatch) ->
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(Battle.swatch).testTag(SWATCH + said)) {
                    val view = Framing.View(size.width, Offset.Zero)
                    drawBoard(swatch, null, view, scheme)
                    drawPointing(swatch, view, null, null, null, scheme)
                    if (said == SAFE) dot(Offset.Zero, view.side, scheme.safe)
                    if (said == SHORTER) drawRoute(listOf(Offset(0f, size.height / 2), Offset(size.width, size.height / 2)), scheme.riskyRoute, shorter = true, halo = scheme.routeHalo)
                }
                Text(said, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
            }
        }
    }
}

/** The tag a swatch in the legend is found by in tests, before the words beside it. */
internal const val SWATCH = "swatch: "

/** What a square's ground is called in the legend. */
private val Combat.Board.Ground.Kind.said: String
    get() = when (this) {
        Combat.Board.Ground.Kind.Difficult -> "Difficult terrain"
        Combat.Board.Ground.Kind.HalfCover -> "Half cover"
        Combat.Board.Ground.Kind.ThreeQuartersCover -> "Three-quarters cover"
        Combat.Board.Ground.Kind.Water -> "Water"
        Combat.Board.Ground.Kind.DeepWater -> "Deep water"
        Combat.Board.Ground.Kind.Dim -> "Dim light"
        Combat.Board.Ground.Kind.Dark -> "Darkness"
        Combat.Board.Ground.Kind.Lit -> LIT
        Combat.Board.Ground.Kind.OpenDoor -> "Open door"
        Combat.Board.Ground.Kind.ClosedDoor -> "Closed door"
        Combat.Board.Ground.Kind.LockedDoor -> "Locked door"
    }

/** A square that answers as [this] does, moved to [square] with no route, to be drawn alone. */
private fun Combat.Board.Spot.copied(square: Combat.Square) = Combat.Board.Spot(square, answers, said, cost, emptyList())

/** What follows the name of the one whose turn it is in the legend, beside the squares they can walk to. */
internal const val CAN_REACH = " can reach"

/** What the squares a light such as a torch or a spell casts bright light on are called in the legend. */
internal const val LIT = "Bright light"

/** What the squares in reach that give no foe an Opportunity Attack are called in the legend, where they are marked. */
internal const val SAFE = "Safe from Opportunity Attacks"

/** What the dotted route of a shorter way that gives a foe an Opportunity Attack is called in the legend, where there is one. */
internal const val SHORTER = "Shorter way, gives a foe an Opportunity Attack"

/** What the squares that give a foe an Opportunity Attack are called in the legend. */
internal const val RISKY = "Gives a foe an Opportunity Attack"
