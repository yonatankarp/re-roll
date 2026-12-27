package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ImportSource

/**
 * One spell cut from a book's spell text: its [name], [slug], its [text] (the name and its lines), and either its
 * [facts] or the [problem] that kept them from being read.
 */
data class SpellSource(
    override val name: String,
    override val slug: String,
    override val text: String,
    val facts: SpellFacts?,
    override val problem: String?,
) : ImportSource
