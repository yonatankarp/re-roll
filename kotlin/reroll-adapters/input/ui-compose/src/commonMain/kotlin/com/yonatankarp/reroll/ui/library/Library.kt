package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.ONE_MOMENT
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Display
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.paper

/**
 * The book library: its books, each a row that opens its headings ([onOpenBook]) under a search of them ([onSearch]),
 * the books that cannot be opened named with why under Details, and the section chosen ([onRead]) read in the book's
 * face with the rulings other books make on it, each read by [readRuling] when opened. On a desktop the open book: the
 * books and their headings on the left page, the section on the right with Back ([onBack], also Esc) at its foot; on a
 * tablet or a phone two steps on one page, the books and headings first, then the section, whose Headings and the
 * platform's back go back to them ([onCloseSection]) and whose Back, pinned at its foot, leaves the library. While the
 * books are listed it says so; where they cannot be, it says that, with Try again ([onRetry]).
 */
@Composable
fun Library(
    screen: LibraryScreen,
    width: WidthClass,
    onOpenBook: (String) -> Unit,
    onSearch: (String) -> Unit,
    onRead: (LibraryBook.Section) -> Unit,
    onCloseSection: () -> Unit,
    readRuling: suspend (RulingRef) -> RulingText,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
) {
    val reading = (screen as? LibraryScreen.Listed)?.reading
    when (width) {
        WidthClass.Desktop -> Book(
            left = {
                Heading(TITLE)
                Shelves(screen, false, onOpenBook, onSearch, onRead, Modifier.weight(1f).padding(top = Sizes.margin), onRetry)
            },
            right = {
                if (reading != null) {
                    Section(reading, readRuling, false, Modifier.weight(1f))
                } else {
                    Text(CHOOSE, style = MaterialTheme.typography.bodyLarge, color = Palette.muted)
                    Spacer(Modifier.weight(1f))
                }
                Row(Modifier.padding(top = Sizes.margin)) {
                    BookButton(BACK, onBack, look = ButtonLook.Text, description = BACK_SAID, glyph = Glyph.Back, keycap = ESC)
                }
            },
        )
        WidthClass.Tablet, WidthClass.Phone -> if (reading == null) {
            Column(Modifier.fillMaxSize().paper()) {
                Column(
                    Modifier.weight(1f).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                    verticalArrangement = Arrangement.spacedBy(Sizes.margin),
                ) {
                    BookButton(BACK, onBack, look = ButtonLook.Text, description = BACK_SAID, glyph = Glyph.Back)
                    Heading(TITLE)
                    Shelves(screen, true, onOpenBook, onSearch, onRead, Modifier.weight(1f))
                }
                if (screen is LibraryScreen.Failed) Pinned { BookButton(TRY_AGAIN, onRetry, Modifier.weight(1f), look = ButtonLook.Filled) }
            }
        } else {
            // The platform's back takes the player back to the headings before it leaves the library.
            NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onCloseSection)
            Column(Modifier.fillMaxSize().paper()) {
                Column(Modifier.weight(1f).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin)) {
                    BookButton(HEADINGS, onCloseSection, look = ButtonLook.Text, description = HEADINGS_SAID, glyph = Glyph.Back)
                    Section(reading, readRuling, true, Modifier.weight(1f).padding(top = Sizes.near))
                }
                Pinned { BookButton(BACK, onBack, Modifier.weight(1f), description = BACK_SAID, glyph = Glyph.Back) }
            }
        }
    }
}

/**
 * The library's books and the open one's headings, or the words for a library being listed or that cannot be; Try
 * again is offered here except on a [phone], whose page pins it at its foot.
 */
@Composable
private fun Shelves(
    screen: LibraryScreen,
    phone: Boolean,
    onOpenBook: (String) -> Unit,
    onSearch: (String) -> Unit,
    onRead: (LibraryBook.Section) -> Unit,
    modifier: Modifier,
    onRetry: () -> Unit = {},
) {
    when (screen) {
        LibraryScreen.Listing -> Waiting(ONE_MOMENT, modifier)
        is LibraryScreen.Failed -> key(screen.attempt) { NoticeLine(screen.notice, modifier, onRetry.takeUnless { phone }) }
        is LibraryScreen.Listed -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            Column {
                screen.books.forEach { book ->
                    val open = screen.open == book.id
                    FoldingRow(
                        AnnotatedString(book.title), { onOpenBook(book.id) },
                        words = book.licence?.let { "$RULES, $it" } ?: YOURS,
                        wordsColour = if (book.licence != null) Palette.accent else Palette.muted,
                        glyph = Glyph.Story, unfolded = open, chosen = open,
                    )
                }
            }
            if (screen.books.isEmpty() && screen.unopened.isEmpty()) Text(NO_BOOKS, style = MaterialTheme.typography.bodyLarge)
            if (screen.unopened.isNotEmpty()) {
                val names = screen.unopened.joinToString(", ") { it.id }
                NoticeLine(Notice("$names couldn't be opened.", screen.unopened.map { "${it.id}: ${it.why}" }))
            }
            screen.book?.let { Headings(screen, it, phone, onSearch, onRead, Modifier.weight(1f)) }
        }
    }
}

/** The [reading] section on its page: its book and chapter, its heading, its words, and the rulings made on it. */
@Composable
private fun Section(reading: LibraryScreen.Reading, readRuling: suspend (RulingRef) -> RulingText, phone: Boolean, modifier: Modifier) {
    key(reading.book, reading.section) {
        Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            val chapter = reading.section.path.first().takeIf { reading.section.path.size > 1 }
            Text(listOfNotNull(reading.title, chapter).joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = Palette.label)
            Display(reading.section.heading, phone, Modifier.padding(top = Sizes.near))
            when (val text = reading.text) {
                null -> Waiting(ONE_MOMENT, Modifier.padding(top = Sizes.margin))
                is SectionText.Readable -> PageText(remember(text) { pageOf(text.markdown, reading.section.heading) }, Modifier.padding(top = Sizes.margin))
                SectionText.Unreadable -> Text(UNREADABLE_SECTION, Modifier.padding(top = Sizes.margin), style = MaterialTheme.typography.bodyLarge)
            }
            RulingsDrawer(reading.rulings, readRuling, Modifier.padding(top = Sizes.wide))
        }
    }
}

/** The screen's title. */
internal const val TITLE = "Book library"

/** The way out of the library, and how it is read out. */
internal const val BACK = "Back"
internal const val BACK_SAID = "Back, out of the book library"

/** A phone's way from a section back to the headings, and how it is read out. */
internal const val HEADINGS = "Headings"
internal const val HEADINGS_SAID = "Back to the headings"

/** What a book's row says it is: shipped with the rules, under its licence, or the player's own. */
internal const val RULES = "Rules"
internal const val YOURS = "Your book"

/** What the section's page says before a heading is chosen. */
internal const val CHOOSE = "Choose a heading to read it here."

/** What the library says when it has no book at all. */
internal const val NO_BOOKS = "There are no books here yet."

/** What a section that cannot be read says. */
internal const val UNREADABLE_SECTION = "This section can't be read. Its book may be damaged; install it again to fix it."
