package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A [notice] told at once, as an error: its words; then, where what failed can be tried again, Try again ([onRetry]),
 * the step to take; and its details folded away under Details, unfolded and folded again by pressing it. A phone's
 * screen pins its Try again at the page's foot itself and hands none here. Whether the details are unfolded is the
 * line's own, like a scroll: nothing is open over the screen and the game is not waiting on it.
 */
@Composable
fun NoticeLine(notice: Notice, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    var unfolded by rememberSaveable(notice) { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text(
            notice.words,
            Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            color = Palette.accent,
            style = MaterialTheme.typography.bodyLarge,
        )
        onRetry?.let { BookButton(TRY_AGAIN, it, look = ButtonLook.Filled) }
        if (notice.details.isNotEmpty()) {
            BookButton(
                DETAILS,
                { unfolded = !unfolded },
                Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN },
                look = ButtonLook.Text,
            )
            if (unfolded) Text(notice.details.joinToString("\n"), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The button that tries again what failed. */
internal const val TRY_AGAIN = "Try again"

/** The button the details of a notice are folded under. */
internal const val DETAILS = "Details"

/** What the Details button says of the details while they are unfolded. */
internal const val SHOWN = "Shown"

/** What the Details button says of the details while they are folded away. */
internal const val HIDDEN = "Hidden"
