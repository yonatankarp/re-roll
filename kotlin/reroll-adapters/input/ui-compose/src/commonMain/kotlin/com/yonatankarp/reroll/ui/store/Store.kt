package com.yonatankarp.reroll.ui.store

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.ONE_MOMENT
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.KeyHint
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.paper

/**
 * The Store: the stores the player added, a row each, and the page of the one opened, what it offers, how its token is
 * kept, or why it couldn't be read with a field for a new token; the form a store is added with; and Remove store,
 * which asks first in a letter, since the token it forgets cannot be brought back. On a desktop the open book: the
 * stores on the left page, Back and the keys at its foot, and the page of the one chosen, or the form, on the right; a
 * store's number key or the arrows choose it. On a tablet or a phone the list on one page and each store's page or the
 * form on a page of its own, Back at its top, the form's Add store pinned at its foot. Each passes [intents] up, Back on
 * the list the way to the menu ([onBack]). While a change is made nothing else can be pressed; what came of the last is
 * told under the page's heading.
 */
@Composable
fun Store(screen: StoreScreen, width: WidthClass, intents: StoreIntents, onBack: () -> Unit) {
    val listed = screen as? StoreScreen.Listed
    val rows = remember { mutableMapOf<StoreRepo, FocusRequester>() }
    val numbers = remember { NumberKeys() }
    val keys = Modifier.onKeyEvent { event ->
        val store = numbers.picked(event)?.let { listed?.stores?.getOrNull(it - 1) }
        store?.let {
            intents.open(it.repo)
            rows[it.repo]?.requestFocus()
        }
        store != null
    }.holdsTheKeyboard(listed != null, fromTheTop = true)
    val back = @Composable { toList: Boolean ->
        if (toList) {
            BookButton("Back", intents.backToList, look = ButtonLook.Text, description = "Back to the stores", glyph = Glyph.Back)
        } else {
            BookButton("Back", onBack, look = ButtonLook.Text, description = "Back to the menu", glyph = Glyph.Back)
        }
    }
    when (width) {
        WidthClass.Desktop -> Book(
            left = {
                Heading(TITLE)
                Column(Modifier.weight(1f).padding(top = Sizes.wide).verticalScroll(rememberScrollState())) {
                    Text(YOUR_STORES, Modifier.padding(bottom = Sizes.near), style = MaterialTheme.typography.titleSmall, color = Palette.label)
                    Listing(screen, width, intents, rows)
                }
                Row(Modifier.padding(top = Sizes.margin), verticalAlignment = Alignment.CenterVertically) {
                    back(false)
                    Spacer(Modifier.weight(1f))
                    if (!listed?.stores.isNullOrEmpty()) KeyHint(listOf(Glyph.ArrowUp, Glyph.ArrowDown), "open", ROWS_SAID)
                }
            },
            right = { listed?.let { DesktopPage(it, intents) } },
            modifier = keys,
        )
        WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize().paper().then(keys)) {
            val page = listed?.page
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                verticalArrangement = Arrangement.spacedBy(Sizes.margin),
            ) {
                back(page != null)
                when (page) {
                    null -> {
                        Heading(TITLE)
                        listed?.let { Told(it) }
                        Listing(screen, width, intents, rows)
                    }
                    StorePage.Adding -> {
                        Heading(ADD_A_STORE)
                        Told(listed)
                        AddingForm(listed, DEVICE, intents, heading = false)
                    }
                    is StorePage.Opened -> listed.opened?.let { store ->
                        Told(listed)
                        OpenedStore(listed, store, DEVICE, intents, phone = true)
                        StoreFoot(store, listed.busy, intents, Modifier.padding(top = Sizes.wide), phone = true)
                    }
                }
            }
            if (page == StorePage.Adding) Pinned { BookButton(ADD_STORE, intents.add, Modifier.weight(1f), look = ButtonLook.Filled, enabled = !listed.busy) }
            if (screen is StoreScreen.Failed) Pinned { BookButton(TRY_AGAIN, intents.retry, Modifier.weight(1f), look = ButtonLook.Filled) }
        }
    }
    listed?.removing?.let { repo ->
        val token = listed.stores.firstOrNull { it.repo == repo }?.token
        Letter(
            "Remove $repo?",
            intents.keep,
            body = { Text(removingWords(token), style = MaterialTheme.typography.bodyLarge) },
        ) { first ->
            BookButton("Cancel", intents.keep, first, keycap = ESC)
            BookButton("Remove", intents.remove, look = ButtonLook.Destructive, glyph = Glyph.Trash, description = "Remove $repo")
        }
    }
}

/** The list of stores as the screen has it: while they are read, words saying so; where they couldn't be, why. */
@Composable
private fun Listing(screen: StoreScreen, width: WidthClass, intents: StoreIntents, rows: MutableMap<StoreRepo, FocusRequester>) {
    val desktop = width == WidthClass.Desktop
    when (screen) {
        StoreScreen.Listing -> Waiting(ONE_MOMENT)
        // A phone's page pins its Try again at its foot.
        is StoreScreen.Failed -> key(screen.attempt) { NoticeLine(screen.notice, onRetry = intents.retry.takeIf { desktop }) }
        is StoreScreen.Listed -> StoreRows(
            screen.stores, (screen.shown as? StorePage.Opened)?.repo, screen.shown == StorePage.Adding, desktop,
            intents.open, intents.openAdding, rows,
        )
    }
}

/** A desktop's right page: the store chosen, its foot held at the page's foot, or the form, Add store under it. */
@Composable
private fun ColumnScope.DesktopPage(screen: StoreScreen.Listed, intents: StoreIntents) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        when (screen.shown) {
            StorePage.Adding -> {
                AddingForm(screen, COMPUTER, intents, heading = true)
                Told(screen)
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    BookButton(ADD_STORE, intents.add, look = ButtonLook.Filled, enabled = !screen.busy)
                }
            }
            is StorePage.Opened -> screen.opened?.let { store ->
                OpenedStore(screen, store, COMPUTER, intents)
                Told(screen)
            }
        }
    }
    screen.opened?.takeIf { screen.shown is StorePage.Opened }?.let { StoreFoot(it, screen.busy, intents, Modifier.padding(top = Sizes.margin)) }
}

/** What came of the last thing done, told politely, or why it went wrong. */
@Composable
private fun Told(screen: StoreScreen.Listed) {
    screen.failure?.let { NoticeLine(it) }
    screen.told?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge) }
}

private fun removingWords(token: TokenKept?): String = when (token) {
    null, TokenKept.None -> "What you installed from it stays."
    TokenKept.InKeychain,
    TokenKept.UntilClosed,
    -> "Its token is forgotten, which can't be undone. What you installed from it stays."
}

/** The screen's title, the list's head, and what the keys' hint is read out as. */
private const val TITLE = "Store"
private const val YOUR_STORES = "Your stores"
private const val ROWS_SAID = "Arrow keys move between stores and open the one reached; each store's number key opens it directly"

/** What a token's keychain is said to be on: a desktop is a computer, a tablet or a phone a device. */

/** What the Store calls the machine it runs on at the [width] it is drawn at: a desktop's computer, else a device. */
internal fun deviceAt(width: WidthClass): String = when (width) {
    WidthClass.Desktop -> COMPUTER
    WidthClass.Tablet, WidthClass.Phone -> DEVICE
}

/** The machine the Store runs on, said of a desktop and of a phone or tablet. */
internal const val COMPUTER = "computer"
private const val DEVICE = "device"
