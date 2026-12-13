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
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The key to the marks on [board] now, only those it has: each a swatch drawn as the mark is on a square, so none needs
 * pointing at to be read, and its words beside it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(board: Combat.Board, modifier: Modifier = Modifier) {
    val here = Combat.Square(0, 0)
    val shown = listOfNotNull(RISKY.takeIf { board.risky.isNotEmpty() }?.let { it to Combat.Board(1, 1, null, emptySet(), emptyList(), setOf(here)) }) +
        Combat.Board.Ground.Kind.entries.filter { kind -> board.ground.any { it.kind == kind } }.mapNotNull { kind ->
            kind.said?.let { it to Combat.Board(1, 1, null, emptySet(), listOf(Combat.Board.Ground(here, kind)), emptySet()) }
        }
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
        val scheme = Palette
        shown.forEach { (said, swatch) ->
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(Battle.swatch)) { drawBoard(swatch, null, Framing.View(size.width, Offset.Zero), scheme) }
                Text(said, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
            }
        }
    }
}

/** What a square's ground is called in the legend, none for the light a source casts, which shows for itself. */
private val Combat.Board.Ground.Kind.said: String?
    get() = when (this) {
        Combat.Board.Ground.Kind.Difficult -> "Difficult terrain"
        Combat.Board.Ground.Kind.HalfCover -> "Half cover"
        Combat.Board.Ground.Kind.ThreeQuartersCover -> "Three-quarters cover"
        Combat.Board.Ground.Kind.Water -> "Water"
        Combat.Board.Ground.Kind.Dim -> "Dim light"
        Combat.Board.Ground.Kind.Dark -> "Darkness"
        Combat.Board.Ground.Kind.Lit -> null
    }

/** What the squares that give a foe an Opportunity Attack are called in the legend. */
internal const val RISKY = "Gives a foe an Opportunity Attack"
