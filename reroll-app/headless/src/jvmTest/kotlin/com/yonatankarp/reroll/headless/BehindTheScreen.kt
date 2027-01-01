package com.yonatankarp.reroll.headless

/**
 * [text] as the earlier game recorded it, without the Armor Class and DCs this game keeps behind the DM's screen
 * (#416 slice 6): " against AC 15" and " against DC 12" after a roll, and "a DC N " in the small print, as in the
 * Stabilize check's "a DC 10 " and the Study text's "On a DC 15 success". Nothing else in it changes, so every other
 * word and number is still compared. Today only the log's AC and DC wording moves a pin: the small print first carries
 * a DC at steps where the details are already pinned for other reasons.
 */
internal fun behindTheScreen(text: String): String = text
    .replace(Regex(" against (?:AC|DC) \\d+"), "")
    .replace(Regex("\\ba DC \\d+ "), "a ")
