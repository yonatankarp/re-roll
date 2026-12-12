package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Ribbons
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.sheet.RollList
import com.yonatankarp.reroll.ui.sheet.RoundHead

/**
 * The journal in a folio, at the screen's ribbon: the story told since the run began, each scene in small capitals
 * set off by a rule and the rule system's words plain after their pictures, the rounds of a fight headed, where it
 * stands now at its foot, scrolled to the newest line; the rolls made, the newest answer's
 * first; or the leads found, each secret's clues
 * on a card of their own, the newest first, a clue found since the leads were last looked at marked New, and the Leads
 * tab marked while it has one. It takes the keyboard to the tab shown as it opens, so a screen reader starts there. Its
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
            PlayScreen.JournalTab.entries,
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
        }
        // The story opens at its newest line, and stays there as the drawer finds its height.
        LaunchedEffect(screen.tab) {
            if (screen.tab == PlayScreen.JournalTab.Story) snapshotFlow { scroll.maxValue }.collect { scroll.scrollTo(it) }
        }
    }
}

/**
 * Every line of the story, in order: a scene by its title in small capitals in the accent, set off by a rule of the
 * accent down its leading side, the rule system's words plain after their picture, when they have one, and the round of
 * a fight headed where it changes from the line above; at its foot, where the story stands [now].
 */
@Composable
private fun Story(story: List<Line>, now: String?) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        var above: Int? = null
        story.forEach { line ->
            line.round?.takeIf { it != above }?.let { RoundHead(it, Modifier.padding(start = Sizes.icon + Sizes.near)) }
            above = line.round
            when (line.kind) {
                Line.Kind.Scene -> {
                    val rule = Palette.accent
                    Text(
                        line.text,
                        Modifier.padding(top = Sizes.apart).drawBehind {
                            drawLine(rule, Offset.Zero, Offset(0f, size.height), Sizes.rule.toPx())
                        }.padding(start = Sizes.margin),
                        color = Palette.accent,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Line.Kind.Event -> Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                    Box(Modifier.size(Sizes.icon)) { line.icon?.let { Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.accent) } }
                    Text(line.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        now?.let { Now(it) }
    }
}

/** The story's foot over a hairline: Now, and the title of the scene the story stands in, read out as one. */
@Composable
private fun Now(title: String) {
    Column(Modifier.padding(top = Sizes.apart).semantics(mergeDescendants = true) {}) {
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        Row(Modifier.padding(top = Sizes.near), horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalAlignment = Alignment.CenterVertically) {
            Text(NOW, style = MaterialTheme.typography.labelLarge, color = Palette.label)
            Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.muted)
        }
    }
}

/** The picture for each of a line's icons. */
private val Icon.glyph: Glyph
    get() = when (this) {
        Icon.Hit -> Glyph.Hit
        Icon.Miss -> Glyph.Miss
        Icon.Spell -> Glyph.Spell
        Icon.Success -> Glyph.Check
        Icon.Failure -> Glyph.Close
    }

/** The word before where the story stands. */
internal const val NOW = "Now"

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
