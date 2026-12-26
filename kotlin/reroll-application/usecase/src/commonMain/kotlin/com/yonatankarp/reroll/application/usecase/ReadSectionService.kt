package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.READ_ALOUD_MARK
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.output.LibrarySource

/** The sections of the books [source] keeps. */
class ReadSectionService(private val source: LibrarySource) : ReadSection {
    override suspend fun read(book: String, file: String, anchor: String?): SectionText =
        source.section(book, file, anchor)?.let(SectionText::Readable) ?: SectionText.Unreadable

    override suspend fun readAloud(book: String, file: String, anchor: String?): List<String> =
        source.section(book, file, anchor)?.let(::readAloudIn).orEmpty()
}

// Each blockquote of [markdown] whose first line is the read-aloud mark, its lines without the quote's `>`, the mark's
// line left out.
private fun readAloudIn(markdown: String): List<String> {
    val quotes = mutableListOf<MutableList<String>>()
    var quoting = false
    for (line in markdown.split("\n").map(String::trimEnd)) {
        val quoted = line.startsWith(">")
        if (quoted && !quoting) quotes += mutableListOf<String>()
        if (quoted) quotes.last() += line
        quoting = quoted
    }
    return quotes.filter { it.first() == READ_ALOUD_MARK }
        .map { quote -> quote.drop(1).joinToString("\n") { it.removePrefix(">").removePrefix(" ") }.trim() }
}
