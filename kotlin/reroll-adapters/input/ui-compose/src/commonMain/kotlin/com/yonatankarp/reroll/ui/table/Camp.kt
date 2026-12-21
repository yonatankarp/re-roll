package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.sheet.glyph

/**
 * The party's camp, a letter over the page under the campfire: the [rests] the scene offers, each a card with its small
 * print and the seal of the number key that takes it on its corner ([onRest]), drawn in full where the [camp] shows it:
 * its picture, its name with how long it takes, and what it would come to for each of the party under a rule, and Not now ([onClose]) with the Esc
 * keycap, which holds the keyboard as it opens, as Esc does.
 * Where the scene offers no rest, the letter says why instead, with Not now alone: in a fight going on ([fighting]), that
 * it is one; otherwise every reason there may be.
 */
@Composable
internal fun Camp(rests: List<ChoiceGroup.Choice>, camp: Map<Option.Id, Rest>, fighting: Boolean, onRest: (ChoiceGroup.Choice) -> Unit, onClose: () -> Unit) {
    val numbers = remember { NumberKeys() }
    Letter(
        if (rests.isEmpty()) NO_REST else MAKE_CAMP,
        onClose,
        body = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Icon(Glyph.Rest.vector, null, Modifier.size(Sizes.seal), tint = Palette.brass)
            }
            if (rests.isEmpty()) {
                Text(if (fighting) NO_REST_IN_A_FIGHT else WHY_NO_REST, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(STOPS_TO_REST, style = MaterialTheme.typography.bodyLarge)
                rests.forEachIndexed { at, rest -> RestCard(rest, camp[rest.option], at + 1) { onRest(rest) } }
            }
        },
        modifier = Modifier.onPreviewKeyEvent { event ->
            val rest = numbers.picked(event)?.let { rests.getOrNull(it - 1) }
            rest?.let(onRest)
            rest != null
        },
    ) { first -> BookButton(NOT_NOW, onClose, first, keycap = ESC) }
}

/**
 * A rest as a card to press ([onClick]), with its key's [number]: its label in small capitals over its small print, or,
 * where it is shown in [full], its picture, its name in small capitals with how long it takes at the trailing side, its
 * small print, and under a rule what it would come to for each of the party.
 */
@Composable
private fun RestCard(rest: ChoiceGroup.Choice, full: Rest?, number: Int, onClick: () -> Unit) {
    BookCard(onClick, Modifier.fillMaxWidth(), number = number) {
        Row(Modifier.padding(horizontal = Sizes.wide, vertical = Sizes.margin), horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            full?.let { Icon(it.icon.glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.accent) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                // The name keeps its line; a long wait wraps at the trailing side instead.
                Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.Top) {
                    Text(full?.name ?: rest.label, style = MaterialTheme.typography.titleSmall, color = Palette.accent)
                    full?.let { Text(it.hours, Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium, color = Palette.muted) }
                }
                rest.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (full != null && full.preview.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = Sizes.near / 2), thickness = Sizes.line, color = Palette.edge)
                    full.preview.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

/** The camp's title where the scene offers rests. */
internal const val MAKE_CAMP = "Make camp"

/** What the camp says above the rests. */
internal const val STOPS_TO_REST = "The party stops to rest."

/** The camp's title where the scene offers none. */
internal const val NO_REST = "No rest now"

/** Why the scene offers no rest, for every reason it may have. */
internal const val WHY_NO_REST = "The party can rest only where it's safe to stop, never in a fight, and once in a scene."

/** Why there is no rest in a fight going on. */
internal const val NO_REST_IN_A_FIGHT = "The party can't rest in the middle of a fight."

/** What puts the camp away. */
internal const val NOT_NOW = "Not now"
