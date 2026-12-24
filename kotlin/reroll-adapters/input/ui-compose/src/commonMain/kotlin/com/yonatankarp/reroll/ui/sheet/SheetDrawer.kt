package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
 * under it, its words, such as its conditions, and each of its sections that has rows, on a desktop two lists or marks
 * running one after the other side by side, in two columns, as the cartouches and shields keep the folio's width. A row's answer is given by
 * [onAnswer]. Under the sheet's words, what it offers of paper, where the game puts sheets on paper ([paper]). The tab
 * shown takes the keyboard as the drawer opens, so a screen reader starts there, or with no tabs the drawer's Close.
 */
@Composable
fun SheetDrawer(
    party: List<Sheet>,
    shown: ActorId?,
    width: WidthClass,
    onShow: (ActorId) -> Unit,
    onAnswer: (Sheet.Answer) -> Unit,
    onClose: () -> Unit,
    paper: @Composable (Sheet) -> Unit = {},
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
        paper(sheet)
        val sections = sheet.sections.filter { it.rows.isNotEmpty() }
        if (width == WidthClass.Desktop) {
            sideBySide(sections).forEach { beside ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.wide)) {
                    beside.forEach { Column(Modifier.weight(1f)) { SheetSection(it, onAnswer) } }
                }
            }
        } else {
            sections.forEach { SheetSection(it, onAnswer) }
        }
    }
}

/** The title of the party's drawer, the words on the button that opens it. */
const val PARTY = "Party"

/**
 * [sections] as a desktop's folio lays them out, a line at a time: two lists or marks following each other side by side,
 * anything else alone.
 */
private fun sideBySide(sections: List<Sheet.Section>): List<List<Sheet.Section>> = sections.fold(emptyList()) { lines, section ->
    val last = lines.lastOrNull()
    if (section.layout.pairs && last?.singleOrNull()?.layout?.pairs == true) lines.dropLast(1) + listOf(last + section) else lines + listOf(listOf(section))
}

/** Whether a section of this layout shares a desktop folio's line with another: lists and marks do. */
private val Sheet.Section.Layout.pairs: Boolean
    get() = when (this) {
        Sheet.Section.Layout.List, Sheet.Section.Layout.Marks -> true
        Sheet.Section.Layout.Boxes, Sheet.Section.Layout.Shields -> false
    }
