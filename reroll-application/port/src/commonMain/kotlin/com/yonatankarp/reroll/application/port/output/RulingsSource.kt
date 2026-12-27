package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.library.RulingRef

/** Where installed books keep their rulings. */
interface RulingsSource {
    /** Each installed book's rulings by the `<book>/<file>` they rule on, in book order. */
    fun rulingMaps(): List<Map<String, List<RulingRef>>>

    /** The Markdown of [file] in [book], or null where it cannot be read. */
    suspend fun section(book: String, file: String): String?
}
