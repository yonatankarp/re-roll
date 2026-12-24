package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A row of a list, on a hairline: its label, its value in small print under it, and the button of its answer, given by [onAnswer] while the decision offers it
 * and otherwise drawn not pressable, with its hint under it saying when it will be. A row with more to it is pressed to
 * unfold that below it and pressed again to fold it, read out as shown or hidden; whether it is unfolded is the row's
 * own, like a scroll, and the game does not wait on it. A row barred for now is greyed, with why under its value.
 */
@Composable
internal fun ListedRow(row: Sheet.Row, onAnswer: (Sheet.Answer) -> Unit) {
    var unfolded by rememberSaveable(row) { mutableStateOf(false) }
    // A row that cannot be used now is greyed, its hint saying why.
    val ink = if (row.barred != null) Palette.muted else Color.Unspecified
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizes.choice)
                .then(if (row.detail != null) folding(unfolded) { unfolded = !unfolded } else Modifier),
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            row.icon?.let { Icon(it.glyph.vector, null, Modifier.size(Sizes.icon).testTag(ROW_ICON), tint = Palette.accent) }
            Column(Modifier.weight(1f)) {
                Text(
                    if (row.detail == null) row.label else "${if (unfolded) UNFOLDED else FOLDED} ${row.label}",
                    color = ink,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (row.value.isNotEmpty()) Text(row.value, color = ink, style = MaterialTheme.typography.bodyMedium)
                row.barred?.let { Text(it, color = ink, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium) }
            }
            row.answer?.let { answer ->
                BookButton(
                    answer.label,
                    { onAnswer(answer) },
                    enabled = answer.offered,
                    description = "${answer.label} ${row.label}" + answer.hint?.takeUnless { answer.offered }?.let { ": $it" }.orEmpty(),
                )
            }
        }
        row.answer?.takeUnless { it.offered }?.hint?.let {
            Text(it, Modifier.fillMaxWidth(), textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
        }
        if (unfolded) row.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

/**
 * What makes a row with more to it a button that folds it, a fingertip tall at least: pressed, it darkens; with the
 * keyboard's focus, it wears a ring.
 */
@Composable
private fun folding(unfolded: Boolean, onFold: () -> Unit): Modifier {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.small
    return Modifier
        .heightIn(min = Sizes.fingertip)
        .then(if (pressed) Modifier.background(Palette.band, shape) else Modifier)
        .then(if (focused) Modifier.border(BorderStroke(Sizes.ring, ButtonLook.Plain.ring(Palette)), shape) else Modifier)
        .clickable(presses, indication = null, role = Role.Button, onClick = onFold)
        .semantics { stateDescription = if (unfolded) SHOWN else HIDDEN }
}

/** Before a row's label while what more it has is folded away. */
internal const val FOLDED = "▸"

/** Before a row's label while what more it has is unfolded. */
internal const val UNFOLDED = "▾"

/** What a row with more to it says of that while it is unfolded. */
internal const val SHOWN = "Shown"

/** What a row with more to it says of that while it is folded away. */
internal const val HIDDEN = "Hidden"

/** What marks the picture before a row's label, for tests to find. */
internal const val ROW_ICON = "row icon"
