package com.yonatankarp.reroll.headless

/**
 * [text] as the earlier game recorded it, without the Armor Class and DCs this game keeps behind the DM's screen
 * (#416 slice 6): " against AC 15" and " against DC 12" after a roll, "(Stealth, DC 15)" after a check's name, and
 * "a DC 10" before a check in its small print. Nothing else in it changes, so every other word and number is still
 * compared.
 */
internal fun behindTheScreen(text: String): String = text
    .replace(Regex(" against (?:AC|DC) \\d+"), "")
    .replace(Regex("\\(([A-Za-z][A-Za-z ]*), DC \\d+\\)"), "($1)")
    .replace(Regex("\\ba DC \\d+ "), "a ")
