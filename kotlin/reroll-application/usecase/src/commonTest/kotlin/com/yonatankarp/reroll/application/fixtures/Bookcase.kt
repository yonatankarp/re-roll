package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.application.port.output.LibrarySource

/**
 * A library keeping [books] in this order, and the text of each section by `<book>/<file>` in [sections], a part of
 * a file by `<book>/<file>#<anchor>`.
 */
internal class Bookcase(
    private val books: List<ShelvedBook> = emptyList(),
    private val sections: Map<String, String> = emptyMap(),
) : LibrarySource {
    override fun books(): List<ShelvedBook> = books

    override suspend fun section(book: String, file: String, anchor: String?): String? =
        sections["$book/$file" + anchor?.let { "#$it" }.orEmpty()]
}
