package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The party's sheets in a drawer: a tab for each, the player's first, when there is more than one, each turned to by
 * [onShow]; then the sheet of [shown], or the player's when none is or it is no longer in the party: its title, the line
 * under it, its words, such as its conditions, and each of its sections that has rows. A row's answer is given by
 * [onAnswer]. The tab shown takes the keyboard as the drawer opens, so a screen reader starts there, or with no tabs the
 * drawer's Close. On a tablet or desktop the drawer opens [top] below the top of the game screen; [modifier] is laid on
 * all of it, so the keys pressed in it can be read there.
 */
@Composable
fun SheetDrawer(
    party: List<Sheet>,
    shown: ActorId?,
    width: WidthClass,
    top: Dp,
    onShow: (ActorId) -> Unit,
    onAnswer: (Sheet.Answer) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = party.firstOrNull { it.actor == shown } ?: party.firstOrNull() ?: return
    val turnedTo = remember { FocusRequester() }
    val tabs: @Composable ColumnScope.() -> Unit = {
        if (party.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                party.forEach { member ->
                    val open = member == sheet
                    BookButton(
                        member.title,
                        { onShow(member.actor) },
                        Modifier.then(if (open) Modifier.focusRequester(turnedTo) else Modifier).semantics {
                            role = Role.Tab
                            selected = open
                        },
                        look = if (open) ButtonLook.Filled else ButtonLook.Plain,
                    )
                }
            }
        }
        // Here, with the tabs, since on a phone the drawer's sheet is drawn apart from the page.
        LaunchedEffect(Unit) { turnedTo.requestFocus() }
    }
    // With no tabs, the drawer's first control, its Close, takes the keyboard.
    val alone = if (party.size > 1) Modifier else Modifier.focusRequester(turnedTo)
    Drawer(PARTY, width, onClose, modifier.then(alone), top = top, head = tabs) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            Heading(sheet.title)
            sheet.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
            if (sheet.tags.isNotEmpty()) Text(sheet.tags.joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
        }
        sheet.sections.filter { it.rows.isNotEmpty() }.forEach { SheetSection(it, onAnswer) }
    }
}

/** The title of the party's drawer, the words on the button that opens it. */
const val PARTY = "Party"
