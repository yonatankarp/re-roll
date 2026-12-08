package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The rolls for the journal, as given: those of each answer together, a gold rule between answers. A roll reads who
 * rolled in the headings' red, then what was rolled and the arithmetic, then a tick for a success or a cross for a
 * failure, read out as the word. With none: [NO_ROLLS].
 */
@Composable
fun RollList(rolls: List<List<Roll>>) {
    if (rolls.isEmpty()) {
        Text(NO_ROLLS, color = Palette.muted, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
    }
    rolls.forEachIndexed { at, answer ->
        if (at > 0) HorizontalDivider(thickness = Sizes.line, color = Palette.gold)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            answer.forEach { RollLine(it) }
        }
    }
}

/** One roll: "Who · what · the arithmetic", and its mark. */
@Composable
private fun RollLine(roll: Roll) {
    val said = "${roll.actor} · ${roll.label} · ${roll.math}"
    val mark = when (roll.outcome) {
        Roll.Outcome.Success -> SUCCESS
        Roll.Outcome.Failure -> FAILURE
        Roll.Outcome.None -> null
    }
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Palette.accent)) { append(roll.actor) }
            append(" · ${roll.label} · ${roll.math}")
            mark?.let { append(" ${it.first}") }
        },
        Modifier.semantics { contentDescription = listOfNotNull(said, mark?.second).joinToString(", ") },
        color = Palette.ink,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** A success's mark, and the word it is read out as. */
private val SUCCESS = "✓" to "success"

/** A failure's mark, and the word it is read out as. */
private val FAILURE = "✗" to "failure"

/** What the rolls say before any die is rolled. */
const val NO_ROLLS = "No rolls yet."
