package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The party's camp, a letter over the page under the campfire: the [rests] the scene offers, each a card with its small
 * print and the seal of the number key that takes it on its corner ([onRest]), and Not now ([onClose]) with the Esc
 * keycap, which holds the keyboard as it opens, as Esc does.
 * Where the scene offers no rest, the letter says why instead, with Not now alone.
 */
@Composable
internal fun Camp(rests: List<ChoiceGroup.Choice>, onRest: (ChoiceGroup.Choice) -> Unit, onClose: () -> Unit) {
    val numbers = remember { NumberKeys() }
    Letter(
        if (rests.isEmpty()) NO_REST else MAKE_CAMP,
        onClose,
        body = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Icon(Glyph.Rest.vector, null, Modifier.size(Sizes.seal), tint = Palette.brass)
            }
            if (rests.isEmpty()) {
                Text(WHY_NO_REST, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(STOPS_TO_REST, style = MaterialTheme.typography.bodyLarge)
                rests.forEachIndexed { at, rest -> RestCard(rest, at + 1) { onRest(rest) } }
            }
        },
        modifier = Modifier.onPreviewKeyEvent { event ->
            val rest = numbers.picked(event)?.let { rests.getOrNull(it - 1) }
            rest?.let(onRest)
            rest != null
        },
    ) { first -> BookButton(NOT_NOW, onClose, first, keycap = ESC) }
}

/** A rest as a card to press ([onClick]), its label in small capitals over its small print, with its key's [number]. */
@Composable
private fun RestCard(rest: ChoiceGroup.Choice, number: Int, onClick: () -> Unit) {
    BookCard(onClick, Modifier.fillMaxWidth(), number = number) {
        Column(Modifier.padding(horizontal = Sizes.wide, vertical = Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
            Text(rest.label, style = MaterialTheme.typography.titleSmall, color = Palette.accent)
            rest.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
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

/** What puts the camp away. */
internal const val NOT_NOW = "Not now"
