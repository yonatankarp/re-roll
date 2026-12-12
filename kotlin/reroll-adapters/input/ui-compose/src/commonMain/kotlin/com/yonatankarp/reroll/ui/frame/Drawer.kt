package com.yonatankarp.reroll.ui.frame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.LocalStill

/**
 * A drawer over the page, headed [title] beside its Close, put away by [onClose]: a sheet that comes up from below on a
 * phone, opened to its full height at once and also put away by a swipe down or a tap above it, and a narrow panel from
 * the right on a tablet or desktop, under the bar, as tall as what it holds, which
 * leaves the page in view and undimmed. Its title, Close and what [head] holds (a drawer's tabs) stay in place, and only
 * what it holds below them scrolls, in [scroll], when it is taller than the window. [modifier] is laid on the whole of
 * it, its header among it, and the frame's keys ([LocalShortcuts]) are read in it as on the page, so a phone's sheet,
 * drawn apart from the frame, takes them too. Back (a gesture, the Back button, Esc on desktop)
 * closes it before it reaches the screen beneath. A screen reader is told the pane by its title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Drawer(
    title: String,
    width: WidthClass,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    head: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onClose)
    val shortcuts = LocalShortcuts.current
    val panel: @Composable (Modifier) -> Unit = { padding ->
        Column(modifier.onKeyEvent(shortcuts).semantics { paneTitle = title }.then(padding), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            Header(title, onClose)
            head()
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(Sizes.apart), content = content)
        }
    }
    when (width) {
        // No drag handle: the sheet is swiped by any part of it, and a handle would only be a stop for the keyboard. Half
        // open, a long drawer would show neither its header nor the end of what it holds.
        WidthClass.Phone -> ModalBottomSheet(
            onDismissRequest = onClose,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Palette.panel,
            dragHandle = null,
        ) {
            panel(Modifier.padding(start = Sizes.margin, top = Sizes.margin, end = Sizes.margin, bottom = Sizes.sheetFoot))
        }
        WidthClass.Tablet, WidthClass.Desktop -> {
            // Where the system asks for less motion, the drawer is in place from its first frame.
            val still = LocalStill.current
            val shown = remember { MutableTransitionState(still).apply { targetState = true } }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                AnimatedVisibility(shown, enter = slideInHorizontally { it }) {
                    Surface(
                        Modifier.width(Sizes.drawer),
                        shape = MaterialTheme.shapes.large,
                        color = Palette.panel,
                        border = BorderStroke(Sizes.line, Palette.edge),
                        shadowElevation = Sizes.float,
                    ) {
                        panel(Modifier.padding(Sizes.margin))
                    }
                }
            }
        }
    }
}

/** A drawer's [title], a folio's heading, and its Close, which calls [onClose]. */
@Composable
private fun Header(title: String, onClose: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        Heading(title, Modifier.weight(1f))
        BookButton("Close", onClose)
    }
}
