package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing
import com.yonatankarp.reroll.ui.look.paper

/**
 * The game screen while a fight goes on, as the mocks lay it out. On a desktop the [board] wide on the page and the
 * [actions] in a panel of page beside it. On a tablet or a phone the board above, and the actions in a sheet at the foot,
 * pulled up by its handle (a tap or a drag) to show more of them and let down again, and pulled up as a fighter is
 * [picked]; a square tapped once on the board ([tapped]) is offered there with Confirm, which takes it ([onConfirm]),
 * under the warning of the foes walking there lets strike where there is one.
 * The choice that ends the turn ([endTurn]) is pinned at the foot of the panel or the sheet, where Confirm, the next step
 * once a square is tapped, takes its place on the sheet. On a phone the board may be shown alone ([mapped]), filling the
 * screen with no sheet, so the player can look about the map. The panel and the sheet are the DM's screen, a flat page
 * set off from the board by a hairline, and what is pinned at the sheet's foot lies flat on it too.
 */
@Composable
internal fun Battlefield(
    width: WidthClass,
    mapped: Boolean,
    picked: ActorId?,
    tapped: Combat.Board.Spot?,
    onConfirm: (Combat.Board.Spot) -> Unit,
    endTurn: (@Composable () -> Unit)?,
    board: @Composable (Modifier) -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    when (width) {
        WidthClass.Desktop -> Row(Modifier.fillMaxSize().paper()) {
            board(Modifier.weight(1f).fillMaxHeight().padding(Sizes.margin))
            VerticalDivider(thickness = Sizes.line, color = Palette.cardEdge)
            Column(
                Modifier.width(Battle.panel).fillMaxHeight().paper().padding(Sizes.margin),
                verticalArrangement = Arrangement.spacedBy(Sizes.margin),
            ) {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = actions)
                endTurn?.invoke()
            }
        }
        WidthClass.Tablet, WidthClass.Phone -> BoxWithConstraints(Modifier.fillMaxSize()) {
            var raised by remember { mutableStateOf(false) }
            // Each pick pulls the sheet up, so every action aimed at the fighter shows; the sheet let down by hand, or the
            // pick put away, leaves it where it is until the next pick.
            LaunchedEffect(picked) { if (picked != null) raised = true }
            val room = maxHeight
            Column(Modifier.fillMaxSize()) {
                board(Modifier.weight(1f).fillMaxWidth().padding(start = Sizes.margin, top = Sizes.near, end = Sizes.margin))
                if (!mapped) Column(Modifier.fillMaxWidth().height(room * if (raised) Battle.SHEET_RAISED else Battle.SHEET_LOWERED).paper()) {
                    HorizontalDivider(thickness = Sizes.line, color = Palette.cardEdge)
                    Handle(raised) { raised = it }
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = Sizes.phoneMargin),
                        verticalArrangement = Arrangement.spacedBy(Sizes.margin),
                        content = actions,
                    )
                    when {
                        // The warning of the foes the walk lets strike stands over Confirm, so it is read before the walk is taken.
                        tapped != null -> Foot {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                                tapped.warning?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.ink) }
                                BookButton("$CONFIRM: ${tapped.said}", { onConfirm(tapped) }, Modifier.fillMaxWidth(), look = ButtonLook.Primary)
                            }
                        }
                        endTurn != null -> Foot { Box(Modifier.weight(1f)) { endTurn() } }
                    }
                }
            }
        }
    }
}

/** The strip at the foot of the sheet holding the next step in reach of a thumb, flat on the sheet under a hairline. */
@Composable
private fun Foot(content: @Composable RowScope.() -> Unit) {
    HorizontalDivider(thickness = Sizes.line, color = Palette.cardEdge)
    Row(Modifier.fillMaxWidth().padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin), horizontalArrangement = Arrangement.spacedBy(Sizes.apart), content = content)
}

/**
 * The sheet's handle, a fingertip tall across its top: a tap, Enter or a drag up pulls the sheet up ([onRaise] with
 * true), and a tap or a drag down lets it down again; read out as what it would do.
 */
@Composable
private fun Handle(raised: Boolean, onRaise: (Boolean) -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val said = if (raised) LOWER_ACTIONS else RAISE_ACTIONS
    Box(
        Modifier.fillMaxWidth().height(Sizes.fingertip)
            .focusRing(focused, MaterialTheme.shapes.small, Palette.focus)
            .clickable(presses, null, role = Role.Button) { onRaise(!raised) }
            .pointerInput(raised) {
                detectVerticalDragGestures { change, by ->
                    change.consume()
                    if (by < 0) onRaise(true) else if (by > 0) onRaise(false)
                }
            }
            .clearAndSetSemantics {
                contentDescription = said
                role = Role.Button
                onClick {
                    onRaise(!raised)
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(Battle.handle).background(Palette.edge, MaterialTheme.shapes.small))
    }
}

/** What Confirm, taking the square tapped once, says. */
internal const val CONFIRM = "Confirm"

/** What the handle of the lowered sheet of actions is read out as. */
internal const val RAISE_ACTIONS = "Pull up the actions"

/** What the handle of the pulled-up sheet of actions is read out as. */
internal const val LOWER_ACTIONS = "Let the actions down"
