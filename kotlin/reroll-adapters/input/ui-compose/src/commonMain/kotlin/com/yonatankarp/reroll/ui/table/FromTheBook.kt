package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.library.PageText
import com.yonatankarp.reroll.ui.library.pageOf
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Keycap
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** The quiet button under the scene's lines that opens what its books mark to be read aloud, drawn only where they mark any. */
@Composable
internal fun FromTheBookButton(pieces: List<String>, onOpen: () -> Unit) {
    if (pieces.isEmpty()) return
    BookButton(FROM_THE_BOOK, onOpen, look = ButtonLook.Quiet, glyph = Glyph.Page)
}

/**
 * What the scene's books mark to be read aloud, in a drawer: each box set as the book sets its boxed text, on a slip of
 * vellum with a gold rule down its leading side, under the scene's [title] where it is the only one and else under its
 * number. It takes the keyboard as it opens; on a desktop, Esc, named beside the title, puts it away as Close does
 * ([onClose]).
 */
@Composable
internal fun FromTheBookDrawer(pieces: List<String>, title: String?, width: WidthClass, onClose: () -> Unit) {
    // It takes the keyboard as it opens, so Esc puts it away at once and a screen reader starts in it.
    Drawer(FROM_THE_BOOK, width, onClose = onClose, modifier = Modifier.holdsTheKeyboard(Unit), head = { EscCloses() }) {
        pieces.forEachIndexed { at, piece ->
            val label = if (pieces.size == 1) title else "${at + 1}"
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                label?.let { Text(it, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall) }
                ReadAloud(piece)
            }
        }
    }
}

/** A box of read-aloud text, as the book sets it apart from the DM's: vellum, a gold rule down its leading side. */
@Composable
internal fun ReadAloud(piece: String, modifier: Modifier = Modifier) {
    val rule = Palette.edge
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = Palette.vellum) {
        PageText(
            pageOf(piece, heading = ""),
            Modifier.drawBehind {
                // Inset by half its stroke, so the whole rule shows on the side the words start from.
                val stroke = Sizes.rule.toPx() * 2
                val x = if (layoutDirection == LayoutDirection.Ltr) stroke / 2 else size.width - stroke / 2
                drawLine(rule, Offset(x, 0f), Offset(x, size.height), stroke)
            }
                .padding(start = Sizes.margin + Sizes.near, top = Sizes.apart, end = Sizes.apart, bottom = Sizes.apart),
        )
    }
}

/** Esc named beside the drawer's title, where keys are named; a screen reader has the drawer's Close. */
@Composable
private fun EscCloses() {
    val names = LocalKeyNames.current ?: return
    Row(Modifier.padding(top = Sizes.apart).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        Keycap(name = names.escape)
        Text(CLOSES, color = Palette.muted, style = MaterialTheme.typography.bodyMedium)
    }
}

/** What the button and its drawer are called. */
internal const val FROM_THE_BOOK = "From the book"

/** The words after Esc in the drawer's head. */
internal const val CLOSES = "closes"
