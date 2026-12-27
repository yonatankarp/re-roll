package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/** An entry as the tests' rule system has them: a monster or an item, what it replaces and what it refers to. */
internal data class Entry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val references: List<ContentId>,
) : ContentEntry

internal fun content(text: String) = requireNotNull(ContentId.parse(text)) { "Not a content id: $text" }

internal fun entry(id: String, replaces: String? = null, refersTo: List<String> = emptyList()) =
    Entry(content(id), replaces?.let(::content), refersTo.map(::content))
