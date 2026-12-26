package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.output.LibrarySource

/** The sections of the books [source] keeps. */
class ReadSectionService(private val source: LibrarySource) : ReadSection {
    override suspend fun read(book: String, file: String): SectionText =
        source.section(book, file)?.let(SectionText::Readable) ?: SectionText.Unreadable
}
