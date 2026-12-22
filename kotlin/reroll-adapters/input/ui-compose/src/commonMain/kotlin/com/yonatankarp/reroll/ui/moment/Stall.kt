package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Ribbons
import com.yonatankarp.reroll.ui.look.Seal
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A merchant's stall, a folio over the page titled by the merchant, which is the decision waited on, so it has no
 * Close: the Buy and Sell ribbons, the party's purse, the wares of the [tab] shown, each a row on a hairline with the
 * seal of its number key, its name, what it does and its note, its price and a button that trades it, and at its foot
 * Done trading with the Esc keycap. A ware that cannot be traded keeps its button, not pressable, and its note says
 * why; its key trades nothing. A press or a ware's number key sends the ware's option up ([onAnswer]), as Done trading,
 * Esc and the platform's back send the stall's way out; a ribbon sends itself ([onTab]). The open ribbon takes the
 * keyboard as the stall opens. After a trade the keyboard's focus goes back to the ware traded, or to the first still
 * to be traded once it can no longer be, or else to Done trading, so a player trading by keyboard keeps their place.
 * What the last trade came to is [told] under the ribbons, with a tick, and Undo where it can be taken back ([onUndo]).
 */
@Composable
fun Stall(
    shop: Shop,
    tab: ShopTab,
    width: WidthClass,
    onTab: (ShopTab) -> Unit,
    onAnswer: (Option.Id) -> Unit,
    told: String? = null,
    onUndo: (() -> Unit)? = null,
) {
    val wares = tab.waresOf(shop)
    // The ware last traded, by name, kept only until the stall it was traded at is redrawn.
    var traded by remember { mutableStateOf<String?>(null) }
    val buttons = remember(shop, tab) { wares.map { FocusRequester() } }
    val done = remember { FocusRequester() }
    val opened = remember { FocusRequester() }
    val numbers = remember { NumberKeys() }
    val trade = { ware: Shop.Ware, option: Option.Id ->
        traded = ware.name
        onAnswer(option)
    }
    LaunchedEffect(shop) {
        val name = traded ?: return@LaunchedEffect
        traded = null
        val again = wares.indexOfFirst { it.name == name && it.option != null }.takeIf { it >= 0 }
            ?: wares.indexOfFirst { it.option != null }.takeIf { it >= 0 }
        (again?.let(buttons::get) ?: done).requestFocus()
    }
    val keys = Modifier.onPreviewKeyEvent { event ->
        val picked = numbers.picked(event)?.let { wares.getOrNull(it - 1) }
        picked?.option?.let { trade(picked, it) }
        picked != null
    }
    Drawer(
        shop.merchant,
        width,
        onClose = { onAnswer(shop.leave) },
        modifier = keys,
        closes = false,
        head = {
            Ribbons(ShopTab.entries, tab, { it.label }, onTab, opened = opened)
            // Here, with the ribbons, since on a phone the folio's sheet is drawn apart from the page.
            LaunchedEffect(Unit) { opened.requestFocus() }
        },
    ) {
        told?.let { Traded(it, onUndo) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Coin(Modifier.padding(end = Sizes.near))
            Text("Your purse: ${shop.purse}", style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        if (wares.isEmpty()) Text(tab.none, style = MaterialTheme.typography.bodyLarge)
        wares.forEachIndexed { place, ware ->
            Ware(place + 1, ware, tab, buttons[place]) { trade(ware, it) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BookButton("Done trading", { onAnswer(shop.leave) }, Modifier.focusRequester(done), keycap = ESC, description = "Done trading with ${shop.merchant}")
        }
    }
}

/** What the last trade came to ([said]), with a tick, read out as it comes, and Undo where it can be taken back ([onUndo]). */
@Composable
private fun Traded(said: String, onUndo: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Glyph.Check.vector, null, Modifier.size(Sizes.icon), tint = Palette.success)
            Text(said, style = MaterialTheme.typography.titleSmall)
        }
        onUndo?.let { BookButton(UNDO_TRADE, it, look = ButtonLook.Text, description = "$UNDO_TRADE: $said", command = FrameShortcut.Undo) }
    }
}

/** What takes the last trade back. */
internal const val UNDO_TRADE = "Undo"

/**
 * A ware on its hairline: the seal of its [number] key, its name, what it does and its note, its price, and its
 * button, pressable only while it has an option ([onTrade]), read out as the trade it makes and its price.
 */
@Composable
private fun Ware(number: Int, ware: Shop.Ware, tab: ShopTab, focus: FocusRequester, onTrade: (Option.Id) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.choice).padding(vertical = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Seal(number)
            Column(Modifier.weight(1f)) {
                Text(ware.name, style = MaterialTheme.typography.bodyLarge)
                Text(ware.summary, style = MaterialTheme.typography.bodyMedium)
                ware.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.accent) }
            }
            Text(ware.price, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
            BookButton(
                tab.label,
                { ware.option?.let(onTrade) },
                Modifier.focusRequester(focus),
                enabled = ware.option != null,
                description = "${tab.label} ${ware.name} for ${ware.price}",
            )
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}
