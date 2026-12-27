package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.withoutReadAloudMarks
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The rulings on the section shown, from the player's other books, closed until asked for, each under its heading and
 * book and read by [read] the first time it is opened.
 */
@Composable
fun RulingsDrawer(refs: List<RulingRef>, read: suspend (RulingRef) -> RulingText, modifier: Modifier = Modifier) {
    if (refs.isEmpty()) return
    var open by remember(refs) { mutableStateOf(false) }
    val texts = remember(refs) { mutableStateMapOf<RulingRef, RulingText>() }
    Column(modifier.fillMaxWidth()) {
        val title = "$RULINGS (${refs.size})"
        FoldingRow(AnnotatedString(title), { open = !open }, words = ELSEWHERE, glyph = Glyph.Page, unfolded = open, description = title)
        if (open) refs.forEach { Ruling(it, texts[it], read) { text -> texts[it] = text } }
    }
}

@Composable
private fun Ruling(ref: RulingRef, text: RulingText?, read: suspend (RulingRef) -> RulingText, keep: (RulingText) -> Unit) {
    var open by remember(ref) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(start = Sizes.margin)) {
        FoldingRow(AnnotatedString(ref.heading), { open = !open }, words = ref.book, unfolded = open, description = ref.heading)
        if (!open) return@Column
        if (text == null) LaunchedEffect(ref) { keep(read(ref)) }
        when (text) {
            is RulingText.Readable -> BookText(text.markdown)
            RulingText.Unreadable -> Text(UNREADABLE, style = MaterialTheme.typography.bodyMedium)
            null -> Unit
        }
    }
}

/** A book's Markdown as its paragraphs and headings, without the library's read-aloud marks. */
@Composable
private fun BookText(markdown: String) {
    withoutReadAloudMarks(markdown).replace(HEADING_LINE) { "\n${it.value}\n" }.split(BLANK).map { it.trim() }.filter { it.isNotEmpty() }.forEach { block ->
        val heading = block.startsWith("#")
        Text(
            (if (heading) block.trimStart('#').trim() else block).withoutEmphasis(),
            Modifier.fillMaxWidth().padding(bottom = Sizes.near),
            style = if (heading) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        )
    }
}

private val BLANK = Regex("""\n\s*\n""")
private val HEADING_LINE = Regex("(?m)^#{1,6} .*$")

// A mark is emphasis only in a pair hugging its words, and an underscore only outside them.
private val STARRED = Regex("""(\*{1,3}|`)(?=\S)(.+?)(?<=\S)\1""")
private val UNDERSCORED = Regex("""(?<![\p{L}\p{N}])(_{1,3})(?=\S)(.+?)(?<=\S)\1(?![\p{L}\p{N}])""")

private fun String.withoutEmphasis(): String = replace(STARRED, "$2").replace(UNDERSCORED, "$2")

/** What the drawer is called, and the words under it. */
internal const val RULINGS = "Rulings on this section"
internal const val ELSEWHERE = "From your other books"

internal const val UNREADABLE = "This ruling's book can't be read."
