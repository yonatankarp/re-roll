package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A letter laid over the dimmed book, for what the player did not start and cannot easily take back: its [title], what
 * it tells ([body]), then its [answers] on one row, the safe one on the leading side, each on its own line where they
 * do not fit side by side, so large text never crushes one. Its title names it to a screen reader. Esc, or the platform's back, puts
 * it away ([onDismiss]), as a press beside it does where [outsideDismisses]. [modifier] is laid on all of it, so the keys
 * pressed in it can be read there. The answer given the modifier the row is handed holds the keyboard's focus as the letter opens, so Return presses it.
 */
@Composable
fun Letter(
    title: String,
    onDismiss: () -> Unit,
    body: @Composable ColumnScope.() -> Unit,
    outsideDismisses: Boolean = true,
    modifier: Modifier = Modifier,
    answers: @Composable RowScope.(first: Modifier) -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // The letter's answers are laid out in the frame after it opens.
        withFrameNanos {}
        first.requestFocus()
    }
    Dialog(onDismiss, DialogProperties(dismissOnClickOutside = outsideDismisses)) {
        val scheme = Palette
        val shape = MaterialTheme.shapes.small
        Column(
            // Esc is read here as well as by the platform, which reads it only where a window's own keys reach.
            modifier.onKeyEvent { event ->
                val esc = event.type == KeyEventType.KeyDown && event.key == Key.Escape
                if (esc) onDismiss()
                esc
            }
                .widthIn(max = Sizes.letter)
                .shadow(Sizes.float, shape, ambientColor = scheme.shade, spotColor = scheme.shade)
                .background(Brush.verticalGradient(listOf(scheme.vellum, scheme.panel)), shape)
                .border(Sizes.line, scheme.edge, shape)
                .padding(Sizes.letterPad)
                .semantics { paneTitle = title },
            verticalArrangement = Arrangement.spacedBy(Sizes.apart),
        ) {
            Heading(title)
            body()
            FlowRow(
                Modifier.fillMaxWidth().padding(top = Sizes.apart),
                horizontalArrangement = ApartAtLeast,
                verticalArrangement = Arrangement.spacedBy(Sizes.apart),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) { answers(Modifier.focusRequester(first)) }
        }
    }
}

/**
 * The answers spread to the letter's two sides, never closer than [Sizes.apart]: the gap is what the row breaks on, so
 * answers that would come closer go on lines of their own.
 */
private object ApartAtLeast : Arrangement.Horizontal {
    override val spacing = Sizes.apart

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) =
        when (sizes.size) {
            1 -> with(Arrangement.Start) { arrange(totalSize, sizes, layoutDirection, outPositions) }
            else -> with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
        }
}

/** The key that puts a letter away, named on the keycap of its safe answer. */
const val ESC = "Esc"
