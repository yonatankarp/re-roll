package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * Numbers changed in small steps, such as ability scores: the title and the word under it, then each number's label
 * and note, its minus, its value and its plus, the one pressed giving its answer ([onPick]). A sign with no answer, at
 * the end of the number's range, is drawn and read out as not pressable, and keeps the focus it has, so a keyboard
 * player who reaches the end is not thrown off the row.
 */
@Composable
internal fun StepperRows(steppers: Creation.Steppers, onPick: (Option.Id) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text(steppers.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium, color = Palette.accent)
        Text(steppers.note, style = MaterialTheme.typography.bodyMedium)
        steppers.rows.forEach { row ->
            HorizontalDivider(thickness = Sizes.line, color = Palette.gold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.label, style = MaterialTheme.typography.labelLarge, color = Palette.ink)
                    row.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                Sign(MINUS, "$LOWER ${row.label}", row.minus, onPick)
                Text(row.value, Modifier.widthIn(min = Sizes.fingertip * 2), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Sign(PLUS, "$RAISE ${row.label}", row.plus, onPick)
            }
        }
    }
}

/** A stepper's [sign], read out as [description], giving [answer] when pressed, or not pressable with none. */
@Composable
private fun Sign(sign: String, description: String, answer: Option.Id?, onPick: (Option.Id) -> Unit) {
    BookButton(sign, { answer?.let(onPick) }, enabled = answer != null, description = description)
}

/** The sign on the button that lowers a number. */
internal const val MINUS = "−"

/** The sign on the button that raises a number. */
internal const val PLUS = "+"

/** How the button that lowers a number is read out, before the number's label. */
internal const val LOWER = "Lower"

/** How the button that raises a number is read out, before the number's label. */
internal const val RAISE = "Raise"
