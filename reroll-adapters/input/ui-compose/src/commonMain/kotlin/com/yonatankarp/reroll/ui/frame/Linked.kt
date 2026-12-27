package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink

/**
 * A credit's [text] drawn with its web addresses and the licences it names as links, in [styles]: each address shown
 * as its site's name, unless the text says it is "available at" it, wording a licence asks for in so many words, which
 * is kept as written; each licence name opens the licence's text. The words are the credit's own; only the links are
 * added.
 */
internal fun linked(text: String, styles: TextLinkStyles): AnnotatedString {
    val addresses = ADDRESS.findAll(text).map { found ->
        val address = withoutClosingMarks(found.value)
        val at = found.range.first until found.range.first + address.length
        Link(at, if (text.startsWith(KEPT, at.first - KEPT.length)) address else siteOf(address), address)
    }.toList()
    val licences = LICENCES.flatMap { (name, licence) ->
        Regex(Regex.escape(name)).findAll(text).map { Link(it.range, name, licence) }
    }.filter { licence -> addresses.none { it.at.first <= licence.at.last && licence.at.first <= it.at.last } }
    return buildAnnotatedString {
        var from = 0
        (addresses + licences).sortedBy { it.at.first }.forEach { link ->
            append(text, from, link.at.first)
            withLink(LinkAnnotation.Url(link.target, styles)) { append(link.shown) }
            from = link.at.last + 1
        }
        append(text, from, text.length)
    }
}

/** A link at the characters [at] of a credit, shown as [shown] and opening [target]. */
private data class Link(val at: IntRange, val shown: String, val target: String)

/** An address as a credit writes it, up to the punctuation of the sentence it ends, which [withoutClosingMarks] drops. */
private val ADDRESS = Regex("""https?://\S+""")

/** The words before an address that ask for it to be shown as written. */
private const val KEPT = "available at "

/** The [address] without the sentence's marks after it: a full stop, comma or semicolon, or a bracket it did not open. */
private fun withoutClosingMarks(address: String): String {
    val bare = address.trimEnd('.', ',', ';', ':')
    return if (bare.endsWith(')') && bare.count { it == '(' } < bare.count { it == ')' }) bare.dropLast(1) else bare
}

/** The name of the site at an [address]: its host, without "www.". */
private fun siteOf(address: String): String = address.substringAfter("://").substringBefore('/').removePrefix("www.")

/**
 * The licences credits name without an address, each by the names they are written with, and the text of each at its
 * SPDX entry's canonical address.
 */
private val LICENCES = listOf(
    "Creative Commons Attribution 4.0" to "https://creativecommons.org/licenses/by/4.0/legalcode",
    "CC BY 4.0" to "https://creativecommons.org/licenses/by/4.0/legalcode",
    "CC BY 3.0" to "https://creativecommons.org/licenses/by/3.0/legalcode",
    "CC BY-SA 4.0" to "https://creativecommons.org/licenses/by-sa/4.0/legalcode",
    "CC0 1.0" to "https://creativecommons.org/publicdomain/zero/1.0/legalcode",
    "GPL-3.0-or-later" to "https://www.gnu.org/licenses/gpl-3.0-standalone.html",
)
