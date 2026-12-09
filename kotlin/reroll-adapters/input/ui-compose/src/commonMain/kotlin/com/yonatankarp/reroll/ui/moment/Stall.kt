package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.Grid
import com.yonatankarp.reroll.ui.creation.cardColumns
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A merchant's stall, drawn in place of the choices: the merchant and the party's purse, the Buy and Sell tabs, the
 * wares of the [tab] shown, each with its name, what it does, its note and a button that trades it for its price, and
 * Leave. A ware that cannot be traded keeps its button, not pressable, and its note says why. A press sends the
 * ware's option up ([onAnswer]), as Leave sends the stall's; a tab sends itself ([onTab]), and the arrow keys move
 * between the two. After a trade the keyboard's focus goes back to the ware traded, or to the first still to be traded
 * once it can no longer be, or else to Leave, so a player trading by keyboard keeps their place.
 */
@Composable
fun Stall(shop: Shop, tab: ShopTab, width: WidthClass, onTab: (ShopTab) -> Unit, onAnswer: (Option.Id) -> Unit) {
    val wares = tab.waresOf(shop)
    // The ware last traded, by name, kept only until the stall it was traded at is redrawn.
    var traded by remember { mutableStateOf<String?>(null) }
    val buttons = remember(shop, tab) { wares.map { FocusRequester() } }
    val leave = remember { FocusRequester() }
    LaunchedEffect(shop) {
        val name = traded ?: return@LaunchedEffect
        traded = null
        val again = wares.indexOfFirst { it.name == name && it.option != null }.takeIf { it >= 0 }
            ?: wares.indexOfFirst { it.option != null }.takeIf { it >= 0 }
        (again?.let(buttons::get) ?: leave).requestFocus()
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        val purse: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                Coin()
                Text("Your purse: ${shop.purse}", style = MaterialTheme.typography.bodyLarge)
            }
        }
        when (width) {
            WidthClass.Phone -> {
                Subheading(shop.merchant)
                purse()
            }
            WidthClass.Tablet, WidthClass.Desktop -> Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                Subheading(shop.merchant, Modifier.weight(1f))
                purse()
            }
        }
        Tabs(tab, onTab)
        if (wares.isEmpty()) Text(tab.none, style = MaterialTheme.typography.bodyLarge)
        Grid(wares.withIndex().toList(), width.cardColumns) { (place, ware), modifier ->
            Ware(ware, tab, buttons[place], modifier) { option ->
                traded = ware.name
                onAnswer(option)
            }
        }
        BookButton("Leave", { onAnswer(shop.leave) }, Modifier.focusRequester(leave), description = "Leave ${shop.merchant}")
    }
}

/** The stall's two tabs, [shown] the one open, each sent up as pressed ([onTab]); the arrow keys move between them. */
@Composable
private fun Tabs(shown: ShopTab, onTab: (ShopTab) -> Unit) {
    val focus = remember { ShopTab.entries.associateWith { FocusRequester() } }
    Row(
        Modifier.selectableGroup().onPreviewKeyEvent { event ->
            val arrow = event.type == KeyEventType.KeyDown && (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)
            if (arrow) {
                onTab(shown.other)
                focus.getValue(shown.other).requestFocus()
            }
            arrow
        },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        ShopTab.entries.forEach { tab -> Tab(tab, tab == shown, focus.getValue(tab)) { onTab(tab) } }
    }
}

/** One tab, drawn filled while it is the one [open], read out as a tab and whether it is selected. */
@Composable
private fun Tab(tab: ShopTab, open: Boolean, focus: FocusRequester, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val look = if (open) ButtonLook.Filled else ButtonLook.Plain
    Surface(
        Modifier.heightIn(min = Sizes.fingertip).widthIn(min = Sizes.fingertip).focusRequester(focus)
            .selectable(open, presses, null, role = Role.Tab, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = look.rest,
        contentColor = look.text,
        border = BorderStroke(if (focused) Sizes.ring else Sizes.line, if (focused) look.ring else look.border),
    ) {
        Row(Modifier.padding(horizontal = Sizes.margin, vertical = Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            Text(tab.label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A ware: its name, what it does, its note, and its button, pressable only while it has an option ([onTrade]), read
 * out as the trade it makes and its price.
 */
@Composable
private fun Ware(ware: Shop.Ware, tab: ShopTab, focus: FocusRequester, modifier: Modifier, onTrade: (Option.Id) -> Unit) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = Palette.panel, border = BorderStroke(Sizes.line, Palette.edge)) {
        Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            Text(ware.name, style = MaterialTheme.typography.titleMedium)
            Text(ware.summary, style = MaterialTheme.typography.bodyMedium)
            ware.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
            Spacer(Modifier.weight(1f))
            BookButton(
                "${tab.label} · ${ware.price}",
                { ware.option?.let(onTrade) },
                Modifier.fillMaxWidth().focusRequester(focus),
                enabled = ware.option != null,
                description = "${tab.label} ${ware.name} for ${ware.price}",
            )
        }
    }
}
