package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette

/**
 * The menu's shelf: the adventures there are, one card each, by id until the cards carry titles and covers. On a phone
 * they stand in one column of rows; wider, they sit side by side, two to a row on a tablet and three on a desktop.
 */
@Composable
fun Shelf(screen: ShelfScreen, width: WidthClass) {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = COLUMN).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Heading("Choose an adventure")
            when (screen) {
                ShelfScreen.Listing -> Unit
                is ShelfScreen.Listed ->
                    if (screen.adventures.isEmpty()) {
                        Text("There are no adventures to play yet.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Adventures(screen.adventures, width)
                    }
            }
        }
    }
}

@Composable
private fun Adventures(adventures: List<PluginId>, width: WidthClass) {
    val (columns, height) = when (width) {
        WidthClass.Phone -> 1 to ROW
        WidthClass.Tablet -> 2 to CARD
        WidthClass.Desktop -> 3 to CARD
    }
    LazyVerticalGrid(
        GridCells.Fixed(columns),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(adventures, key = { it.value }) { adventure -> Card(adventure, height) }
    }
}

@Composable
private fun Card(adventure: PluginId, height: Dp) {
    Surface(
        Modifier.fillMaxWidth().heightIn(min = height),
        shape = MaterialTheme.shapes.medium,
        color = Palette.panel,
        border = BorderStroke(1.dp, Palette.edge),
        shadowElevation = 2.dp,
    ) {
        Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
            Text(adventure.value, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

/** The reading column the menu shares with the story. */
private val COLUMN = 760.dp

/** A card's height on a phone, where it is a row. */
private val ROW = 72.dp

/** A card's height side by side. */
private val CARD = 160.dp
