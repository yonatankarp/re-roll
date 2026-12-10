package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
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
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Plate

/**
 * The scene's painting, or the adventure's cover, in its gilt plate, filling its place and cut to it; where there is
 * neither, a leather plate with the adventure's title, as a book's cover is. Neither is read out: the page's heading
 * names the adventure. Each painting comes in with the book's quiet turn.
 */
@Composable
fun Painting(screen: PlayScreen, modifier: Modifier = Modifier) {
    Plate(modifier) { Painted(screen, Modifier.fillMaxSize()) }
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
 * The painting of the open book's left page, in its plate: cut to fill the room it has, unless filling it would
 * enlarge the painting past what stays sharp on this screen ([fillsSharply]); then whole at the top of its room.
 */
@Composable
fun LeftPage(screen: PlayScreen, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val picture = screen.picture
        val frame = (Sizes.moulding + Sizes.line) * 2
        val room = with(LocalDensity.current) { IntSize(constraints.maxWidth - frame.roundToPx(), constraints.maxHeight - frame.roundToPx()) }
        if (picture == null || fillsSharply(room, IntSize(picture.width, picture.height))) {
            Painting(screen, Modifier.fillMaxSize())
        } else {
            Whole(picture)
        }
    }
}

/**
 * The painting whole in its plate, as large as its room, a tall one as well as a wide, and never enlarged past
 * [MOST_ENLARGED] either way, so it stays as sharp as a painting cut to fill the page.
 */
@Composable
private fun Whole(picture: ImageBitmap) {
    val largest = with(LocalDensity.current) { DpSize((picture.width * MOST_ENLARGED).toDp(), (picture.height * MOST_ENLARGED).toDp()) }
    Plate(Modifier.sizeIn(maxWidth = largest.width, maxHeight = largest.height).aspectRatio(picture.width.toFloat() / picture.height, matchHeightConstraintsFirst = picture.height > picture.width)) {
        Image(
            picture, null,
            Modifier.fillMaxSize().testTag(WHOLE_PAINTING).clearAndSetSemantics {}.turnsIn(picture),
            contentScale = ContentScale.Fit,
        )
    }
}

/**
 * Whether a painting of [picture]'s pixels, cut to fill a [page] of pixels, is enlarged no more than [MOST_ENLARGED]
 * either way, so it stays sharp. Both are in the screen's own pixels, so a denser screen enlarges the same painting more.
 */
internal fun fillsSharply(page: IntSize, picture: IntSize): Boolean =
    maxOf(page.width.toFloat() / picture.width, page.height.toFloat() / picture.height) <= MOST_ENLARGED

/** The most a painting is enlarged to fill the page before it is shown whole instead, and the most it is enlarged whole. */
private const val MOST_ENLARGED = 1.5f

/** The tag the painting is found by in tests. */
const val PAINTING = "painting"

/** The tag the painting shown whole across the top of the left page is found by in tests. */
const val WHOLE_PAINTING = "whole painting"

/** The tag the leather plate shown in place of a painting is found by in tests. */
const val PLATE = "plate"
