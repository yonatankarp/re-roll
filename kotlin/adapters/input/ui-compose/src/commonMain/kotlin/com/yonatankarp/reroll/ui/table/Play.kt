package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The game screen, an open book: on a desktop the painting on the left page and the story on the right; on a tablet
 * or a phone one page, the painting across its top. The story's lines read down the page and the choices stay below
 * them in view, each pressed or picked by its number key ([onChoose]); a choice that ends the adventure early is put
 * to the player first ([onEndHere], [onKeepPlaying]). Once the story has ended, its words, then Play again
 * ([onPlayAgain]) and the way back to the menu ([onMenu]). The party's sheets open in a drawer, when there are any.
 * The page takes the keyboard's focus as each page is shown, so the number keys work without a click, and takes no
 * pick, by key or by press, until it has come in, so a second press meant for the page before never lands on a choice
 * the player has not seen.
 */
@Composable
fun Play(
    screen: PlayScreen,
    width: WidthClass,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    onEndHere: () -> Unit,
    onKeepPlaying: () -> Unit,
    onPlayAgain: () -> Unit,
    onMenu: () -> Unit,
) {
    val page = when (val run = screen.run) {
        PlayScreen.Run.Opening, PlayScreen.Run.Refused -> null
        is PlayScreen.Run.Playing -> run.page
    }
    var party by remember { mutableStateOf(false) }
    val turn = turnOf(page)
    val pick: (ChoiceGroup.Choice) -> Unit = { if (turn.value == 1f) onChoose(it) }
    // A question's dialog holds the keyboard, so the key that raised it is let go there, unseen: a new question, or
    // its putting away, starts the keys afresh.
    val numbers = remember(screen.asking) { NumberKeys() }
    val keys = Modifier.onPreviewKeyEvent { event ->
        val choice = numbers.picked(event)?.let { page?.numbered?.getOrNull(it - 1) }
        // The party's drawer leaves the page in view and may leave it the keyboard, but nothing is picked behind it.
        if (choice != null && !party) pick(choice)
        choice != null
    }
    val leaf: @Composable ColumnScope.() -> Unit = {
        Leaf(screen, page, Modifier.turnedBy(turn), pick, onPlayAgain, onMenu, onParty = { party = true })
    }
    Box(Modifier.fillMaxSize().then(keys).holdsTheKeyboard(page), contentAlignment = Alignment.TopCenter) {
        when (width) {
            WidthClass.Desktop -> Row(Modifier.widthIn(max = Sizes.page).fillMaxHeight().padding(Sizes.margin)) {
                // An ending's title heads the right page, so the painting's caption is the scene's only while it goes on.
                LeftPage(screen, page?.takeIf { it.closing == null }?.title, Modifier.weight(1f).fillMaxHeight())
                VerticalDivider(Modifier.padding(horizontal = Sizes.margin), thickness = Sizes.rule, color = Palette.gold)
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leaf)
            }
            WidthClass.Tablet, WidthClass.Phone -> BoxWithConstraints(Modifier.fillMaxSize()) {
                // A short window keeps the page its room to read and choose in: the band gives up what the page needs,
                // and is left out when too little of it is left to show.
                val band = minOf(width.banner, maxHeight - with(LocalDensity.current) { Sizes.readingRoom.toDp() })
                Column(Modifier.fillMaxSize()) {
                    if (band >= Sizes.leastBanner) Painting(screen, Modifier.fillMaxWidth().height(band))
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(Sizes.margin),
                        verticalArrangement = Arrangement.spacedBy(Sizes.margin),
                        content = leaf,
                    )
                }
            }
        }
    }
    if (party && page != null) PartyDrawer(page.party, width, onClose = { party = false })
    screen.asking?.let { choice ->
        Confirmation(
            "End the adventure here? “${choice.label}” ends this adventure. Other choices carry the story on.",
            keep = "Keep playing", leave = "End the adventure here", onKeep = onKeepPlaying, onLeave = onEndHere,
        )
    }
}

/**
 * The page the story is read on: the adventure's title, the party's button when there is a party, the lines told,
 * then, kept in view below them, the refusal of the last answer and the choices, or how the story ended, these coming
 * in as [turning] has them.
 */
@Composable
private fun ColumnScope.Leaf(
    screen: PlayScreen,
    page: Page?,
    turning: Modifier,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    onPlayAgain: () -> Unit,
    onMenu: () -> Unit,
    onParty: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Heading(screen.adventure.title, Modifier.weight(1f))
        if (page != null && page.party.isNotEmpty()) BookButton("Party", onParty, description = "The party's sheets")
    }
    when (screen.run) {
        PlayScreen.Run.Opening -> Unit
        PlayScreen.Run.Refused -> {
            Text("This adventure can't be played: something in its files is wrong.", style = MaterialTheme.typography.bodyLarge)
            BookButton("Back to the menu", onMenu)
        }
        is PlayScreen.Run.Playing -> if (page != null) {
            StoryAndChoices(
                Modifier.weight(1f).fillMaxWidth().then(turning),
                story = { StoryLines(page.lines, Modifier.verticalScroll(rememberScrollState())) },
                refusal = {
                    screen.refusal?.let {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.bodyLarge)
                    }
                },
                choices = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        when (val closing = page.closing) {
                            null -> ChoiceList(page.choices, page.endsEarly, onChoose)
                            else -> Ending(closing, onPlayAgain, onMenu)
                        }
                    }
                },
            )
        }
    }
}

/**
 * The scene's lines, then the refusal of the last answer, then the choices, one under the other. The choices take all
 * the room they need that the lines leave them, so every one is in view when the page has room; under a long scene they
 * keep at least [CHOICES_SHARE] of the page and scroll in it, and the lines scroll in the rest.
 */
@Composable
private fun StoryAndChoices(
    modifier: Modifier,
    story: @Composable () -> Unit,
    refusal: @Composable () -> Unit,
    choices: @Composable () -> Unit,
) {
    val gap = Sizes.margin
    Layout(listOf(story, refusal, choices), modifier) { (lines, refused, offered), constraints ->
        val space = gap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val told = refused.map { it.measure(loose) }
        val rest = (constraints.maxHeight - told.sumOf { it.height + space } - space).coerceAtLeast(0)
        val wanted = offered.sumOf { it.maxIntrinsicHeight(constraints.maxWidth) }
        val keptForChoices = minOf(wanted, (constraints.maxHeight * CHOICES_SHARE).toInt())
        val read = lines.map { it.measure(loose.copy(maxHeight = (rest - keptForChoices).coerceAtLeast(0))) }
        val shown = offered.map { it.measure(loose.copy(maxHeight = (rest - read.sumOf { it.height }).coerceAtLeast(0))) }
        val stacked = read + told + shown
        val height = stacked.sumOf { it.height } + space * (stacked.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            stacked.forEach {
                it.placeRelative(0, y)
                y += it.height + space
            }
        }
    }
}

/** How the story ended, then Play again, the button to prefer, and the way back to the menu. */
@Composable
private fun Ending(closing: Closing, onPlayAgain: () -> Unit, onMenu: () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Heading(closing.title)
        closing.text?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
        BookButton("Play again", onPlayAgain, look = ButtonLook.Filled)
        BookButton("Back to the menu", onMenu)
    }
}

/** How tall the painting across the top of one page is at this width. */
private val WidthClass.banner: Dp
    get() = when (this) {
        WidthClass.Phone, WidthClass.Desktop -> Sizes.banner
        WidthClass.Tablet -> Sizes.tabletBanner
    }

/** The most of the page the choices take before they scroll, leaving the rest to the scene. */
private const val CHOICES_SHARE = 0.6f
