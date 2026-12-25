package com.yonatankarp.reroll.ui.creation

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.KeyHint
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The pick chosen, opened under its row of tiles across the grid, a sheet of vellum tied to the tile above it, in
 * [column] of [columns], by a rule along its top, unfolding as it opens: the line under the pick and what more there
 * is to it, the more folded to a few lines until More unfolds it where it runs past them, then the keys that walk the grid, on a keyboard's width, and the step's
 * way on ([next]), pressed by [onNext].
 */
@Composable
internal fun DetailsInsert(choice: Creation.Choice, column: Int, columns: Int, width: WidthClass, next: Creation.Next?, onNext: () -> Unit) {
    var more by rememberSaveable(choice.option.value) { mutableStateOf(false) }
    var overflows by remember(choice) { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.medium
    val unfolds = if (LocalStill.current) Modifier else Modifier.animateContentSize(tween(UNFOLD_MILLIS))
    Column(Modifier.fillMaxWidth().then(unfolds)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            repeat(column) { Spacer(Modifier.weight(1f)) }
            Spacer(Modifier.weight(1f).height(Sizes.tie).background(Palette.edge))
            repeat(columns - column - 1) { Spacer(Modifier.weight(1f)) }
        }
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Palette.vellum, Palette.panel)), shape)
                .border(Sizes.line, Palette.cardEdge, shape)
                .padding(Sizes.margin),
            verticalArrangement = Arrangement.spacedBy(Sizes.near),
        ) {
            choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            choice.detail?.let { detail ->
                Text(
                    detail, maxLines = if (more) Int.MAX_VALUE else FOLDED_LINES, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium, onTextLayout = { if (!more) overflows = it.hasVisualOverflow },
                )
                // More only where there is more than the folded lines show.
                if (more || overflows) BookButton(
                    if (more) LESS else MORE, { more = !more },
                    Modifier.semantics { stateDescription = if (more) SHOWN else HIDDEN },
                    look = ButtonLook.Quiet, description = "$MORE of ${choice.label}",
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                if (width != WidthClass.Phone) KeyHint(GRID_KEYS, CHOOSE, GRID_SAID, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                next?.let { BookButton(it.label, onNext, look = ButtonLook.Primary) }
            }
        }
    }
}

/** The arrows that walk a grid of tiles. */
internal val GRID_KEYS = listOf(Glyph.ArrowLeft, Glyph.ArrowUp, Glyph.ArrowDown, Glyph.ArrowRight)

/** What Return does to the tile with the focus, and how the keys of a grid are read out. */
internal const val CHOOSE = "choose"
internal const val GRID_SAID = "Arrow keys move between the picks; Return chooses; each numbered pick's key chooses it directly"

/** How long the details take to unfold. */
private const val UNFOLD_MILLIS = 180

/** How many lines of a pick's details show until More unfolds them. */
private const val FOLDED_LINES = 6

/** The button that unfolds the rest of a pick's details, and folds them again. */
internal const val MORE = "More"
internal const val LESS = "Less"
