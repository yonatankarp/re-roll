package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** The tag of a cover drawn on a card, for the tests that look for it. */
const val COVER = "cover"

/**
 * The menu's shelf: once there are saves, Continue, the newest that plays on ([onContinue]), with its adventure, who
 * and where, and how long ago it was kept, and the way to every saved game ([onSaves]); then the adventures there are,
 * one card each, with its cover, title, levels and blurb; past a handful of them, a filter by title ([onFilter]) above
 * them. Picking a card sends it up ([onPick]). On a phone the cards stand in one column of rows with a small cover;
 * wider, side by side with a larger one, two to a row on a tablet and three on a desktop, whose shelf takes the page's
 * width.
 */
@Composable
fun Shelf(
    screen: ShelfScreen,
    width: WidthClass,
    onFilter: (String) -> Unit,
    onPick: (AdventureCard) -> Unit,
    onContinue: (ListedSave.Kept) -> Unit,
    onSaves: () -> Unit,
) {
    val widest = if (width == WidthClass.Desktop) Sizes.page else Sizes.column
    Box(Modifier.fillMaxWidth().padding(Sizes.margin), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = widest).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
            Heading("Choose an adventure")
            when (screen) {
                ShelfScreen.Listing -> Unit
                is ShelfScreen.Listed -> {
                    if (screen.saves.isNotEmpty()) Kept(screen, onContinue, onSaves)
                    Listed(screen, width, onFilter, onPick)
                }
            }
        }
    }
}

/**
 * Continue, when a save plays on: a card naming the adventure, who the save shows and where its story stands, and how
 * long ago it was kept, read out in that order after "Continue"; then the way to every saved game, counted.
 */
@Composable
private fun Kept(screen: ShelfScreen.Listed, onContinue: (ListedSave.Kept) -> Unit, onSaves: () -> Unit) {
    screen.continuing?.let { latest ->
        BookCard({ onContinue(latest.save) }, Modifier.widthIn(max = Sizes.column).fillMaxWidth()) {
            Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text("Continue", style = MaterialTheme.typography.labelLarge, color = Palette.accent)
                Text(latest.save.adventure.title, style = MaterialTheme.typography.titleMedium)
                latest.where?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(latest.kept, style = MaterialTheme.typography.labelMedium, color = Palette.muted)
            }
        }
    }
    BookButton("Load a game (${screen.saves.size})", onSaves)
}

@Composable
private fun Listed(screen: ShelfScreen.Listed, width: WidthClass, onFilter: (String) -> Unit, onPick: (AdventureCard) -> Unit) {
    if (screen.adventures.isEmpty()) {
        Text("There are no adventures to play yet.", style = MaterialTheme.typography.bodyLarge)
        return
    }
    if (screen.filterable) Filter(screen.filter, onFilter)
    if (screen.shown.isEmpty()) {
        Text(
            "No adventure's title has “${screen.wanted}” in it. Try a shorter word.",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        Cards(screen, width, onPick)
    }
}

@Composable
private fun Filter(filter: String, onFilter: (String) -> Unit) {
    OutlinedTextField(
        filter,
        onFilter,
        Modifier.fillMaxWidth().semantics { contentDescription = "Filter adventures" },
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = { Text("Filter adventures", style = MaterialTheme.typography.bodyLarge) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Palette.panel,
            unfocusedContainerColor = Palette.panel,
            focusedBorderColor = Palette.accent,
            unfocusedBorderColor = Palette.edge,
            cursorColor = Palette.ink,
            focusedPlaceholderColor = Palette.muted,
            unfocusedPlaceholderColor = Palette.muted,
        ),
    )
}

@Composable
private fun Cards(screen: ShelfScreen.Listed, width: WidthClass, onPick: (AdventureCard) -> Unit) {
    val columns = when (width) {
        WidthClass.Phone -> 1
        WidthClass.Tablet -> 2
        WidthClass.Desktop -> 3
    }
    LazyVerticalGrid(
        GridCells.Fixed(columns),
        horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
        verticalArrangement = Arrangement.spacedBy(Sizes.margin),
    ) {
        items(screen.shown, key = { it.id.value }) { adventure ->
            Card(adventure, screen.covers[adventure.id], width, onPick)
        }
    }
}

@Composable
private fun Card(adventure: AdventureCard, cover: ImageBitmap?, width: WidthClass, onPick: (AdventureCard) -> Unit) {
    val (coverWidth, coverHeight) = when (width) {
        WidthClass.Phone -> Sizes.thumbWidth to Sizes.thumbHeight
        WidthClass.Tablet, WidthClass.Desktop -> Sizes.coverWidth to Sizes.coverHeight
    }
    BookCard({ onPick(adventure) }, Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            Cover(adventure.title, cover, coverWidth, coverHeight)
            Column(
                Modifier.padding(vertical = Sizes.apart).padding(end = Sizes.apart),
                verticalArrangement = Arrangement.spacedBy(Sizes.near),
            ) {
                Text(adventure.title, style = MaterialTheme.typography.titleMedium)
                adventure.levels?.let { Text("Levels $it", style = MaterialTheme.typography.labelMedium) }
                adventure.blurb?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/**
 * An adventure's cover, or where it has none or it is not read yet, a leather plate with its [title] on it. The card's
 * title names the adventure, so neither is read out.
 */
@Composable
private fun Cover(title: String, cover: ImageBitmap?, width: Dp, height: Dp) {
    if (cover != null) {
        Image(cover, null, Modifier.size(width, height).testTag(COVER), contentScale = ContentScale.Crop)
    } else {
        Box(
            Modifier.size(width, height).clearAndSetSemantics {}.background(Palette.leather).padding(Sizes.near),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = Palette.leatherInk, textAlign = TextAlign.Center)
        }
    }
}
