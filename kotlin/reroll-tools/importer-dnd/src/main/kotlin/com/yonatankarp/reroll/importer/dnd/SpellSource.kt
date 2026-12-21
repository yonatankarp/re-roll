package com.yonatankarp.reroll.importer.dnd

/**
 * One spell cut from a book's spell text: its [name], [slug], its [text] (the name and its lines), and either its
 * [facts] or the [problem] that kept them from being read.
 */
data class SpellSource(val name: String, val slug: String, val text: String, val facts: SpellFacts?, val problem: String?)
