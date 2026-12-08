package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.sheet.RollList

/**
 * The journal in a drawer, at the screen's tab: the story told since the run began, each scene in italics in the
 * headings' red and the rule system's words plain, scrolled to the newest line; the rolls made, the newest answer's
 * first; or the leads found, each secret's clues
 * on a card of their own, the newest first, a clue found since the leads were last looked at marked New, and the Leads
 * tab marked while it has one. It takes the keyboard to the tab shown as it opens, so a screen reader starts there, and
 * Ctrl+J (⌘J on a Mac) in it puts it away, Ctrl+I (⌘I) opens the party's drawer in its place, and Ctrl+S (⌘S) saves
 * the run as on the page. Its title, Close and tabs stay in place while the story or the leads scroll
 * below them; on a tablet or desktop it opens [top] below the top of the game screen. What the player does is sent up
 * to [intents].
 */
@Composable
fun JournalDrawer(screen: PlayScreen, page: Page, width: WidthClass, top: Dp, intents: PlayIntents) {
    val scroll = rememberScrollState()
    val shown = remember { FocusRequester() }
    // The journal holds the keyboard while it is open, so the page's Ctrl+S is read here too.
    val keys = Modifier.onPreviewKeyEvent { event ->
        when {
            event.togglesTheJournal() -> intents.toggleJournal()
            event.togglesTheSheets() -> intents.toggleParty()
            event.savesTheRun() -> intents.save()
            else -> return@onPreviewKeyEvent false
        }
        true
    }
    val tabs: @Composable ColumnScope.() -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            PlayScreen.JournalTab.entries.forEach { tab ->
                val open = tab == screen.tab
                val marked = tab == PlayScreen.JournalTab.Leads && screen.newLeads && !open
                BookButton(
                    if (marked) "${tab.label} •" else tab.label,
                    { intents.showTab(tab) },
                    Modifier.then(if (open) Modifier.focusRequester(shown) else Modifier).semantics {
                        role = Role.Tab
                        selected = open
                    },
                    look = if (open) ButtonLook.Filled else ButtonLook.Plain,
                    description = if (marked) "${tab.label}, with new clues" else tab.label,
                )
            }
        }
        // Here, with the tabs, since on a phone the drawer's sheet is drawn apart from the page.
        LaunchedEffect(Unit) { shown.requestFocus() }
    }
    Drawer("Journal", width, onClose = intents::close, modifier = keys, top = top, scroll = scroll, head = tabs) {
        when (screen.tab) {
            PlayScreen.JournalTab.Story -> Story(page.story)
            PlayScreen.JournalTab.Rolls -> RollList(page.rolls)
            PlayScreen.JournalTab.Leads -> Leads(page.leads, screen::isNew)
        }
        // The story opens at its newest line, and stays there as the drawer finds its height.
        LaunchedEffect(screen.tab) {
            if (screen.tab == PlayScreen.JournalTab.Story) snapshotFlow { scroll.maxValue }.collect { scroll.scrollTo(it) }
        }
    }
}

/** Every line of the story, in order: a scene in italics in the headings' red, the rule system's words plain. */
@Composable
private fun Story(story: List<Line>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        story.forEach { line ->
            when (line.kind) {
                Line.Kind.Scene -> Text(line.text, color = Palette.accent, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
                Line.Kind.Event -> Text(line.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The leads, each on a card of its own, their clues the newest first, each found since they were last seen marked New. */
@Composable
private fun Leads(leads: List<Lead>, isNew: (Lead.Clue) -> Boolean) {
    if (leads.isEmpty()) {
        Text(NO_LEADS, color = Palette.muted, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
    }
    leads.forEach { lead ->
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = Palette.parchment,
            border = BorderStroke(Sizes.line, Palette.edge),
        ) {
            Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                lead.clues.forEach { clue ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                        if (isNew(clue)) NewMark()
                        Text(clue.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** The mark on a clue found since the leads were last seen. */
@Composable
private fun NewMark() {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = Palette.accent) {
        Text(
            "New",
            Modifier.padding(horizontal = Sizes.near),
            color = Palette.accentInk,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** What the leads say before any clue is found. */
internal const val NO_LEADS = "No leads yet. The clues you find are kept here."
