package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.MENU_UNREAD
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.ONE_MOMENT
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.WidthClass.Desktop
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Display
import com.yonatankarp.reroll.ui.look.Divider
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.KeyHint
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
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
 * book, Continue on the left page and the adventures on the right, two to a row and a page of them at a time; on a tablet or a phone one page that
 * scrolls, Continue at its top and its buttons pinned at its foot, in reach of a thumb, the cards two to a row on a
 * tablet and on a phone one above the other, each a row with a small cover. While the adventures are listed it says
 * so; where they or the saves cannot be read, it says that, with Try again ([onRetry]). Where the game has a content
 * folder, the shelf offers to show it ([onOpenFolder]) and to install a zip in it ([onInstallZip]), with what came of
 * the last press above them: under the adventures on a phone, and at the foot of a desktop's left page. Where the game
 * has a Store or a book library, their buttons ([onStore], [onLibrary]) stand on a row of their own above them.
 */
@Composable
fun Shelf(
    screen: ShelfScreen,
    width: WidthClass,
    onFilter: (String) -> Unit,
    onPick: (AdventureCard) -> Unit,
    onContinue: (ListedSave.Kept) -> Unit,
    onSaves: () -> Unit,
    onRetry: () -> Unit = {},
    onOpenFolder: () -> Unit = {},
    onInstallZip: () -> Unit = {},
    onStore: (() -> Unit)? = null,
    onLibrary: (() -> Unit)? = null,
) {
    val folder = @Composable { modifier: Modifier ->
        val install = (screen as? ShelfScreen.Listed)?.install
        if (screen is ShelfScreen.Listed && (install != null || onStore != null || onLibrary != null)) {
            Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                if (onStore != null || onLibrary != null) BooksRow(onStore, onLibrary)
                if (install != null) ContentFolder(install, onOpenFolder, onInstallZip, Modifier)
            }
        }
    }
    val listed = when (screen) {
        ShelfScreen.Listing -> null
        is ShelfScreen.Listed -> screen
        is ShelfScreen.Failed -> return Unread(screen, width, onRetry)
    }
    val paging = remember(listed?.shown) { Paging() }
    // A card's number key picks it while it is drawn: on a desktop, only the open page's cards are.
    val numbers = remember { NumberKeys() }
    val keys = Modifier.onKeyEvent { event ->
        val card = numbers.picked(event)?.let { it - 1 }?.takeIf { width != Desktop || it / Desktop.columns in paging.openRows }
            ?.let { listed?.shown?.getOrNull(it) }
        card?.let(onPick)
        card != null
    }.holdsTheKeyboard(listed?.shown, fromTheTop = true)
    when (width) {
        // With no save kept, the left page heads the shelf and holds its filter, and the right page the cards.
        WidthClass.Desktop -> {
            // Page Down and Page Up turn the cards' pages from anywhere in the book: a card, the filter or the buttons.
            val turning = Modifier.onPreviewKeyEvent { event -> event.turnsBy()?.let { paging.turn(it, byKey = true) } != null }.then(keys)
            when (val kept = listed?.takeIf { it.saves.isNotEmpty() }) {
                null -> Book(
                    left = {
                        Choosing(phone = false)
                        listed?.let { Finding(it, onFilter) } ?: Waiting(ONE_MOMENT)
                        listed?.shown?.firstOrNull()?.let { Frontispiece(it, listed.covers[it.id], Modifier.weight(1f).padding(top = Sizes.margin)) }
                        folder(Modifier.weight(1f).fillMaxWidth().wrapContentHeight(Alignment.Bottom))
                    },
                    right = {
                        listed?.takeIf { it.shown.isNotEmpty() }?.let {
                            PagedCards(it, paging, onPick, Modifier.weight(1f))
                            Hint()
                        }
                    },
                    modifier = turning,
                )
                else -> Book(
                    left = {
                        Kept(kept, onContinue, onSaves)
                        folder(Modifier.padding(top = Sizes.wide))
                    },
                    right = {
                        Choosing(phone = false)
                        Finding(kept, onFilter)
                        if (kept.shown.isNotEmpty()) {
                            PagedCards(kept, paging, onPick, Modifier.weight(1f).padding(top = if (kept.filterable) Sizes.margin else 0.dp))
                            Hint()
                        }
                    },
                    modifier = turning,
                )
            }
        }
        WidthClass.Tablet, WidthClass.Phone -> Box(Modifier.fillMaxSize().paper().then(keys)) {
            val kept = listed?.takeIf { it.saves.isNotEmpty() }
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                    verticalArrangement = Arrangement.spacedBy(Sizes.apart),
                ) {
                    kept?.continuing?.let { latest ->
                        Plate(Modifier.fillMaxWidth().aspectRatio(WIDE)) { Cover(latest.save.adventure.title, latest.painting ?: kept.covers[latest.save.adventure.id]) }
                        Resume(latest)
                    }
                    Choosing(phone = true, Modifier.padding(top = if (kept?.continuing != null) Sizes.wide else Sizes.near / 2))
                    listed?.let { Listed(it, width, onFilter, onPick) } ?: Waiting(ONE_MOMENT)
                    folder(Modifier.padding(top = Sizes.wide))
                }
                kept?.let { PinnedButtons(it, onContinue, onSaves) }
            }
        }
    }
}

/**
 * A shelf whose adventures or saves could not be read: saying so under its heading, with Try again ([onRetry]) and
 * what went wrong folded under Details; on a desktop on the open book's right page, where the adventures stand, on a
 * tablet or a phone on its one page, Try again pinned at its foot.
 */
@Composable
private fun Unread(failed: ShelfScreen.Failed, width: WidthClass, onRetry: () -> Unit) {
    val told = @Composable { phone: Boolean ->
        Display(MENU_UNREAD, phone)
        Divider(Modifier.padding(top = Sizes.apart, bottom = Sizes.margin))
        key(failed.attempt) { NoticeLine(failed.notice, onRetry = onRetry.takeIf { !phone }) }
    }
    when (width) {
        WidthClass.Desktop -> Book(left = {}, right = { told(false) })
        WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize().paper()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
            ) { told(true) }
            Pinned { BookButton(TRY_AGAIN, onRetry, Modifier.weight(1f), look = ButtonLook.Primary) }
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
        Plate(Modifier.weight(1f).fillMaxWidth()) { Cover(latest.save.adventure.title, latest.painting ?: screen.covers[latest.save.adventure.id]) }
        Resume(latest, Modifier.padding(top = Sizes.wide))
    }
    Row(Modifier.padding(top = Sizes.wide), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        latest?.let { BookButton(CONTINUE, { onContinue(it.save) }, look = ButtonLook.Primary) }
        BookButton("Load a game (${screen.saves.size})", onSaves)
    }
}

/**
 * The left page's frontispiece while no save is kept: the first [adventure] on the shelf, its [cover] large in its
 * plate, its title, levels and blurb under it. Its card on the right page is the one read out and pressed, so this is
 * not read out again.
 */
@Composable
private fun Frontispiece(adventure: AdventureCard, cover: ImageBitmap?, modifier: Modifier) {
    Column(modifier.fillMaxWidth().testTag(FRONTISPIECE).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        // Drawn apart from the card's cover, so the card's alone is the one tagged as read.
        Plate(Modifier.weight(1f).fillMaxWidth()) {
            cover?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Cover(adventure.title, null)
        }
        Heading(adventure.title, Modifier.padding(top = Sizes.near))
        adventure.levels?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        adventure.blurb?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
}

/** The tag of the left page's frontispiece, for the tests that look for it. */
internal const val FRONTISPIECE = "frontispiece"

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
private fun PinnedButtons(screen: ShelfScreen.Listed, onContinue: (ListedSave.Kept) -> Unit, onSaves: () -> Unit) {
    Pinned {
        screen.continuing?.let { BookButton(CONTINUE, { onContinue(it.save) }, Modifier.weight(1f), look = ButtonLook.Primary) }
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
) {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        Finding(screen, onFilter)
        if (screen.shown.isNotEmpty()) Cards(screen, width, onPick)
    }
}

/**
 * First what is told of each folder of adventures that is not read; then, where there are no adventures, words saying
 * so; past a handful of them, the filter by title, and, where it matches none, words saying so.
 */
@Composable
private fun Finding(screen: ShelfScreen.Listed, onFilter: (String) -> Unit) {
    screen.unread.forEach { NoticeLine(it) }
    when {
        screen.adventures.isEmpty() -> Text(
            if (screen.install == null) "There are no adventures to play yet."
            else "There are no adventures here yet. Install one from a zip, or open the content folder and put one there.",
            style = MaterialTheme.typography.bodyLarge,
        )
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
    // A digit is the filter's to write: its key goes no further, to pick a card.
    val numbers = remember { NumberKeys() }
    OutlinedTextField(
        filter,
        onFilter,
        Modifier.fillMaxWidth().semantics { contentDescription = "Filter adventures" }.onKeyEvent { numbers.picked(it) != null },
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

/**
 * The content folder's buttons, which take no press while a zip is picked or installed ([install] working), and
 * above them what came of the last press: what was installed, or what went wrong.
 */
@Composable
private fun ContentFolder(install: ShelfScreen.Install, onOpen: () -> Unit, onInstall: () -> Unit, modifier: Modifier) {
    val idle = install != ShelfScreen.Install.Working
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        when (install) {
            ShelfScreen.Install.Offered, ShelfScreen.Install.Working -> Unit
            is ShelfScreen.Install.Installed -> Text(
                install.said,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyLarge,
            )
            is ShelfScreen.Install.Failed -> NoticeLine(install.notice)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            BookButton(OPEN_FOLDER, onOpen, enabled = idle, description = "$OPEN_FOLDER: add your own adventures and rules there")
            BookButton(INSTALL_ZIP, onInstall, enabled = idle, description = "$INSTALL_ZIP: one plugin, or a book laid out like the content folder")
        }
    }
}

/** The shelf's row of the ways to more books and to reading them: the Store ([onStore]) and the book library ([onLibrary]). */
@Composable
private fun BooksRow(onStore: (() -> Unit)?, onLibrary: (() -> Unit)?) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        onStore?.let { BookButton(STORE, it, description = "$STORE: add books and adventures from a GitHub repository") }
        onLibrary?.let { BookButton(BOOK_LIBRARY, it, description = "$BOOK_LIBRARY: read the rules and your books") }
    }
}

/** What the Store's button on the shelf says. */
internal const val STORE = "Store"

/** What the book library's button on the shelf says. */
internal const val BOOK_LIBRARY = "Book library"

/** What the content folder's buttons say. */
internal const val OPEN_FOLDER = "Open content folder"
internal const val INSTALL_ZIP = "Install from a zip"

/** The adventures' cards, row by row: one to a row on a phone, two on a tablet. */
@Composable
private fun Cards(screen: ShelfScreen.Listed, width: WidthClass, onPick: (AdventureCard) -> Unit) {
    val columns = width.columns
    Column(Modifier.movedByArrows(), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        screen.shown.chunked(columns).forEachIndexed { index, row -> CardRow(row, index * columns, columns, screen, width, onPick) }
    }
}

/**
 * One row of cards, [columns] wide, after the [before] cards of the rows above it, each with the seal of its number,
 * the last row's empty places left empty, [first] on its first card. Where a row holds more than one card, its covers
 * stand over their words: every card of the row then has the same cover, as tall as the card's width allows and no
 * taller than the row's room leaves beside the tallest words, and the same room for its words, so their covers, their
 * titles and their feet stand level.
 */
@Composable
private fun CardRow(
    row: List<AdventureCard>,
    before: Int,
    columns: Int,
    screen: ShelfScreen.Listed,
    width: WidthClass,
    onPick: (AdventureCard) -> Unit,
    first: Modifier = Modifier,
) {
    val card = @Composable { place: Int, adventure: AdventureCard, modifier: Modifier, cover: DpSize, words: Dp ->
        Card(adventure, before + place + 1, screen.covers[adventure.id], width, onPick, modifier.then(if (place == 0) first else Modifier), cover, words)
    }
    if (columns == 1) {
        Row { row.forEachIndexed { place, adventure -> card(place, adventure, Modifier.weight(1f), DpSize.Zero, 0.dp) } }
        return
    }
    SubcomposeLayout { constraints ->
        val gap = Sizes.margin.roundToPx()
        val inset = Sizes.near.roundToPx()
        val cardWidth = ((constraints.maxWidth - gap * (columns - 1)) / columns).coerceAtLeast(0)
        val inner = (cardWidth - 2 * inset).coerceAtLeast(0)
        // Each card's words are measured unseen and unread, at the width they are drawn at, for the tallest of them.
        val words = row.mapIndexed { place, adventure ->
            subcompose(WordsMeasured(place)) { Box(Modifier.clearAndSetSemantics {}) { Words(adventure, Modifier.wordsOnACard()) } }
                .maxOf { it.measure(Constraints(maxWidth = inner)).height }
        }.maxOrNull() ?: 0
        val room = if (constraints.hasBoundedHeight) constraints.maxHeight - 2 * inset - words else Constraints.Infinity
        val coverHeight = minOf((inner / PORTRAIT).toInt(), room).coerceAtLeast(0)
        val cover = DpSize((coverHeight * PORTRAIT).toInt().toDp(), coverHeight.toDp())
        val cards = row.mapIndexed { place, adventure ->
            subcompose(CardDrawn(place)) { card(place, adventure, Modifier, cover, words.toDp()) }.map { it.measure(Constraints.fixedWidth(cardWidth)) }
        }
        val height = cards.flatten().maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) {
            cards.forEachIndexed { place, drawn -> drawn.forEach { it.placeRelative(place * (cardWidth + gap), 0) } }
        }
    }
}

/** A card's words' slot when they are measured, unseen, for the tallest in their row, and a card's when it is drawn. */
private data class WordsMeasured(val place: Int)
private data class CardDrawn(val place: Int)

/**
 * The desktop's right page of cards, two to a row, a page at a time: as many whole rows as the page holds, the rest on
 * the pages after it, which the buttons at the page's foot turn to, as Page Down and Page Up do; with the page it is on
 * and how many there are said between them. Where every row fits, there is one page and no buttons. A button keeps
 * the keyboard's focus as it turns, and keeps it on the last page, where Next does nothing; Page Down or Page Up
 * turning the page from under a card hands the focus to the new page's first card.
 */
@Composable
private fun PagedCards(screen: ShelfScreen.Listed, paging: Paging, onPick: (AdventureCard) -> Unit, modifier: Modifier) {
    val rows = screen.shown.chunked(Desktop.columns)
    val firstCard = remember { FocusRequester() }
    LaunchedEffect(paging, paging.cardsGone) {
        if (paging.cardsGone > 0) {
            // The turned page's cards are laid out in the frame after the turn.
            withFrameNanos {}
            firstCard.requestFocus()
        }
    }
    // The arrows walk the open page's cards.
    SubcomposeLayout(modifier.movedByArrows()) { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val gap = Sizes.margin.roundToPx()
        // The buttons, and every row, are measured to count the pages, unseen and unread, the rows without their
        // covers, which take the same room drawn or not, and each in the room the page leaves beside the buttons, so a
        // row too tall for it stands smaller: only the open page's rows are drawn, then the buttons, in the order the
        // keyboard steps through them.
        val turnHeight = subcompose(TURN_MEASURED) { Box(Modifier.clearAndSetSemantics {}) { Turn(paging) } }.maxOf { it.measure(loose).height }
        // The cards stand in from the page's margin by as far as their seals reach out over their corners.
        val sealOut = Sizes.sealOut.roundToPx()
        val rowRoom = loose.copy(
            maxWidth = (loose.maxWidth - sealOut).coerceAtLeast(0),
            maxHeight = (constraints.maxHeight - turnHeight - gap - sealOut).coerceAtLeast(0),
        )
        val bare = screen.copy(covers = emptyMap())
        val heights = rows.mapIndexed { index, row ->
            subcompose(Measured(index)) { Box(Modifier.clearAndSetSemantics {}) { CardRow(row, index * Desktop.columns, Desktop.columns, bare, Desktop, onPick) } }
                .maxOf { it.measure(rowRoom).height }
        }
        val pages = spreads(heights, rowRoom.maxHeight, gap)
        paging.counted(pages.size)
        paging.openRows = pages.getOrElse(paging.open) { IntRange.EMPTY }
        val open = paging.openRows.mapIndexed { place, index ->
            val first = if (place == 0) Modifier.focusRequester(firstCard) else Modifier
            subcompose(Drawn(index)) {
                // Focus leaving one row for another may be told after it arrives, so a row only lets go of its own.
                Box(Modifier.onFocusChanged { if (it.hasFocus) paging.focusedRow = index else if (paging.focusedRow == index) paging.focusedRow = null }) {
                    CardRow(rows[index], index * Desktop.columns, Desktop.columns, screen, Desktop, onPick, first)
                }
            }.map { it.measure(rowRoom) } to heights[index]
        }
        val turn = if (pages.size > 1) subcompose(TURN) { Turn(paging) }.map { it.measure(loose) } else emptyList()
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = sealOut
            open.forEach { (row, height) ->
                row.forEach { it.placeRelative(sealOut, y) }
                y += height + gap
            }
            turn.forEach { it.placeRelative(0, constraints.maxHeight - turnHeight) }
        }
    }
}

/** A row of cards' slot when it is measured, unseen, to count the pages, and when it is drawn on the open page. */
private data class Measured(val row: Int)
private data class Drawn(val row: Int)

/** The buttons that turn the cards' pages, the page open and how many there are between them, said when it changes. */
@Composable
private fun Turn(paging: Paging) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { BookButton("Previous", { paging.turn(-1) }, enabled = paging.open > 0, description = "Previous page") }
        Text(
            "Page ${paging.open + 1} of ${paging.count}",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelMedium,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            BookButton("Next", { paging.turn(1) }, enabled = paging.open < paging.count - 1, description = "Next page")
        }
    }
}

/** How many pages Page Down (forward) or Page Up (back) turns, or null for any other key. */
internal fun KeyEvent.turnsBy(): Int? = when {
    type != KeyEventType.KeyDown -> null
    key == Key.PageDown -> 1
    key == Key.PageUp -> -1
    else -> null
}

/** The keys that move between the cards and pick one, at the foot of a desktop's page of them. */
@Composable
private fun Hint() {
    KeyHint(listOf(Glyph.ArrowLeft, Glyph.ArrowRight), "choose", CARDS_SAID, Modifier.padding(top = Sizes.margin))
}

/** How many cards share a row at this width. */
private val WidthClass.columns: Int
    get() = when (this) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 2
    }

/**
 * An adventure's card: on a phone its small cover beside its words; on a tablet or a desktop its cover, of the size its
 * row gives ([coverSize]), over its words, given at least the room its row's tallest words take ([wordsHeight]); the
 * seal of its [number] on its corner.
 */
@Composable
private fun Card(
    adventure: AdventureCard,
    number: Int,
    cover: ImageBitmap?,
    width: WidthClass,
    onPick: (AdventureCard) -> Unit,
    modifier: Modifier,
    coverSize: DpSize,
    wordsHeight: Dp,
) {
    BookCard({ onPick(adventure) }, modifier, number = number) {
        when (width) {
            WidthClass.Phone -> Row(Modifier.padding(Sizes.near), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                Box(Modifier.width(Sizes.thumbWidth).aspectRatio(THUMB).clip(MaterialTheme.shapes.small)) { Cover(adventure.title, cover) }
                Words(adventure, Modifier.padding(top = Sizes.near, end = Sizes.near))
            }
            // A desktop's page has a height: where a row of cards would stand taller than the page leaves it, its
            // covers stand smaller, so a row is always drawn whole.
            WidthClass.Tablet, WidthClass.Desktop -> Column(Modifier.padding(Sizes.near), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(coverSize).clip(MaterialTheme.shapes.small)) { Cover(adventure.title, cover) }
                Words(adventure, Modifier.heightIn(min = wordsHeight).wordsOnACard())
            }
        }
    }
}

/** Where a card's words stand under its cover: across the card, in from its sides and its foot, apart from the cover. */
private fun Modifier.wordsOnACard(): Modifier =
    fillMaxWidth().padding(start = Sizes.near, top = Sizes.margin, end = Sizes.near, bottom = Sizes.near)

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
 * [title] on it, lettered as at the book's own text size whatever the player's, set smaller where its longest word would
 * not fit across the plate, so no word is broken, or where its lines would not fit down it, and left off a plate too
 * small for it even so. The title beside it names the adventure,
 * so neither is read out.
 */
@Composable
internal fun Cover(title: String, cover: ImageBitmap?) {
    if (cover != null) {
        Image(cover, null, Modifier.fillMaxSize().testTag(COVER), contentScale = ContentScale.Crop)
    } else {
        BoxWithConstraints(
            Modifier.fillMaxSize().clearAndSetSemantics {}.background(Palette.leather).padding(Sizes.near),
            contentAlignment = Alignment.Center,
        ) {
            val measurer = rememberTextMeasurer()
            // The plate stands in for a cover's picture, so its lettering is sized to the plate, as at the book's own
            // text size, not to the player's.
            val label = MaterialTheme.typography.labelMedium
            val lettering = with(LocalDensity.current) { label.copy(fontSize = label.fontSize.value.dp.toSp(), lineHeight = label.lineHeight.value.dp.toSp()) }
            val style = measurer.fitting(title, lettering, constraints.maxWidth, constraints.maxHeight)
            // A plate too small for its title even at its smallest is left bare: the card's own title names the adventure.
            if (measurer.fits(title, style, constraints.maxWidth, constraints.maxHeight)) {
                Text(title, style = style, color = Palette.leatherInk, textAlign = TextAlign.Center)
            }
        }
    }
}

/** What the keys' hint is read out as. */
private const val CARDS_SAID = "Arrow keys move between adventures; Return chooses; each adventure's number key chooses it directly"

/** What Continue says, as its heading and its button. */
private const val CONTINUE = "Continue"

/** The slots the buttons that turn the pages are measured in, unseen, and drawn in. */
private const val TURN_MEASURED = "turn measured"
private const val TURN = "turn"

/** A cover's shape on a card standing up, five wide to six tall; a phone's small cover, four to five; and a plate across a phone, sixteen to nine. */
private const val PORTRAIT = 5f / 6f
private const val THUMB = 4f / 5f
internal const val WIDE = 16f / 9f
