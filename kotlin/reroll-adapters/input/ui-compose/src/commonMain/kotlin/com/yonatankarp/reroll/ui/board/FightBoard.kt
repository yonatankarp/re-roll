package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt

/**
 * The squares a fight is fought on, [board], with each of the [fighters] on the board as a token on its square, drawn
 * from [pictures]. It opens fitted to the room it has, unless, where it is played by [touched], its squares would be too
 * small for a finger, when it opens with them that large around the one whose turn it is. Pinching zooms it, a drag moves it about, and the
 * buttons in its corner zoom it in and out and fit it whole again.
 */
@Composable
fun FightBoard(
    board: Combat.Board,
    fighters: List<Combat.Fighter>,
    pictures: Map<PicturePath, ImageBitmap>,
    touched: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.clipToBounds().background(Palette.pageDeep)) {
        val density = LocalDensity.current
        val least = if (touched) with(density) { Battle.leastSquare.toPx() } else 0f
        val framing = Framing(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), board.columns, board.rows, least)
        var view by remember(framing) { mutableStateOf(framing.opening(fighters.firstOrNull { it.acting }?.square)) }
        val scheme = Palette
        val map = board.map?.let { it to pictures[it.picture] }
        Canvas(
            Modifier.fillMaxSize().testTag(BOARD)
                .pointerInput(framing) {
                    detectTransformGestures { centroid, pan, zoom, _ -> view = framing.panned(framing.zoomed(view, zoom, centroid), pan) }
                }
                .semantics { contentDescription = "The board, ${board.columns} squares across and ${board.rows} down" },
        ) { drawBoard(board, map, view, scheme) }
        val side = view.side * Battle.TOKEN_SHARE
        val inset = (view.side - side) / 2
        fighters.forEach { fighter ->
            val square = fighter.square ?: return@forEach
            key(fighter.id) {
                Token(
                    fighter, fighter.picture?.let(pictures::get), with(density) { side.toDp() },
                    Modifier.offset {
                        IntOffset((view.offset.x + square.x * view.side + inset).roundToInt(), (view.offset.y + square.y * view.side + inset).roundToInt())
                    },
                )
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            ZoomButton("+", ZOOM_IN, framing.zoomsIn(view)) { view = framing.zoomedIn(view) }
            ZoomButton("−", ZOOM_OUT, framing.zoomsOut(view)) { view = framing.zoomedOut(view) }
            ZoomButton("Fit", FIT, view != framing.fit()) { view = framing.fit() }
        }
    }
}

/** The tag the board is found by in tests. */
const val BOARD = "board"

/** What zooming in is called. */
internal const val ZOOM_IN = "Zoom in"

/** What zooming out is called. */
internal const val ZOOM_OUT = "Zoom out"

/** What fitting the whole board in view is called. */
internal const val FIT = "Fit the map"
