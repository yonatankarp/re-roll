package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.Rulings
import com.yonatankarp.reroll.application.port.output.RulingsSource

/** The rulings held by [source]. */
class RulingsService(private val source: RulingsSource) : Rulings {
    override fun on(book: String, section: String): List<RulingRef> = source.rulingMaps().flatMap { it["$book/$section"].orEmpty() }

    override suspend fun read(ref: RulingRef): RulingText =
        source.section(ref.book, ref.file)?.let { headingPart(it, ref.heading) }?.let(RulingText::Readable) ?: RulingText.Unreadable
}

/** [markdown] from [heading] to the next heading at its level or higher, or null where it has no such heading. */
internal fun headingPart(markdown: String, heading: String): String? {
    val lines = markdown.lines()
    val start = lines.indexOfFirst { level(it) > 0 && words(it) == words(heading) }
    if (start < 0) return null
    val top = level(lines[start])
    val after = lines.drop(start + 1).takeWhile { level(it) !in 1..top }
    return (listOf(lines[start]) + after).joinToString("\n").trimEnd()
}

private fun level(line: String): Int {
    val marks = line.takeWhile { it == '#' }.length
    return if (marks in 1..6 && line.getOrNull(marks)?.isWhitespace() == true) marks else 0
}

private fun words(heading: String): String = heading.trimStart('#').trim().trimEnd('#').filterNot { it in "*_`" }.trim()
