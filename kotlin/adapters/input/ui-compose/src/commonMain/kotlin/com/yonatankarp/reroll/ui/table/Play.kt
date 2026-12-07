package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.WidthClass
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
 * The page takes the keyboard's focus as each page is shown, so the number keys work without a click.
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
    val focus = remember { FocusRequester() }
    LaunchedEffect(page) { focus.requestFocus() }
    val keys = Modifier.onPreviewKeyEvent { event ->
        val choice = DIGITS.indexOf(event.key).takeIf { it >= 0 }?.let { page?.numbered?.getOrNull(it) }
        // While a choice is asked about, its dialog holds the keyboard, so no digit reaches the page.
        if (event.type == KeyEventType.KeyDown && choice != null) onChoose(choice)
        choice != null
    }
    val leaf: @Composable ColumnScope.() -> Unit = {
        Leaf(screen, page, onChoose, onPlayAgain, onMenu, onParty = { party = true })
    }
    Box(Modifier.fillMaxSize().then(keys).focusRequester(focus).focusable(), contentAlignment = Alignment.TopCenter) {
        when (width) {
            WidthClass.Desktop -> Row(Modifier.widthIn(max = Sizes.page).fillMaxHeight().padding(Sizes.margin)) {
                Painting(screen, Modifier.weight(1f).fillMaxHeight())
                VerticalDivider(Modifier.padding(horizontal = Sizes.margin), thickness = Sizes.rule, color = Palette.gold)
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leaf)
            }
            WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize()) {
                Painting(screen, Modifier.fillMaxWidth().height(width.banner))
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(Sizes.margin),
                    verticalArrangement = Arrangement.spacedBy(Sizes.margin),
                    content = leaf,
                )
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
 * then, kept in view below them, the refusal of the last answer and the choices, or how the story ended.
 */
@Composable
private fun ColumnScope.Leaf(
    screen: PlayScreen,
    page: Page?,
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
            // The choices come first in the measuring, up to their share of the page, so they stay in view below a long
            // scene, whose lines scroll in what is left; a short scene leaves them right under it.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val choicesAtMost = maxHeight * CHOICES_SHARE
                Column(verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                    StoryLines(page.lines, Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()))
                    screen.refusal?.let {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.bodyLarge)
                    }
                    Column(
                        Modifier.heightIn(max = choicesAtMost).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Sizes.near),
                    ) {
                        when (val closing = page.closing) {
                            null -> ChoiceList(page.choices, page.endsEarly, onChoose)
                            else -> Ending(closing, onPlayAgain, onMenu)
                        }
                    }
                }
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

/** The keys that pick the first choice to the ninth. */
private val DIGITS = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
