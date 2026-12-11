package com.yonatankarp.reroll.ui.table

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.look.BookButton

/**
 * The party's camp, a letter over the page: the [rests] the scene offers, each with its small print and the seal of the
 * number key that takes it ([onRest]), and Not now ([onClose]), which holds the keyboard as it opens, as Esc does.
 * Where the scene offers no rest, the letter says why instead, with Not now alone.
 */
@Composable
internal fun Camp(rests: List<ChoiceGroup.Choice>, onRest: (ChoiceGroup.Choice) -> Unit, onClose: () -> Unit) {
    val numbers = remember { NumberKeys() }
    Letter(
        if (rests.isEmpty()) NO_REST else MAKE_CAMP,
        onClose,
        body = {
            if (rests.isEmpty()) {
                Text(WHY_NO_REST, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(STOPS_TO_REST, style = MaterialTheme.typography.bodyLarge)
                ChoiceList(listOf(ChoiceGroup(null, rests)), emptySet(), onRest)
            }
        },
        modifier = Modifier.onPreviewKeyEvent { event ->
            val rest = numbers.picked(event)?.let { rests.getOrNull(it - 1) }
            rest?.let(onRest)
            rest != null
        },
    ) { first -> BookButton(NOT_NOW, onClose, first) }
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
