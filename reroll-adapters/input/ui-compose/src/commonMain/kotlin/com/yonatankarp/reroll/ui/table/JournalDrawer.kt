package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Ribbons
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.onRule
import com.yonatankarp.reroll.ui.look.ruled
import com.yonatankarp.reroll.ui.sheet.RollList
import com.yonatankarp.reroll.ui.sheet.RoundHead
import com.yonatankarp.reroll.ui.sheet.glyph

/**
 * The journal in a folio, at the screen's ribbon, on ruled paper ([ruled]): the story told since the run began, each scene in the book face
 * set off by a gold rule and the rule system's words plain after their pictures, the rounds of a fight headed, where it
 * stands now at its foot, scrolled to the newest line; the rolls made, the newest answer's
 * first; or the leads found, each secret's clues
 * a line apart from the next, the newest first, a clue found since the leads were last looked at marked New, and the Leads
 * tab marked while it has one; or the adventure's map with its scenes pinned ([MapPins]), a tab only where it draws one. It takes the keyboard to the tab shown as it opens, so a screen reader starts there. Its
 * title, Close and tabs stay in place while the story or the leads scroll below them. What the player does is sent up
 * to [intents].
 */
@Composable
fun JournalDrawer(screen: PlayScreen, page: Page, width: WidthClass, intents: PlayIntents) {
    val scroll = rememberScrollState()
    val shown = remember { FocusRequester() }
    val tabs: @Composable () -> Unit = {
        val marked = { tab: PlayScreen.JournalTab -> tab == PlayScreen.JournalTab.Leads && screen.newLeads && tab != screen.tab }
        Ribbons(
            PlayScreen.JournalTab.entries.filter { it != PlayScreen.JournalTab.Map || page.map != null },
            screen.tab,
            label = { if (marked(it)) "${it.label} •" else it.label },
            onOpen = intents::showTab,
            opened = shown,
            description = { if (marked(it)) "${it.label}, with new clues" else it.label },
        )
        // Here, with the tabs, since on a phone the drawer's sheet is drawn apart from the page.
        LaunchedEffect(Unit) { shown.requestFocus() }
    }
    Drawer("Journal", width, onClose = intents::close, scroll = scroll, head = tabs) {
        when (screen.tab) {
            PlayScreen.JournalTab.Story -> Story(page.story, page.title)
            PlayScreen.JournalTab.Rolls -> RollList(page.rolls)
            PlayScreen.JournalTab.Leads -> Leads(page.leads, screen::isNew)
            PlayScreen.JournalTab.Map -> page.map?.let { MapPins(it, screen.pieces[it.picture], screen.pinned, intents::pickPin) }
        }
        // The story opens at its newest line, and stays there as the drawer finds its height.
        LaunchedEffect(screen.tab) {
            if (screen.tab == PlayScreen.JournalTab.Story) snapshotFlow { scroll.maxValue }.collect { scroll.scrollTo(it) }
        }
    }
}

/**
 * Every line of the story, in order, on ruled paper, each baseline on a rule: a scene in the book face, set off by a gold rule down its leading side, the rule system's words plain after their picture, when they have one, and the round of
 * a fight headed where it changes from the line above; at its foot, where the story stands [now].
 */
@Composable
private fun Story(story: List<Line>, now: String?) {
    Column(Modifier.fillMaxWidth().ruled()) {
        var above: Int? = null
        story.forEach { line ->
            line.round?.takeIf { it != above }?.let { RoundHead(it, Modifier.onRule().padding(start = Sizes.icon + Sizes.near)) }
            above = line.round
            when (line.kind) {
                Line.Kind.Scene -> {
                    val rule = Palette.edge
                    Text(
                        line.text,
                        Modifier.onRule().padding(top = Sizes.apart).drawBehind {
                            drawLine(rule, Offset.Zero, Offset(0f, size.height), Sizes.rule.toPx())
                        }.padding(start = Sizes.margin),
                        style = ruled(MaterialTheme.typography.bodyLarge),
                    )
                }
                Line.Kind.Event -> Row(Modifier.onRule(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(Sizes.icon)) { line.icon?.let { Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.ink) } }
                    Text(line.text, Modifier.weight(1f), style = ruled(MaterialTheme.typography.bodyLarge))
                }
            }
        }
        now?.let { Now(it) }
    }
}

/** The story's foot, a line down: Now, and the title of the scene the story stands in, read out as one. */
@Composable
private fun Now(title: String) {
    Row(
        Modifier.onRule().padding(top = Sizes.apart).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
    ) {
        Text(NOW, Modifier.alignByBaseline(), style = ruled(MaterialTheme.typography.titleSmall))
        Text(title, Modifier.alignByBaseline(), style = ruled(MaterialTheme.typography.titleSmall), color = Palette.muted)
    }
}

/** The word before where the story stands. */
internal const val NOW = "Now"

/**
 * The leads on ruled paper, a line between one and the next, their clues the newest first, each on its rules, each
 * found since they were last seen marked New.
 */
@Composable
private fun Leads(leads: List<Lead>, isNew: (Lead.Clue) -> Boolean) {
    Column(Modifier.fillMaxWidth().ruled()) {
        if (leads.isEmpty()) {
            Text(NO_LEADS, Modifier.onRule(), color = Palette.muted, fontStyle = FontStyle.Italic, style = ruled(MaterialTheme.typography.bodyMedium))
        }
        leads.forEachIndexed { at, lead ->
            if (at > 0) Spacer(Modifier.onRule())
            lead.clues.forEach { clue ->
                Row(Modifier.onRule(), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                    if (isNew(clue)) NewMark(Modifier.alignByBaseline())
                    Text(clue.text, Modifier.weight(1f).alignByBaseline(), style = ruled(MaterialTheme.typography.bodyMedium))
                }
            }
        }
    }
}

/** The mark on a clue found since the leads were last seen. */
@Composable
private fun NewMark(modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = Palette.ink) {
        Text(
            "New",
            Modifier.padding(horizontal = Sizes.near),
            color = Palette.parchment,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** What the leads say before any clue is found. */
internal const val NO_LEADS = "No leads yet. The clues you find are kept here."
