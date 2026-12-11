package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A letter laid over the dimmed book, for what the player did not start and cannot easily take back: its [title], what
 * it tells ([body]), then its [answers] on one row, the safe one on the leading side. Esc, or the platform's back, puts
 * it away ([onDismiss]), as a press beside it does where [outsideDismisses]. The answer given the modifier the row is
 * handed holds the keyboard's focus as the letter opens, so Return presses it.
 */
@Composable
fun Letter(
    title: String,
    onDismiss: () -> Unit,
    body: @Composable ColumnScope.() -> Unit,
    outsideDismisses: Boolean = true,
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
            Modifier.widthIn(max = Sizes.letter)
                .shadow(Sizes.float, shape, ambientColor = scheme.shade, spotColor = scheme.shade)
                .background(Brush.verticalGradient(listOf(scheme.vellum, scheme.panel)), shape)
                .border(Sizes.line, scheme.edge, shape)
                .padding(Sizes.letterPad),
            verticalArrangement = Arrangement.spacedBy(Sizes.apart),
        ) {
            Heading(title)
            body()
            Row(
                Modifier.fillMaxWidth().padding(top = Sizes.apart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) { answers(Modifier.focusRequester(first)) }
        }
    }
}

/** The key that puts a letter away, named on the keycap of its safe answer. */
const val ESC = "Esc"
