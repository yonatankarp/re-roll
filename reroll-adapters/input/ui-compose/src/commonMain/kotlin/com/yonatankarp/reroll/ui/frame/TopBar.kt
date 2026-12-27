package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The leather bar across the top of every screen, stitched and edged in gilt, in one of three states. Each button is
 * named by a word as well as its glyph where the bar has room: beside the glyph where all it holds fits so, else under
 * it where that fits, else the glyph alone, so the words never take the room of the vitals, the steps or the game's
 * name ([WordPlace], tried in its order). Off a run, the game's name and Menu. While a hero is made during a [game], Back,
 * which takes back the last step or leaves, the steps of the making, and Menu. Through the rest of a run, the hero's
 * vitals, then Rest, Party, Journal and Save, and Menu; a phone's bar keeps the vitals and Menu, the rest being in its
 * bar at the foot. Menu opens the game's other things ([onMenu]), gilt while they are open ([menuOpen]). Each item
 * keeps its place in its state, unavailable rather than gone.
 */
@Composable
fun TopBar(width: WidthClass, game: GameBar?, menuOpen: Boolean, onMenu: () -> Unit) {
    val phone = width == WidthClass.Phone
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (phone) Sizes.phoneBar else Sizes.bar).leather(stitched = !phone),
        contentAlignment = Alignment.Center,
    ) {
        val inset = Modifier.fillMaxWidth().padding(horizontal = if (width == WidthClass.Desktop) BAR_INSET else Sizes.margin, vertical = Sizes.near / 2)
        SubcomposeLayout(inset) { constraints ->
            // Each way of setting the words is tried on a copy that is measured whole and never placed, kept from
            // screen readers, and the first that fits the bar's width is the one drawn.
            val words = WordPlace.entries.firstOrNull { place ->
                subcompose(place) { Items(width, game, menuOpen, onMenu, place, Modifier.clearAndSetSemantics {}) }
                    .single().maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth
            } ?: WordPlace.None
            val bar = subcompose(BAR) { Items(width, game, menuOpen, onMenu, words, Modifier.fillMaxWidth()) }.single().measure(constraints)
            layout(bar.width, bar.height) { bar.place(0, 0) }
        }
    }
}

/** What the bar holds in its state, its buttons' words set as [words] says. */
@Composable
private fun Items(width: WidthClass, game: GameBar?, menuOpen: Boolean, onMenu: () -> Unit, words: WordPlace, modifier: Modifier) {
    val phone = width == WidthClass.Phone
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        when {
            game == null -> Logo(Modifier.weight(1f))
            game.making -> {
                BarButton(Glyph.Back, "Back", words, game::back)
                StepTrack(game.steps, width, game.onStep, Modifier.weight(1f))
            }
            else -> {
                Box(Modifier.weight(1f)) { game.player?.let { Vitals(it, game) } }
                if (!phone) GameButtons(game, words)
            }
        }
        BarButton(Glyph.Menu, "Menu", words, onMenu, open = menuOpen)
    }
}

/**
 * The game's own buttons on a desktop's or a tablet's bar: Rest, faded where the scene offers none and still pressed
 * to be told why; Party, Journal and Save, each unavailable where it has nothing to do.
 */
@Composable
private fun GameButtons(game: GameBar, words: WordPlace) {
    val open = game.open
    BarButton(Glyph.Rest, "Rest", words, game.intents::camp, open = open == GameBar.Opened.Camp, enabled = game.shown, unoffered = NONE_NOW.takeUnless { game.rests })
    BarButton(Glyph.Party, "Party", words, game.intents::toggleParty, open = open == GameBar.Opened.Party, enabled = game.party, command = FrameShortcut.Party)
    BarButton(Glyph.Journal, "Journal", words, game.intents::toggleJournal, open = open == GameBar.Opened.Journal, enabled = game.shown, command = FrameShortcut.Journal)
    BarButton(Glyph.Save, "Save", words, game.intents::save, description = "Save the game", enabled = game.underWay, command = FrameShortcut.Save)
}

/** The game's name, on one line, smaller where a narrow window and large text leave it too little room. */
@Composable
private fun Logo(modifier: Modifier) {
    Text(
        "Re-roll",
        modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = MaterialTheme.typography.labelLarge.fontSize,
            maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
        ),
    )
}

/**
 * The bar's tooled leather, darker toward its foot, with a gilt hairline along its foot and, where the bar is tall
 * enough not to cross what is on it ([stitched]), a line of stitches a little above it.
 */
@Composable
private fun Modifier.leather(stitched: Boolean): Modifier {
    val scheme = Palette
    return drawBehind {
        drawRect(Brush.verticalGradient(listOf(scheme.leather, scheme.leatherDeep)))
        val line = Sizes.line.toPx()
        if (stitched) {
            val y = size.height - Sizes.tooling.toPx() - line
            val stitches = PathEffect.dashPathEffect(floatArrayOf(Sizes.stitch.toPx(), Sizes.stitchGap.toPx()))
            drawLine(scheme.stitch, Offset(0f, y), Offset(size.width, y), line, pathEffect = stitches)
        }
        drawRect(scheme.gold, Offset(0f, size.height - line), Size(size.width, line))
    }
}

/** What Rest says of itself where the scene offers no rest. */
internal const val NONE_NOW = "none now"

/** The slot of the bar that is drawn, apart from those of each [WordPlace] only measured. */
private const val BAR = "bar"

/** How far in from the window's sides the bar's content stands on a desktop: in line with the pages' outer edges. */
private val BAR_INSET = Sizes.bookSide + Sizes.cover
