package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.slip
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The squares a fight is fought on, [board], with each of the [fighters] on the board as a token on its square, drawn
 * from [pictures]. It opens fitted to the room it has, unless, where it is played by [touched], its squares would be too
 * small for a finger, when it opens with them that large around the one whose turn it is. Pinching zooms it, a drag moves it about, and the
 * buttons in its corner zoom it in and out and fit it whole again, as do the [keys] on a desktop. By touch the buttons
 * stand in one row, in a corner clear of every token and of the square tapped once where there is one, and always clear
 * of the fighter [picked], which
 * is brought to the middle of the board as it is picked.
 *
 * Over what the party has never seen lies a fog of old parchment, and a sepia shade over what it saw once but does not
 * see now. The squares that answer what the player is asked are washed faintly, those in the fog left out. Pointing at one, or tapping it once where it is
 * played by touch, shows the route walked there and what it costs, the one pointed at or tapped once told to [onPreview]; a click, a
 * second tap, or the hero's token dragged onto it takes it ([onWalk]); where an area is aimed there, the squares it
 * lands on show with it, and the hero's token is not dragged. Pointing at a token shows the squares its melee
 * reaches and the cover it has against the player while the player has something to aim at it; tapping a token, or
 * anywhere on its square, picks its fighter ([onPick]), which shows the same while it is [picked], and tapping it again
 * or the board anywhere else puts the pick away. While the player is asked whether to react to an attack that hits, a
 * dashed line runs from the one making it to the one it hits, who is ringed as a target chosen is.
 *
 * With the keyboard's focus the board shows a cursor on a square, the player's own to begin with: the arrows move it,
 * showing what pointing there would and saying what is there, the board moving to keep it in view, and Enter or Space
 * takes the square or picks the fighter on it, each press the next of those sharing it. Tab goes on through the tokens, each picked by Enter or Space as by a tap.
 *
 * Over it all the [cues] of the last answer play out one after another, [from] the one at that place, each told to
 * [onPlaying] by its place as it begins, until they are put away ([onCuesDone]).
 */
@Composable
fun FightBoard(
    board: Combat.Board,
    fighters: List<Combat.Fighter>,
    pictures: Map<PicturePath, ImageBitmap>,
    touched: Boolean,
    keys: ZoomKeys,
    picked: ActorId?,
    onWalk: (Combat.Board.Spot) -> Unit,
    onPick: (ActorId?) -> Unit,
    onPreview: (Combat.Board.Spot?) -> Unit,
    modifier: Modifier = Modifier,
    cues: List<Cue> = emptyList(),
    from: Int = 0,
    onPlaying: (Int) -> Unit = {},
    onCuesDone: () -> Unit = {},
    own: ActorId? = null,
    over: @Composable BoxScope.(tokens: List<Rect>, controls: List<Rect>) -> Unit = { _, _ -> },
) {
    BoxWithConstraints(modifier.clipToBounds().background(Palette.pageDeep)) {
        val density = LocalDensity.current
        val still = LocalStill.current
        // How far the cues have played, which the tokens read to move as a cue moves them; a new answer's begin afresh.
        val play = remember(cues) { CuesPlaying(cues, from) }
        val least = if (touched) with(density) { Battle.leastSquare.toPx() } else 0f
        val framing = Framing(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), board.columns, board.rows, least)
        // By touch, the board given more or less room, as the board shown alone gives way to the sheet of actions, goes
        // on as it was looked at; a new board, or one by mouse, opens afresh.
        val before = remember(board) { arrayOfNulls<Pair<Framing, Framing.View>>(1) }
        var view by remember(framing) {
            val seen = before[0]?.takeIf { touched }
            mutableStateOf(seen?.let { (from, looked) -> framing.carried(looked, from) } ?: framing.opening(fighters.firstOrNull { it.acting }?.square))
        }
        SideEffect { before[0] = framing to view }
        // What is pointed at, or tapped once, and where the keyboard's cursor stands, are how the board is looked at, not
        // the run: a new board starts them afresh.
        var pointed by remember(board) { mutableStateOf<Combat.Square?>(null) }
        var looked by remember(board, fighters) { mutableStateOf<ActorId?>(null) }
        var dragged by remember(board) { mutableStateOf(Offset.Zero) }
        // The square whose shorter way's button shows: the last pointed at or tapped once, kept as the mouse leaves it
        // for the button, and put away as another square is, or a tap lands where nothing answers.
        var offered by remember(board) { mutableStateOf<Combat.Square?>(null) }
        // The squares the hero's token is dragged across, to tell which way to its end it went.
        val crossed = remember(board) { mutableSetOf<Combat.Square>() }
        var cursor by remember(board) { mutableStateOf<Combat.Square?>(null) }
        var focused by remember { mutableStateOf(false) }
        val walk by rememberUpdatedState(onWalk)
        val pick by rememberUpdatedState(onPick)
        val preview by rememberUpdatedState(onPreview)
        val chosen by rememberUpdatedState(picked)
        LaunchedEffect(framing, keys) {
            keys.asked.collect { zoom ->
                view = when (zoom) {
                    ZoomKeys.Zoom.In -> framing.zoomedIn(view)
                    ZoomKeys.Zoom.Out -> framing.zoomedOut(view)
                    ZoomKeys.Zoom.Fit -> framing.fit()
                }
            }
        }
        // By touch the fighter picked is brought to the middle of the board, so a sheet pulled up over it leaves it in view.
        val pickedSquare = fighters.firstOrNull { it.id == picked }?.square
        LaunchedEffect(framing, pickedSquare) { if (touched && pickedSquare != null) view = framing.centred(view, pickedSquare) }
        // A square in the fog is not drawn, so it is not taken here either; the list still offers it.
        val spots = board.shownSpots
        val spotAt = { square: Combat.Square? -> spots.firstOrNull { it.square == square } }
        val fighterAt = { square: Combat.Square? -> fighters.firstOrNull { square != null && it.square == square } }
        // The square pointed at, or tapped once, is told, so its cost shows on the movement left and Confirm can take it;
        // by touch it is kept in view as the board is given less room. One the hero's token is dragged over is not, as
        // telling it would bring the sheet back over the board shown alone mid-drag.
        LaunchedEffect(board, pointed) { if (dragged == Offset.Zero) preview(spotAt(pointed)) }
        LaunchedEffect(board, pointed) { if (pointed != null) offered = pointed.takeIf { spotAt(it)?.shorter != null } }
        LaunchedEffect(framing, pointed) { pointed?.takeIf { touched }?.let { view = framing.kept(view, it) } }
        // Tapping the fighter picked puts the pick away; any other picks it.
        val toggle = { id: ActorId -> pick(id.takeUnless { it == chosen }) }
        // A square an area is aimed at is aimed at, even where a fighter stands on it.
        val aimedAt = { square: Combat.Square? -> spotAt(square)?.takeIf { it.area.isNotEmpty() } }
        // A square tapped or clicked: a fighter on it picked, unless an area is aimed there, else the square that answers
        // taken, by touch only at the second tap.
        val take = { square: Combat.Square? ->
            val spot = spotAt(square)
            // A tap on a token's square beside its disc picks it, so the whole square is its target.
            val there = fighterAt(square).takeIf { aimedAt(square) == null }
            if (there == null && chosen != null) pick(null)
            offered = null
            when {
                there != null -> {
                    pointed = null
                    toggle(there.id)
                }
                spot == null -> pointed = null
                // By touch the first tap only shows where it leads.
                touched && pointed != square -> pointed = square
                else -> {
                    pointed = null
                    walk(spot)
                }
            }
        }
        val hero = fighters.firstOrNull { it.id == ActorId.PLAYER }
        val atCursor = fighterAt(cursor).takeIf { focused }
        // What the cursor stands on is said as it moves, as the board's state; a square that answers is said by its cost's slip.
        val cursorSaid = if (focused && spotAt(cursor) == null) atCursor?.let { listOf(it.name) + it.details }?.joinToString(", ") ?: NOTHING_THERE else null
        val scheme = Palette
        val map = board.map?.let { it to pictures[it.picture] }
        val fog = remember(board) { board.fogPicture() }
        Canvas(
            Modifier.fillMaxSize().testTag(BOARD)
                .pointerInput(framing) {
                    detectTransformGestures { centroid, pan, zoom, _ -> view = framing.panned(framing.zoomed(view, zoom, centroid), pan) }
                }
                .pointerInput(framing, board, fighters, touched) {
                    detectTapGestures { at -> take(framing.squareAt(view, at)) }
                }
                .wheelZoomed(framing) { by, at -> view = framing.zoomed(view, by, at) }
                .then(if (touched) Modifier else Modifier.hovered(framing, board) { at -> pointed = at?.let { framing.squareAt(view, it) }?.takeIf { spotAt(it) != null } })
                .onFocusChanged { state ->
                    focused = state.isFocused
                    if (state.isFocused && cursor == null) cursor = hero?.square ?: Combat.Square(0, 0)
                }
                .onKeyEvent { event ->
                    val at = cursor
                    if (event.type != KeyEventType.KeyDown || at == null) return@onKeyEvent false
                    val step = Step.of(event.key)
                    if (step != null) {
                        val next = Combat.Square((at.x + step.across).coerceIn(0, board.columns - 1), (at.y + step.down).coerceIn(0, board.rows - 1))
                        cursor = next
                        view = framing.kept(view, next)
                        pointed = next.takeIf { spotAt(it) != null }
                        return@onKeyEvent true
                    }
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            val spot = spotAt(at)
                            val there = nextOn(at, fighters, chosen).takeIf { aimedAt(at) == null }
                            when {
                                there != null -> toggle(there.id)
                                spot != null -> walk(spot)
                            }
                            there != null || spot != null
                        }
                        else -> false
                    }
                }
                .focusable()
                .semantics {
                    contentDescription = "The board, ${board.columns} squares across and ${board.rows} down"
                    cursorSaid?.let {
                        stateDescription = it
                        liveRegion = LiveRegionMode.Polite
                    }
                },
        ) {
            drawBoard(board, map, view, scheme, fog)
            val shown = fighters.firstOrNull { it.id != ActorId.PLAYER && (it.id == looked || it.id == picked) } ?: atCursor?.takeIf { it.id != ActorId.PLAYER }
            drawPointing(board, view, pointed ?: offered, hero?.square, shown, scheme)
            drawStrike(fighters, view, scheme)
            if (focused) cursor?.let { drawCursor(view, it, scheme) }
        }
        val side = view.side * Battle.TOKEN_SHARE
        val inset = (view.side - side) / 2
        fighters.forEach { fighter ->
            val square = fighter.square ?: return@forEach
            key(fighter.id) {
                val moved = if (fighter.id == ActorId.PLAYER) dragged else Offset.Zero
                val presses = remember { MutableInteractionSource() }
                val tokenFocused by presses.collectIsFocusedAsState()
                val looking = Modifier.focusRing(tokenFocused, CircleShape, Palette.focus)
                    .semantics { selected = fighter.id == picked }
                    .clickable(presses, null, onClickLabel = PICK, role = Role.Button) {
                        if (aimedAt(square) != null) {
                            take(square)
                        } else {
                            pointed = null
                            toggle(fighter.id)
                        }
                    }
                    .then(
                        if (touched) {
                            Modifier
                        } else {
                            Modifier.hovered(fighter.id, square) { at ->
                                looked = fighter.id.takeIf { at != null }
                                if (aimedAt(square) != null) pointed = square.takeIf { at != null }
                            }
                        },
                    )
                // The hero's token is dragged onto a square to walk there; anywhere else a drag moves the map.
                // An area aimed is cast, not walked to, so it is never dropped on.
                val dragging = if (fighter.id != ActorId.PLAYER || spots.isEmpty() || spots.any { it.area.isNotEmpty() }) {
                    Modifier
                } else {
                    Modifier.pointerInput(framing, board, square) {
                        detectDragGestures(
                            onDragStart = {
                                dragged = Offset.Zero
                                crossed.clear()
                            },
                            onDragEnd = {
                                val spot = spotAt(pointed)
                                // Dragged across a square only the shorter way crosses, the token went the shorter way.
                                val shorter = spot?.shorter?.route.orEmpty().any { it in crossed && it !in spot?.route.orEmpty() }
                                dragged = Offset.Zero
                                pointed = null
                                offered = null
                                (if (shorter) spot?.shorterWay else spot)?.let(walk)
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
                            val under = framing.squareAt(view, middle + dragged)
                            under?.let(crossed::add)
                            pointed = under?.takeIf { spotAt(it) != null }
                        }
                    }
                }
                // The shield shows while the fighter is pointed at, picked, or under the cursor, so a click keeps it.
                val showing = fighter.id == looked || fighter.id == picked || fighter == atCursor
                // Its number is kept whole on the board: moved in off the left or the bottom edge, where that would cut it off.
                val reach = with(density) { numberReach(side.toDp()).toPx() }
                val left = view.offset.x + square.x * view.side + inset
                val under = framing.frame.height - (view.offset.y + (square.y + 1) * view.side - inset)
                val numberIn = with(density) { DpOffset((reach - left).coerceIn(0f, reach).toDp(), (reach - under).coerceIn(0f, reach).toDp()) }
                Token(
                    fighter, fighter.picture?.let { pictures[it.path] }, with(density) { side.toDp() },
                    Modifier.offset {
                        val shift = play.shiftOf(fighter.id, square, fighters, view, still)
                        IntOffset(
                            (view.offset.x + square.x * view.side + inset + moved.x + shift.x).roundToInt(),
                            (view.offset.y + square.y * view.side + inset + moved.y + shift.y).roundToInt(),
                        )
                    }.then(looking).then(dragging),
                    shield = fighter.cover?.takeIf { showing && fighter.aimedAt.isNotEmpty() },
                    own = fighter.id == own,
                    numberIn = numberIn,
                )
            }
        }
        // Where the zooms stand: by touch one row, so a short board keeps room, in a corner where it covers no token, no door
        // nor the square tapped once, or else never the fighter picked; with a mouse a column at the bottom right.
        val row = with(density) { Size((Sizes.fingertip * 3 + Sizes.near * 2).toPx(), Sizes.fingertip.toPx()) }
        val tokenSquares = fighters.mapNotNull { it.square }
        val zoomsAt = { shown: List<Rect> ->
            if (!touched) Alignment.BottomEnd else zoomRowAt(framing.frame, row, with(density) { Sizes.near.toPx() }, view, tokenSquares + board.doors + listOfNotNull(pointed), pickedSquare, shown)
        }
        val zoomsShownAt = { corner: Alignment ->
            with(density) {
                val across = if (touched) Sizes.fingertip * 3 + Sizes.near * 2 else Sizes.fingertip
                val down = if (touched) Sizes.fingertip else Sizes.fingertip * 3 + Sizes.near * 2
                val inset = Sizes.near.roundToPx()
                val size = IntSize(across.roundToPx(), down.roundToPx())
                val at = corner.align(size, IntSize(constraints.maxWidth - inset * 2, constraints.maxHeight - inset * 2), LayoutDirection.Ltr)
                Rect(Offset((at.x + inset).toFloat(), (at.y + inset).toFloat()), size.toSize())
            }
        }
        // The slip beside the square pointed at, over it, under it, left or right of it, clear of the zooms where they
        // stand before it is shown and of the tokens where there is room.
        val measurer = rememberTextMeasurer()
        val slipStyle = MaterialTheme.typography.titleSmall
        val warningStyle = MaterialTheme.typography.bodySmall
        val slip = spotAt(pointed ?: offered)?.let { spot ->
            // The slip is at most the frame's width less a gap each side, its words that less its own padding.
            val room = with(density) { Constraints(maxWidth = (framing.frame.width - (Sizes.near * 4).toPx()).roundToInt().coerceAtLeast(0)) }
            val cost = measurer.measure(spot.cost ?: spot.said, slipStyle, constraints = room).size
            val warning = spot.warning?.let { measurer.measure(it, warningStyle, constraints = room).size }
            val size = with(density) {
                Size(maxOf(cost.width, warning?.width ?: 0) + (Sizes.near * 2).toPx(), cost.height + (warning?.height ?: 0) + (Sizes.near / 2).toPx())
            }
            slipPlace(spot.square, view, framing.frame, size, tokenSquares, listOf(zoomsShownAt(zoomsAt(emptyList())))).also { Cost(spot, it) }
        }
        // The shorter way's button, not while the hero's token is dragged, which takes a way of its own.
        val offeredSpot = spotAt(offered)?.takeIf { dragged == Offset.Zero }
        offeredSpot?.let { ShorterWayButton(it, view, framing.frame, slip, walk) }
        val button = offeredSpot?.let { density.shorterWayBox(it, view, framing.frame, slip, measurer, slipStyle) }
        // The zooms clear of the slip and the shorter way's button too; the slip kept clear of their corner, they keep it.
        val corner = zoomsAt(listOfNotNull(slip, button))
        // An attack's caption runs across the top of the board, or across its foot where the zooms take a top corner.
        val topTaken = corner == Alignment.TopEnd || corner == Alignment.TopStart
        Cues(play, fighters, view, onPlaying, onCuesDone, captionAt = if (topTaken) Alignment.BottomCenter else Alignment.TopCenter)
        val zooms: @Composable () -> Unit = {
            ZoomButton("+", ZOOM_IN, framing.zoomsIn(view)) { view = framing.zoomedIn(view) }
            ZoomButton("−", ZOOM_OUT, framing.zoomsOut(view)) { view = framing.zoomedOut(view) }
            ZoomButton("Fit", FIT, view != framing.fit()) { view = framing.fit() }
        }
        if (touched) {
            Row(
                Modifier.align(corner).padding(Sizes.near),
                horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            ) { zooms() }
        } else {
            Column(Modifier.align(Alignment.BottomEnd).padding(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) { zooms() }
        }
        // What lies over the board, such as the player's dice, clear of the tokens and the zooms where it can be.
        over(tokenSquares.map { Rect(view.corner(it), Size(view.side, view.side)) }, listOf(zoomsShownAt(corner)))
    }
}

/**
 * What walking to [spot] costs, or else what it is, on a dark slip standing [at] its place on the board, with the warning
 * of the foes the walk lets strike under it where there is one; read out as it shows.
 */
@Composable
private fun Cost(spot: Combat.Board.Spot, at: Rect) {
    Column(
        Modifier
            .layout { measurable, constraints ->
                val slip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = ceil(at.width).toInt()))
                layout(slip.width, slip.height) { slip.place(at.left.roundToInt(), at.top.roundToInt()) }
            }
            .background(Palette.slip, MaterialTheme.shapes.small)
            .padding(horizontal = Sizes.near, vertical = Sizes.near / 4)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(spot.said, spot.warning).joinToString(". ")
                liveRegion = LiveRegionMode.Polite
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(spot.cost ?: spot.said, style = MaterialTheme.typography.titleSmall, color = Palette.parchment, textAlign = TextAlign.Center)
        spot.warning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.parchment, textAlign = TextAlign.Center) }
    }
}

/**
 * Zooming by the mouse's wheel with Ctrl or ⌘ held: a notch away from the player zooms in about the pointer and one
 * towards them out, each by one step, told to [onZoom] as the factor and the point; the wheel alone is left to scroll.
 */
private fun Modifier.wheelZoomed(framing: Framing, onZoom: (Float, Offset) -> Unit): Modifier = pointerInput(framing) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val held = event.keyboardModifiers.isCtrlPressed || event.keyboardModifiers.isMetaPressed
            val change = event.changes.firstOrNull()
            if (event.type == PointerEventType.Scroll && held && change != null && change.scrollDelta.y != 0f) {
                onZoom(if (change.scrollDelta.y < 0) Battle.ZOOM_STEP else 1 / Battle.ZOOM_STEP, change.position)
                change.consume()
            }
        }
    }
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

/** What the cursor says of a square with no one on it and nothing to take there. */
internal const val NOTHING_THERE = "Nothing to do there."

/** What picking a fighter on the board is called, as Enter or a tap does. */
internal const val PICK = "Pick"

/** The tag the board is found by in tests. */
const val BOARD = "board"

/** What zooming in is called. */
internal const val ZOOM_IN = "Zoom in"

/** What zooming out is called. */
internal const val ZOOM_OUT = "Zoom out"

/** What fitting the whole board in view is called. */
internal const val FIT = "Fit the map"
