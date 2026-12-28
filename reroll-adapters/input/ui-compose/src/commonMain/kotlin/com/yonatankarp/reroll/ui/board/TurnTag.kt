package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A fighter's [place] in the turn order as an ordinal, such as "2nd", outlined in ink; filled with ink, never gold, while
 * it is their turn ([acting]).
 */
@Composable
fun TurnTag(place: Int, acting: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Sizes.near)
    val filled = if (acting) Modifier.background(Palette.ink, shape) else Modifier
    Text(
        ordinal(place),
        modifier.then(filled).border(Sizes.line, Palette.ink, shape).padding(horizontal = Sizes.near / 2),
        style = MaterialTheme.typography.labelSmall,
        color = if (acting) Palette.parchment else Palette.ink,
        softWrap = false,
    )
}

/** [place] as an ordinal: "1st", "2nd", "3rd", "4th", and "11th" to "13th" whatever their last figure. */
internal fun ordinal(place: Int): String {
    val suffix = if (place % 100 in 11..13) {
        "th"
    } else {
        when (place % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
    return "$place$suffix"
}

/** How a fighter's [place] in the turn order is read out. */
fun inTurn(place: Int): String = "${ordinal(place)} in turn"

/** What a screen reader says of the fighter whose turn it is. */
const val THEIR_TURN = "Their turn"
