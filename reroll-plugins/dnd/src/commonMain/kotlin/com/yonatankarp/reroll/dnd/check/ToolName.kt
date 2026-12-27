package com.yonatankarp.reroll.dnd.check

/**
 * A tool's name as tools are told apart: in lower case, with no apostrophe and no words in brackets after it, so the
 * same tool printed by two books is one tool, and "Gaming Set (Dice)" is a "Gaming Set".
 */
fun toolKey(name: String): String = name.lowercase().replace(QUOTES, "").replace(BRACKETED, "").trim()

private val QUOTES = Regex("[’']")
private val BRACKETED = Regex("""\s*\(.*\)\s*$""")
