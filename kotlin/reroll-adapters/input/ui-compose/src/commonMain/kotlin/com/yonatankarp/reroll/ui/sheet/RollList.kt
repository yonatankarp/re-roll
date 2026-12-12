package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The rolls for the journal, as given: those of each answer together, a gold rule between answers, each roll a row on
 * a hairline. With none: [NO_ROLLS].
 */
@Composable
fun RollList(rolls: List<List<Roll>>) {
    if (rolls.isEmpty()) {
        Text(NO_ROLLS, color = Palette.muted, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
    }
    rolls.forEachIndexed { at, answer ->
        if (at > 0) HorizontalDivider(thickness = Sizes.rule, color = Palette.gold)
        Column(Modifier.fillMaxWidth()) { answer.forEach { RollRow(it) } }
    }
}

/**
 * One roll as a row: who rolled in small capitals in the accent and what was rolled, the arithmetic under them in small
 * print, and how it came out, a word and its mark, a success in the colour of success and a failure in the muted ink.
 * Read out as one: "Who · what · the arithmetic", then the outcome's word.
 */
@Composable
private fun RollRow(roll: Roll) {
    val outcome = when (roll.outcome) {
        Roll.Outcome.Success -> Mark.Success
        Roll.Outcome.Failure -> Mark.Failure
        Roll.Outcome.None -> null
    }
    val said = listOfNotNull("${roll.actor} · ${roll.label} · ${roll.math}", outcome?.word?.lowercase()).joinToString(", ")
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = said }) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.choice),
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    buildAnnotatedString {
                        withStyle(MaterialTheme.typography.titleSmall.toSpanStyle().copy(color = Palette.accent)) { append(roll.actor) }
                        append(" ${roll.label}")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(roll.math, style = MaterialTheme.typography.bodyMedium)
            }
            outcome?.let {
                val colour = if (it == Mark.Success) Palette.success else Palette.muted
                Icon(it.glyph.vector, null, Modifier.size(Sizes.icon), tint = colour)
                Text(it.word, style = MaterialTheme.typography.labelLarge, color = colour)
            }
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

/** How a roll that had something to reach came out, by its [word] and the [glyph] beside it. */
private enum class Mark(val word: String, val glyph: Glyph) {
    Success("Success", Glyph.Check),
    Failure("Failure", Glyph.Close),
}

/** What the rolls say before any die is rolled. */
const val NO_ROLLS = "No rolls yet."
