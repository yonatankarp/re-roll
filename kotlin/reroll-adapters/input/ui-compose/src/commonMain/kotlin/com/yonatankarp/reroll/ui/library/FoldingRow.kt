package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * A row of the library over a hairline, pressed as a whole: a [glyph] before its [title], the [words] under it in
 * [wordsColour], and a chevron after it, down where it is [unfolded], onward where it is not, none where it neither
 * folds nor leads on ([unfolded] null and not [leads]); the band of a selected row where [chosen]. It is read out as
 * [description], and as open or closed where it folds.
 */
@Composable
internal fun FoldingRow(
    title: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    words: String? = null,
    wordsColour: Color = Palette.muted,
    glyph: Glyph? = null,
    unfolded: Boolean? = null,
    leads: Boolean = false,
    chosen: Boolean = false,
    description: String = listOfNotNull(title.text, words).joinToString(", "),
) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .focusRing(focused, ROW, Palette.focus)
                .background(if (chosen) Palette.band else Color.Transparent)
                .clickable(presses, indication = null, role = Role.Button, onClick = onClick)
                .heightIn(min = Sizes.fingertip)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    unfolded?.let { stateDescription = if (it) OPEN else CLOSED }
                    if (chosen) selected = true
                }
                .padding(horizontal = Sizes.apart, vertical = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            glyph?.let { Icon(it.vector, null, Modifier.size(Sizes.icon), tint = Palette.accent) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                words?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = wordsColour) }
            }
            val chevron = when (unfolded) {
                true -> Glyph.Unfold
                false -> Glyph.Onward
                null -> Glyph.Onward.takeIf { leads }
            }
            chevron?.let { Icon(it.vector, null, Modifier.size(Sizes.icon), tint = Palette.label) }
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

private val ROW = RoundedCornerShape(Sizes.near / 2)

/** How a folding row is read out, open or closed. */
internal const val OPEN = "Open"
internal const val CLOSED = "Closed"
