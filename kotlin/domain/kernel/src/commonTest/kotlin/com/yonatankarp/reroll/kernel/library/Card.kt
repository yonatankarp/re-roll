package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/** An entry as the oracle's rule system has them: a [name] of its own, and links, which are its references. */
internal data class Card(
    override val id: ContentId,
    val name: String,
    override val replaces: ContentId?,
    override val references: List<ContentId>,
) : ContentEntry

internal fun content(text: String) = requireNotNull(ContentId.parse(text)) { "Not a content id: $text" }

internal fun card(id: String, name: String, replaces: String? = null, links: List<String> = emptyList()) =
    Card(content(id), name, replaces?.let(::content), links.map(::content))
