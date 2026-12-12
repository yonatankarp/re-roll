package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.slip
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt

/**
 * The squares a fight is fought on, [board], with each of the [fighters] on the board as a token on its square, drawn
 * from [pictures]. It opens fitted to the room it has, unless, where it is played by [touched], its squares would be too
 * small for a finger, when it opens with them that large around the one whose turn it is. Pinching zooms it, a drag moves it about, and the
 * buttons in its corner zoom it in and out and fit it whole again, as do the [keys] on a desktop.
 *
 * The squares that answer what the player is asked are washed faintly. Pointing at one, or tapping it once where it is
 * played by touch, shows the route walked there and what it costs; a click, a second tap, or the hero's token dragged
 * onto it takes it ([onWalk]). Pointing at a token, or tapping it, shows the squares its melee reaches and the cover it
 * has against the player while the player has something to aim at it.
 */
@Composable
fun FightBoard(
    board: Combat.Board,
    fighters: List<Combat.Fighter>,
    pictures: Map<PicturePath, ImageBitmap>,
    touched: Boolean,
    keys: ZoomKeys,
    onWalk: (Combat.Board.Spot) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.clipToBounds().background(Palette.pageDeep)) {
        val density = LocalDensity.current
        val least = if (touched) with(density) { Battle.leastSquare.toPx() } else 0f
        val framing = Framing(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), board.columns, board.rows, least)
        var view by remember(framing) { mutableStateOf(framing.opening(fighters.firstOrNull { it.acting }?.square)) }
        // What is pointed at, or tapped once, is how the board is looked at, not the run: a new board starts it afresh.
        var pointed by remember(board) { mutableStateOf<Combat.Square?>(null) }
        var looked by remember(board, fighters) { mutableStateOf<ActorId?>(null) }
        var dragged by remember(board) { mutableStateOf(Offset.Zero) }
        val walk by rememberUpdatedState(onWalk)
        LaunchedEffect(framing, keys) {
            keys.asked.collect { zoom ->
                view = when (zoom) {
                    ZoomKeys.Zoom.In -> framing.zoomedIn(view)
                    ZoomKeys.Zoom.Out -> framing.zoomedOut(view)
                    ZoomKeys.Zoom.Fit -> framing.fit()
                }
            }
        }
        val spotAt = { square: Combat.Square? -> board.spots.firstOrNull { it.square == square } }
        val hero = fighters.firstOrNull { it.id == ActorId.PLAYER }
        val scheme = Palette
        val map = board.map?.let { it to pictures[it.picture] }
        Canvas(
            Modifier.fillMaxSize().testTag(BOARD)
                .pointerInput(framing) {
                    detectTransformGestures { centroid, pan, zoom, _ -> view = framing.panned(framing.zoomed(view, zoom, centroid), pan) }
                }
                .pointerInput(framing, board, fighters, touched) {
                    detectTapGestures { at ->
                        val square = framing.squareAt(view, at)
                        val spot = spotAt(square)
                        // A tap on a token's square beside its disc looks at it, so the whole square is its target.
                        val there = fighters.firstOrNull { square != null && it.square == square }
                        looked = there?.id?.takeUnless { it == looked }
                        when {
                            there != null -> pointed = null
                            spot == null -> pointed = null
                            // By touch the first tap only shows where it leads.
                            touched && pointed != square -> pointed = square
                            else -> {
                                pointed = null
                                walk(spot)
                            }
                        }
                    }
                }
                .then(if (touched) Modifier else Modifier.hovered(framing, board) { at -> pointed = at?.let { framing.squareAt(view, it) }?.takeIf { spotAt(it) != null } })
                .semantics { contentDescription = "The board, ${board.columns} squares across and ${board.rows} down" },
        ) {
            drawBoard(board, map, view, scheme)
            drawPointing(board, view, pointed, hero?.square, fighters.firstOrNull { it.id == looked && it.id != ActorId.PLAYER }, scheme)
        }
        val side = view.side * Battle.TOKEN_SHARE
        val inset = (view.side - side) / 2
        fighters.forEach { fighter ->
            val square = fighter.square ?: return@forEach
            key(fighter.id) {
                val moved = if (fighter.id == ActorId.PLAYER) dragged else Offset.Zero
                val looking = Modifier.pointerInput(fighter.id) {
                    detectTapGestures {
                        pointed = null
                        looked = fighter.id.takeUnless { it == looked }
                    }
                }.then(if (touched) Modifier else Modifier.hovered(fighter.id) { at -> looked = fighter.id.takeIf { at != null } })
                // The hero's token is dragged onto a square to walk there; anywhere else a drag moves the map.
                val dragging = if (fighter.id != ActorId.PLAYER || board.spots.isEmpty()) {
                    Modifier
                } else {
                    Modifier.pointerInput(framing, board, square) {
                        detectDragGestures(
                            onDragStart = { dragged = Offset.Zero },
                            onDragEnd = {
                                val spot = spotAt(pointed)
                                dragged = Offset.Zero
                                pointed = null
                                spot?.let(walk)
                            },
                            onDragCancel = {
                                dragged = Offset.Zero
                                pointed = null
                            },
                        ) { change, by ->
                            change.consume()
                            dragged += by
                            // Where the token's middle is now, as the board is drawn now, however it was zoomed or moved.
                            val middle = view.corner(square) + Offset(view.side / 2, view.side / 2)
                            pointed = framing.squareAt(view, middle + dragged)?.takeIf { spotAt(it) != null }
                        }
                    }
                }
                Token(
                    fighter, fighter.picture?.let(pictures::get), with(density) { side.toDp() },
                    Modifier.offset {
                        IntOffset(
                            (view.offset.x + square.x * view.side + inset + moved.x).roundToInt(),
                            (view.offset.y + square.y * view.side + inset + moved.y).roundToInt(),
                        )
                    }.then(looking).then(dragging),
                    shield = fighter.cover?.takeIf { looked == fighter.id && fighter.aimedAt.isNotEmpty() },
                )
            }
        }
        spotAt(pointed)?.let { spot -> Cost(spot, view) }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                ZoomButton("+", ZOOM_IN, framing.zoomsIn(view)) { view = framing.zoomedIn(view) }
                ZoomButton("−", ZOOM_OUT, framing.zoomsOut(view)) { view = framing.zoomedOut(view) }
                ZoomButton("Fit", FIT, view != framing.fit()) { view = framing.fit() }
            }
        }
    }
}

/**
 * What walking to [spot] costs, or else what it is, on a dark slip over the middle of its top edge as [view] places it,
 * or under it where the board's top would cut it off; read out as it shows.
 */
@Composable
private fun Cost(spot: Combat.Board.Spot, view: Framing.View) {
    Text(
        spot.cost ?: spot.said,
        Modifier
            .layout { measurable, constraints ->
                val slip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val corner = view.corner(spot.square)
                val above = (corner.y - slip.height).roundToInt()
                layout(slip.width, slip.height) {
                    slip.place((corner.x + view.side / 2 - slip.width / 2f).roundToInt(), if (above >= 0) above else (corner.y + view.side).roundToInt())
                }
            }
            .background(Palette.slip, MaterialTheme.shapes.small)
            .padding(horizontal = Sizes.near, vertical = Sizes.near / 4)
            .semantics {
                contentDescription = spot.said
                liveRegion = LiveRegionMode.Polite
            },
        style = MaterialTheme.typography.labelLarge,
        color = Palette.parchment,
    )
}

/**
 * Hearing where a mouse rests over this, [onPoint] told the point within it as it moves, and none as it leaves; [keys]
 * start the hearing afresh as they change.
 */
private fun Modifier.hovered(vararg keys: Any?, onPoint: (Offset?) -> Unit): Modifier = pointerInput(*keys) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            when (event.type) {
                PointerEventType.Enter, PointerEventType.Move -> onPoint(event.changes.first().position)
                PointerEventType.Exit -> onPoint(null)
            }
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
