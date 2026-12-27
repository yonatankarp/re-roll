package com.yonatankarp.reroll.ui.frame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.LocalSmallRibbons
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * A drawer over the page, a folio, headed [title] beside what [head] holds (a folio's ribbons) and its Close, put away by
 * [onClose]: a sheet that comes up from below on a phone, opened to its full height at once and also put away by a swipe
 * down or a tap above it, its ribbons drawn small, and on a tablet or desktop a folio from the right covering the right page, from under the bar
 * to the foot, which leaves the left page in view. Its header stays in place over a hairline, and only what it holds
 * below scrolls, in [scroll], when it is taller than the window. [modifier] is laid on the whole of it, its header among
 * it, and the frame's keys ([LocalShortcuts]) are read in it as on the page, so a phone's sheet, drawn apart from the
 * frame, takes them too. Back (a gesture, the Back button, Esc on desktop) closes it before it reaches the screen
 * beneath. A folio that is the decision waited on has no Close ([closes] false): Back still puts it away through
 * [onClose], and its own last step does too; on a phone it lies in the page's place under the bar, with no scrim,
 * so the bars stay in reach. A screen reader is told the pane by its title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Drawer(
    title: String,
    width: WidthClass,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    closes: Boolean = true,
    head: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onClose)
    val shortcuts = LocalShortcuts.current
    val panel: @Composable (Modifier) -> Unit = { padding ->
        Column(modifier.onKeyEvent(shortcuts).semantics { paneTitle = title }.then(padding), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            Header(title, onClose.takeIf { closes }, head)
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(Sizes.apart), content = content)
        }
    }
    when (width) {
        // No drag handle: the sheet is swiped by any part of it, and a handle would only be a stop for the keyboard. Half
        // open, a long drawer would show neither its header nor the end of what it holds.
        WidthClass.Phone -> CompositionLocalProvider(LocalSmallRibbons provides true) {
            val inset = Modifier.padding(start = Sizes.margin, end = Sizes.margin, bottom = Sizes.sheetFoot)
            if (closes) {
                ModalBottomSheet(
                    onDismissRequest = onClose,
                    sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
                    containerColor = Palette.panel,
                    dragHandle = null,
                ) { panel(inset) }
            } else {
                // A folio that is the decision waited on lies in the page's place, under the bar, with no scrim: the
                // bars stay in reach, and neither a stray tap nor a swipe puts it away, only Back and its own way out.
                Surface(Modifier.fillMaxSize(), color = Palette.panel) { panel(inset.padding(top = Sizes.margin)) }
            }
        }
        WidthClass.Tablet, WidthClass.Desktop -> {
            // Where the system asks for less motion, the drawer is in place from its first frame.
            val still = LocalStill.current
            val shown = remember { MutableTransitionState(still).apply { targetState = true } }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                AnimatedVisibility(shown, enter = slideInHorizontally { it }) {
                    Surface(
                        Modifier.widthIn(min = Sizes.drawer).fillMaxWidth(RIGHT_PAGE).fillMaxHeight().testTag(FOLIO),
                        shape = MaterialTheme.shapes.small,
                        color = Palette.panel,
                        // Flat on the page, edged by a hairline: a reading surface casts no shadow.
                        border = BorderStroke(Sizes.line, Palette.cardEdge),
                    ) {
                        panel(Modifier.padding(start = Sizes.wide, end = Sizes.wide, bottom = Sizes.margin))
                    }
                }
            }
        }
    }
}

/**
 * A folio's header over a hairline: its [title] in the title face, what [head] holds after it (going on to a line of
 * its own where the two do not fit), and its Close, a ringed cross read out as Close, which calls [onClose].
 */
@Composable
private fun Header(title: String, onClose: (() -> Unit)?, head: @Composable () -> Unit) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Sizes.wide),
                verticalArrangement = Arrangement.spacedBy(Sizes.near),
                itemVerticalAlignment = Alignment.Top,
            ) {
                Heading(title, Modifier.padding(top = Sizes.apart))
                head()
            }
            onClose?.let { CloseButton(it) }
        }
        HorizontalDivider(Modifier.padding(top = Sizes.near), thickness = Sizes.line, color = Palette.edge)
    }
}

/** A folio's Close: a cross in a ring, a fingertip across, read out as Close, ringed with the keyboard's focus. */
@Composable
private fun CloseButton(onClose: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val pressed by presses.collectIsPressedAsState()
    Box(
        Modifier.focusRing(focused, CircleShape, Palette.focus)
            .size(Sizes.fingertip)
            .background(if (pressed) Palette.wash else Color.Transparent, CircleShape)
            .border(Sizes.control, Palette.edge, CircleShape)
            .clickable(presses, null, role = Role.Button, onClick = onClose)
            .semantics { contentDescription = CLOSE },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Glyph.Close.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink)
    }
}

/** What a folio's Close is read out as. */
const val CLOSE = "Close"

/** What a tablet's or desktop's folio is found by. */
internal const val FOLIO = "folio"

/** The share of the window a folio covers on a tablet or desktop: the right page. */
private const val RIGHT_PAGE = 0.5f
