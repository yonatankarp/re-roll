package com.yonatankarp.reroll.ui.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Cartouche
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Shield
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * A section of a sheet under its heading, its rows drawn by its layout: cartouches, three to a row, each its label, its
 * value large and its note; shields, all side by side, each the same; marks, each a dot filled for a marked row, read out as the section's mark, then its value, label
 * and note; or a list, each row's label beside its value and its answer, the rows with more to open after the rest.
 * A row's answer is given by [onAnswer].
 */
@Composable
internal fun SheetSection(section: Sheet.Section, onAnswer: (Sheet.Answer) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Subheading(section.title)
        when (section.layout) {
            Sheet.Section.Layout.Boxes -> FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Sizes.near),
                verticalArrangement = Arrangement.spacedBy(Sizes.near),
                maxItemsInEachRow = IN_A_ROW,
            ) {
                section.rows.forEach { Cartouche(it.label, it.value, it.note, Modifier.weight(1f)) }
            }
            Sheet.Section.Layout.Shields -> Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                section.rows.forEach { Shield(it.label, it.value, it.note, Modifier.weight(1f)) }
            }
            Sheet.Section.Layout.Marks -> section.rows.forEach { Marked(it, section.mark) }
            // Stable, so each part keeps the system's order; a barred row keeps the place its numbers would give it.
            Sheet.Section.Layout.List -> section.rows.sortedBy { it.detail != null || it.barred != null }.forEach { ListedRow(it, onAnswer) }
        }
    }
}

/** A marked row: a dot, filled and read out as [mark] when [row] is marked, then its value, label and note. */
@Composable
private fun Marked(row: Sheet.Row, mark: String?) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (row.marked) MARKED else UNMARKED,
            Modifier.clearAndSetSemantics { if (row.marked && mark != null) contentDescription = mark },
            color = Palette.accent,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(row.value, Modifier.widthIn(min = Sizes.number), style = MaterialTheme.typography.bodyLarge)
        Text(row.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        row.note?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}

/** How many cartouches stand side by side, each as wide as the others in its row, so a long label like Proficiency keeps whole on a folio. */
private const val IN_A_ROW = 3

/** The dot of a marked row. */
internal const val MARKED = "●"

/** The dot of a row not marked. */
internal const val UNMARKED = "○"
