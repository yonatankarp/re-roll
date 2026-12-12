package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Ribbons
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The party's sheets in a folio: a ribbon for each, the player's first, when there is more than one, each turned to by
 * [onShow], the arrows turning from one to the next; then the sheet of [shown], or the player's when none is or it is no longer in the party: its title, the line
 * under it, its words, such as its conditions, and each of its sections that has rows. A row's answer is given by
 * [onAnswer]. The tab shown takes the keyboard as the drawer opens, so a screen reader starts there, or with no tabs the
 * drawer's Close.
 */
@Composable
fun SheetDrawer(
    party: List<Sheet>,
    shown: ActorId?,
    width: WidthClass,
    onShow: (ActorId) -> Unit,
    onAnswer: (Sheet.Answer) -> Unit,
    onClose: () -> Unit,
) {
    val sheet = party.firstOrNull { it.actor == shown } ?: party.firstOrNull() ?: return
    val turnedTo = remember { FocusRequester() }
    val tabs: @Composable () -> Unit = {
        if (party.size > 1) Ribbons(party, sheet, { it.title }, { onShow(it.actor) }, opened = turnedTo)
        // Here, with the tabs, since on a phone the drawer's sheet is drawn apart from the page.
        LaunchedEffect(Unit) { turnedTo.requestFocus() }
    }
    // With no tabs, the drawer's first control, its Close, takes the keyboard.
    val alone = if (party.size > 1) Modifier else Modifier.focusRequester(turnedTo)
    Drawer(PARTY, width, onClose, alone, head = tabs) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            Heading(sheet.title)
            sheet.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
            if (sheet.tags.isNotEmpty()) Text(sheet.tags.joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
        }
        sheet.sections.filter { it.rows.isNotEmpty() }.forEach { SheetSection(it, width, onAnswer) }
    }
}

/** The title of the party's drawer, the words on the button that opens it. */
const val PARTY = "Party"
