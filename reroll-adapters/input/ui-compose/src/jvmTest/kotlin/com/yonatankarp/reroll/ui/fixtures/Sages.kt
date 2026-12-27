package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.Rulings

/**
 * The sages: the [rulings] on each section, by `<book>/<file>`, and what each ruling says ([texts]), any other
 * unreadable; reading one of the [torn] throws.
 */
class Sages(
    private val rulings: Map<String, List<RulingRef>> = mapOf("$SRD/${PRONE.file}" to listOf(ON_PRONE)),
    private val texts: Map<RulingRef, String> = mapOf(ON_PRONE to "### Crawling while Prone\n\nThis made-up ruling says a crawl costs double."),
    private val torn: Set<RulingRef> = emptySet(),
) : Rulings {
    override fun on(book: String, section: String): List<RulingRef> = rulings["$book/$section"].orEmpty()

    override suspend fun read(ref: RulingRef): RulingText = if (ref in torn) error("The ruling tore") else texts[ref]?.let(RulingText::Readable) ?: RulingText.Unreadable
}
