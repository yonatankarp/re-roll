package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A pick drawn as a tile: the wax seal of its [number] key on its corner where it has one, its label, with a star when
 * it is the one suggested and not yet chosen, and the line under it, on one line, unless it is [bare]. A pick the
 * character can have or not ([toggles]) is read out as checked while the character has it, and struck in gold foil on
 * deep oxblood leather; any other, such as a ready hero, is a tile to press. A pick with more to it has a Details
 * button under it where [onDetails] is given, drawn with [details]; pressing the tile calls [onPick].
 */
@Composable
internal fun PickCard(
    choice: Creation.Choice,
    onPick: () -> Unit,
    onDetails: (() -> Unit)?,
    modifier: Modifier = Modifier,
    toggles: Boolean = true,
    number: Int? = null,
    bare: Boolean = false,
    details: Modifier = Modifier,
) {
    val chosen = toggles && choice.selected
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.line)) {
        BookCard(onPick, Modifier.fillMaxWidth().weight(1f), chosen = choice.selected.takeIf { toggles }, number = number, checks = true) {
            Face(choice, chosen, bare)
        }
        if (onDetails != null && choice.detail != null) {
            BookButton(DETAILS, onDetails, details.fillMaxWidth(), description = "$DETAILS of ${choice.label}")
        }
    }
}

/** What a pick's tile says: its label and star, and the line under it unless [bare], in gold foil once [chosen]. */
@Composable
private fun Face(choice: Creation.Choice, chosen: Boolean, bare: Boolean) {
    val struck = if (chosen) Palette.foil else Color.Unspecified
    Column(
        Modifier.padding(start = Sizes.margin, top = Sizes.apart, end = Sizes.wide + Sizes.apart, bottom = Sizes.apart),
        verticalArrangement = Arrangement.spacedBy(Sizes.capGap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            Text(choice.label, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, color = struck)
            // One mark at a time: once the suggested pick is chosen, the check stands in for its star.
            if (choice.recommended && !chosen) {
                Icon(Glyph.Star.vector, null, Modifier.size(Sizes.icon).semantics { contentDescription = SUGGESTED }, tint = Palette.brass)
            }
        }
        if (!bare) choice.summary?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = struck) }
    }
}

/** The button under a pick that opens what more there is to it. */
internal const val DETAILS = "Details"

/** How the star on the pick suggested is read out. */
internal const val SUGGESTED = "Suggested"
