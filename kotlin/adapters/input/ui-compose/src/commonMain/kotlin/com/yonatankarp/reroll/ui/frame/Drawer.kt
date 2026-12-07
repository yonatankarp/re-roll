package com.yonatankarp.reroll.ui.frame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A drawer over the page, headed [title], put away by [onClose]: a sheet that comes up from below on a phone, swiped
 * down to close, and a narrow panel from the right on a tablet or desktop, as tall as what it holds, which leaves the
 * page in view and undimmed.
 * Back (a gesture, the Back button, Esc on desktop) closes it before it reaches the screen beneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Drawer(title: String, width: WidthClass, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    when (width) {
        WidthClass.Phone -> ModalBottomSheet(onDismissRequest = onClose, containerColor = Palette.panel) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Subheading(title)
                content()
            }
        }
        WidthClass.Tablet, WidthClass.Desktop -> {
            NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onClose)
            val shown = remember { MutableTransitionState(false).apply { targetState = true } }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                AnimatedVisibility(shown, enter = slideInHorizontally { it }) {
                    Surface(
                        Modifier.width(SIDE),
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        color = Palette.panel,
                        border = BorderStroke(1.dp, Palette.edge),
                        shadowElevation = 8.dp,
                    ) {
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Subheading(title, Modifier.weight(1f))
                                BookButton("Close", onClose)
                            }
                            content()
                        }
                    }
                }
            }
        }
    }
}

/** How wide the drawer is beside the page. */
private val SIDE = 360.dp
