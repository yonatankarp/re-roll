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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A drawer over the page, headed [title] beside its Close, put away by [onClose]: a sheet that comes up from below on a
 * phone, also put away by a swipe down or a tap above it, and a narrow panel from the right on a tablet or desktop, as
 * tall as what it holds, which leaves the page in view and undimmed. What it holds scrolls in [scroll] when it is taller
 * than the window, and [modifier] is laid on it, its header among it, so keys pressed in it can be read there.
 * Back (a gesture, the Back button, Esc on desktop) closes it before it reaches the screen beneath. A screen reader is
 * told the pane by its title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Drawer(
    title: String,
    width: WidthClass,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onClose)
    when (width) {
        // No drag handle: the sheet is swiped by any part of it, and a handle would only be a stop for the keyboard.
        WidthClass.Phone -> ModalBottomSheet(onDismissRequest = onClose, containerColor = Palette.panel, dragHandle = null) {
            Column(
                modifier.semantics { paneTitle = title }.verticalScroll(scroll)
                    .padding(start = Sizes.margin, top = Sizes.margin, end = Sizes.margin, bottom = Sizes.sheetFoot),
                verticalArrangement = Arrangement.spacedBy(Sizes.apart),
            ) {
                Header(title, onClose)
                content()
            }
        }
        WidthClass.Tablet, WidthClass.Desktop -> {
            val shown = remember { MutableTransitionState(false).apply { targetState = true } }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                AnimatedVisibility(shown, enter = slideInHorizontally { it }) {
                    Surface(
                        Modifier.width(Sizes.drawer),
                        shape = MaterialTheme.shapes.large,
                        color = Palette.panel,
                        border = BorderStroke(Sizes.line, Palette.edge),
                        shadowElevation = Sizes.drawerLift,
                    ) {
                        Column(
                            modifier.semantics { paneTitle = title }.verticalScroll(scroll).padding(Sizes.margin),
                            verticalArrangement = Arrangement.spacedBy(Sizes.apart),
                        ) {
                            Header(title, onClose)
                            content()
                        }
                    }
                }
            }
        }
    }
}

/** A drawer's [title], and its Close, which calls [onClose]. */
@Composable
private fun Header(title: String, onClose: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        Subheading(title, Modifier.weight(1f))
        BookButton("Close", onClose)
    }
}
