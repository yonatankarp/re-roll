package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A card or a token of the rule system "coins": an entry with a name, which names the entries it [links] to, and
 * which may say whether it is [shiny].
 */
internal class Card(
    override val id: ContentId,
    override val replaces: ContentId?,
    val name: String,
    links: List<ContentId>,
    val shiny: Boolean?,
) : ContentEntry {
    override val references: List<ContentId> = links.toList()
}
