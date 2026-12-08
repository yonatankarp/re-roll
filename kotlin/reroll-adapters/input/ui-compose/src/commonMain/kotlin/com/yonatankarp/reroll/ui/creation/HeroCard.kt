package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The hero as it stands, kept in view while it is made: its title over a gold rule and the line under it, its main
 * numbers and its abilities as tiles, and what it is good at. A [foldable] card, above the step on one page, shows its
 * title and line with a button that unfolds the rest and folds it again; whether it is unfolded is the card's own.
 */
@Composable
fun HeroCard(hero: Creation.Hero, modifier: Modifier = Modifier, foldable: Boolean = false) {
    var unfolded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier.fillMaxWidth().semantics { paneTitle = YOUR_HERO },
        shape = MaterialTheme.shapes.medium,
        color = Palette.panel,
        border = BorderStroke(Sizes.rule, Palette.gold),
    ) {
        Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Subheading(hero.title)
                    Text(hero.subtitle, style = MaterialTheme.typography.bodyMedium)
                }
                if (foldable) {
                    BookButton(
                        if (unfolded) HIDE else SHOW, { unfolded = !unfolded },
                        Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN }, description = YOUR_HERO,
                    )
                }
            }
            if (!foldable || unfolded) {
                Grid(hero.numbers, NUMBERS_ACROSS) { row, room -> Tile(row, room) }
                Grid(hero.abilities, ABILITIES_ACROSS) { row, room -> Tile(row, room) }
                hero.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

/** A number of the hero's in its own small box: its label over its value. */
@Composable
private fun Tile(row: Sheet.Row, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.small, color = Palette.panel, border = BorderStroke(Sizes.line, Palette.edge)) {
        Column(Modifier.padding(Sizes.capGap), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(row.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text(row.value, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
}

/** How the hero's card is read out, and what its button on one page says it unfolds. */
internal const val YOUR_HERO = "Your hero"

/** The button that unfolds the hero's card on one page. */
internal const val SHOW = "Show"

/** The button that folds the hero's card away on one page. */
internal const val HIDE = "Hide"

/** How many of the hero's main numbers stand side by side. */
private const val NUMBERS_ACROSS = 4

/** How many of the hero's abilities stand side by side. */
private const val ABILITIES_ACROSS = 3
