package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.ui.frame.LocalWidthClass

/** The shelf as the frame shows it: its holder over [listAdventures], drawn at the frame's width class. */
@Composable
fun ShelfRoute(listAdventures: ListAdventures) {
    val scope = rememberCoroutineScope()
    val holder = remember(listAdventures) { ShelfHolder(listAdventures, scope) }
    val screen by holder.screen.collectAsState()
    Shelf(screen, LocalWidthClass.current)
}
