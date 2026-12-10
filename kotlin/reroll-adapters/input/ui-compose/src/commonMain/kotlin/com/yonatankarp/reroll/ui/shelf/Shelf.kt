package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Display
import com.yonatankarp.reroll.ui.look.Divider
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Plate
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.paper

/** The tag of a cover drawn on a card, for the tests that look for it. */
const val COVER = "cover"

/**
 * The menu's shelf: once there are saves, Continue, the newest that plays on ([onContinue]), under its adventure's
 * cover, with its adventure, who and where, and how long ago it was kept, and the way to every saved game ([onSaves]);
 * then the adventures there are, one card each, with its cover, title, levels and blurb; past a handful of them, a
 * filter by title ([onFilter]) above them. Picking a card sends it up ([onPick]). On a desktop the shelf is the open
 * book, Continue on the left page and the adventures on the right, two to a row; on a tablet or a phone one page that
 * scrolls, Continue at its top and its buttons pinned at its foot, in reach of a thumb, the cards two to a row on a
 * tablet and on a phone one above the other, each a row with a small cover.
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
    val listed = when (screen) {
        ShelfScreen.Listing -> null
        is ShelfScreen.Listed -> screen
    }
    when (width) {
        // With no save kept, the left page heads the shelf and holds its filter, and the right page the cards.
        WidthClass.Desktop -> when (val kept = listed?.takeIf { it.saves.isNotEmpty() }) {
            null -> Book(
                left = {
                    Choosing(phone = false)
                    listed?.let { Finding(it, onFilter) }
                },
                right = { listed?.takeIf { it.shown.isNotEmpty() }?.let { Cards(it, width, onPick, Modifier.verticalScroll(rememberScrollState())) } },
            )
            else -> Book(
                left = { Kept(kept, onContinue, onSaves) },
                right = {
                    Choosing(phone = false)
                    Box(Modifier.weight(1f)) { Listed(kept, width, onFilter, onPick, Modifier.verticalScroll(rememberScrollState())) }
                },
            )
        }
        WidthClass.Tablet, WidthClass.Phone -> Box(Modifier.fillMaxSize().paper()) {
            val kept = listed?.takeIf { it.saves.isNotEmpty() }
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                    verticalArrangement = Arrangement.spacedBy(Sizes.apart),
                ) {
                    kept?.continuing?.let { latest ->
                        Plate(Modifier.fillMaxWidth().aspectRatio(WIDE)) { Cover(latest.save.adventure.title, kept.covers[latest.save.adventure.id]) }
                        Resume(latest)
                    }
                    Choosing(phone = true, Modifier.padding(top = if (kept?.continuing != null) Sizes.wide else Sizes.near / 2))
                    listed?.let { Listed(it, width, onFilter, onPick) }
                }
                kept?.let { Pinned(it, onContinue, onSaves) }
            }
        }
    }
}

/** The heading the adventures stand under, with its divider. */
@Composable
private fun Choosing(phone: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        Display("Choose an adventure", phone)
        Divider(Modifier.padding(top = Sizes.apart, bottom = Sizes.margin))
    }
}

/**
 * The left page once a save is kept: Continue, when a save plays on, under its adventure's cover, naming the
 * adventure, who the save shows and where its story stands, and how long ago it was kept; then Continue itself, the
 * button to prefer, and the way to every saved game, counted.
 */
@Composable
private fun ColumnScope.Kept(screen: ShelfScreen.Listed, onContinue: (ListedSave.Kept) -> Unit, onSaves: () -> Unit) {
    val latest = screen.continuing
    if (latest != null) {
        Display(CONTINUE, phone = false)
        Divider(Modifier.padding(top = Sizes.apart, bottom = Sizes.margin))
        Plate(Modifier.weight(1f).fillMaxWidth()) { Cover(latest.save.adventure.title, screen.covers[latest.save.adventure.id]) }
        Resume(latest, Modifier.padding(top = Sizes.wide))
    }
    Row(Modifier.padding(top = Sizes.wide), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        latest?.let { BookButton(CONTINUE, { onContinue(it.save) }, look = ButtonLook.Filled) }
        BookButton("Load a game (${screen.saves.size})", onSaves)
    }
}

/** What Continue takes up: the save's adventure, who it shows and where its story stands, and how long ago it was kept. */
@Composable
private fun Resume(latest: ShelfScreen.Continuing, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
        Heading(latest.save.adventure.title)
        latest.where?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        Text(latest.kept, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The phone's pinned strip: Continue, filling it, and the way to every saved game, at the page's foot. */
@Composable
private fun Pinned(screen: ShelfScreen.Listed, onContinue: (ListedSave.Kept) -> Unit, onSaves: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().shadow(Sizes.lift).paper().padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
    ) {
        screen.continuing?.let { BookButton(CONTINUE, { onContinue(it.save) }, Modifier.weight(1f), look = ButtonLook.Filled) }
        BookButton("Load a game (${screen.saves.size})", onSaves)
    }
}

/** What the shelf finds, its filter and the cards it matches. */
@Composable
private fun Listed(
    screen: ShelfScreen.Listed,
    width: WidthClass,
    onFilter: (String) -> Unit,
    onPick: (AdventureCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        Finding(screen, onFilter)
        if (screen.shown.isNotEmpty()) Cards(screen, width, onPick)
    }
}

/**
 * Where there are no adventures, words saying so; past a handful of them, the filter by title, and, where it matches
 * none, words saying so.
 */
@Composable
private fun Finding(screen: ShelfScreen.Listed, onFilter: (String) -> Unit) {
    when {
        screen.adventures.isEmpty() -> Text("There are no adventures to play yet.", style = MaterialTheme.typography.bodyLarge)
        else -> {
            if (screen.filterable) Filter(screen.filter, onFilter)
            if (screen.shown.isEmpty()) {
                Text(
                    "No adventure's title has “${screen.wanted}” in it. Try a shorter word.",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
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
            focusedBorderColor = Palette.focus,
            unfocusedBorderColor = Palette.edge,
            cursorColor = Palette.ink,
            focusedPlaceholderColor = Palette.muted,
            unfocusedPlaceholderColor = Palette.muted,
        ),
    )
}

/** The adventures' cards, row by row: one to a row on a phone, two on a tablet or a desktop's page. */
@Composable
private fun Cards(screen: ShelfScreen.Listed, width: WidthClass, onPick: (AdventureCard) -> Unit, modifier: Modifier = Modifier) {
    val columns = when (width) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 2
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        screen.shown.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                row.forEach { adventure ->
                    Card(adventure, screen.covers[adventure.id], width, onPick, Modifier.weight(1f))
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** An adventure's card: its cover over its words, or on a phone beside them. */
@Composable
private fun Card(adventure: AdventureCard, cover: ImageBitmap?, width: WidthClass, onPick: (AdventureCard) -> Unit, modifier: Modifier) {
    BookCard({ onPick(adventure) }, modifier) {
        when (width) {
            WidthClass.Phone -> Row(Modifier.padding(Sizes.near), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                Box(Modifier.width(Sizes.thumbWidth).aspectRatio(THUMB).clip(MaterialTheme.shapes.small)) { Cover(adventure.title, cover) }
                Words(adventure, Modifier.padding(top = Sizes.near, end = Sizes.near))
            }
            WidthClass.Tablet, WidthClass.Desktop -> Column(Modifier.padding(Sizes.near)) {
                Box(Modifier.fillMaxWidth().aspectRatio(PORTRAIT).clip(MaterialTheme.shapes.small)) { Cover(adventure.title, cover) }
                Words(adventure, Modifier.padding(start = Sizes.near, top = Sizes.margin, end = Sizes.near, bottom = Sizes.near))
            }
        }
    }
}

/** An adventure's title, its levels when it names them, and its blurb. */
@Composable
private fun Words(adventure: AdventureCard, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text(adventure.title, style = MaterialTheme.typography.titleMedium)
        adventure.levels?.let { Text("Levels $it", style = MaterialTheme.typography.labelMedium) }
        adventure.blurb?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/**
 * An adventure's cover, filling its place, or where it has none or it is not read yet, a leather plate with its
 * [title] on it. The title beside it names the adventure, so neither is read out.
 */
@Composable
private fun Cover(title: String, cover: ImageBitmap?) {
    if (cover != null) {
        Image(cover, null, Modifier.fillMaxSize().testTag(COVER), contentScale = ContentScale.Crop)
    } else {
        Box(
            Modifier.fillMaxSize().clearAndSetSemantics {}.background(Palette.leather).padding(Sizes.near),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = Palette.leatherInk, textAlign = TextAlign.Center)
        }
    }
}

/** What Continue says, as its heading and its button. */
private const val CONTINUE = "Continue"

/** A cover's shape on a card standing up, five wide to six tall; a phone's small cover, four to five; and a plate across a phone, sixteen to nine. */
private const val PORTRAIT = 5f / 6f
private const val THUMB = 4f / 5f
private const val WIDE = 16f / 9f
