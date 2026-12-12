package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.board.Fight
import com.yonatankarp.reroll.ui.board.ZoomKeys
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Plate

/**
 * The scene's painting, or the adventure's cover, in its gilt plate, filling its place and cut to it; where there is
 * neither, a leather plate with the adventure's title, as a book's cover is. Neither is read out: the page's heading
 * names the adventure. Each painting comes in with the book's quiet turn. While a fight goes on, its board stands in
 * the painting's place, zoomed by [keys] and sending a square taken on it to [onWalk].
 */
@Composable
fun Painting(screen: PlayScreen, keys: ZoomKeys, onWalk: (Combat.Board.Spot) -> Unit, modifier: Modifier = Modifier) {
    when (val fight = screen.page?.combat) {
        null -> Plate(modifier) { Painted(screen, Modifier.fillMaxSize()) }
        // One page is a phone's or a tablet's, played by touch.
        else -> Fight(fight, screen.pieces, touched = true, keys, onWalk, modifier)
    }
}

/** The painting itself, or the leather plate in its place, filling [modifier]. */
@Composable
private fun Painted(screen: PlayScreen, framed: Modifier) {
    when (val picture = screen.picture) {
        null -> Box(framed.testTag(PLATE).clearAndSetSemantics {}.background(Palette.leather).padding(Sizes.margin), contentAlignment = Alignment.Center) {
            Text(
                screen.adventure.title,
                style = MaterialTheme.typography.titleLarge,
                color = Palette.leatherInk,
                textAlign = TextAlign.Center,
            )
        }
        else -> Image(picture, null, framed.testTag(PAINTING).clearAndSetSemantics {}.turnsIn(picture), contentScale = ContentScale.Crop)
    }
}

/**
 * The painting of the open book's left page, in its plate: cut to fill the room it has, as far as it stays sharp on
 * this screen ([sharpRoom]); where filling the room would enlarge it past that, cut to as much of the room as it fills
 * sharply, at the top of its room, so the page holds as much of the painting as it can and as little bare paper. While
 * a fight goes on, its board fills the page, zoomed by [keys] and sending a square taken on it to [onWalk].
 */
@Composable
fun LeftPage(screen: PlayScreen, keys: ZoomKeys, onWalk: (Combat.Board.Spot) -> Unit, modifier: Modifier = Modifier) {
    screen.page?.combat?.let { fight ->
        Fight(fight, screen.pieces, touched = false, keys, onWalk, modifier)
        return
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val picture = screen.picture
        val density = LocalDensity.current
        val frame = with(density) { ((Sizes.moulding + Sizes.line) * 2).roundToPx() }
        val room = IntSize(constraints.maxWidth - frame, constraints.maxHeight - frame)
        val sharp = picture?.let { sharpRoom(room, IntSize(it.width, it.height)) } ?: room
        if (picture == null || sharp == room) {
            Painting(screen, keys, onWalk, Modifier.fillMaxSize())
        } else {
            val plate = with(density) { DpSize((sharp.width + frame).toDp(), (sharp.height + frame).toDp()) }
            Plate(Modifier.size(plate)) {
                Image(
                    picture, null,
                    Modifier.fillMaxSize().testTag(SHARP_PAINTING).clearAndSetSemantics {}.turnsIn(picture),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/**
 * How much of a [page] of pixels a painting of [picture]'s pixels fills while it is enlarged no more than
 * [MOST_ENLARGED] either way, so it stays sharp: the whole page where it can, or less of it either way where it
 * cannot. Both are in the screen's own pixels, so a denser screen enlarges the same painting more.
 */
internal fun sharpRoom(page: IntSize, picture: IntSize): IntSize = IntSize(
    minOf(page.width, (picture.width * MOST_ENLARGED).toInt()),
    minOf(page.height, (picture.height * MOST_ENLARGED).toInt()),
)

/** The most a painting is enlarged to fill its room on the page. */
private const val MOST_ENLARGED = 1.5f

/** The tag the painting is found by in tests. */
const val PAINTING = "painting"

/** The tag the painting cut short of the left page, where filling it would blur, is found by in tests. */
const val SHARP_PAINTING = "sharp painting"

/** The tag the leather plate shown in place of a painting is found by in tests. */
const val PLATE = "plate"
