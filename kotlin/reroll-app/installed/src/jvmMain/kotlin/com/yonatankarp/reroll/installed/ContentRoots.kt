package com.yonatankarp.reroll.installed

/** Where the player's own plugins are, beside the plugins the game ships; a storage without it holds none. */
const val BOOKS = "books"

/** The roots the game reads its content from when none are written: the plugins it ships, then the player's books. */
val CONTENT_ROOTS = listOf(DND_PLUGINS, BOOKS)

/**
 * The roots content is read from: those [written], separated by commas and in that order, in place of [CONTENT_ROOTS],
 * or [CONTENT_ROOTS] when none are written. A root that is no folder holds no plugin.
 */
fun contentRoots(written: String?): List<String> = written?.split(",") ?: CONTENT_ROOTS
