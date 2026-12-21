package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience

// The words that say where a text is, whole words in any letter case, in the order a tie goes: weather drowns out the
// place. The case is folded in the pattern itself so only ASCII letters fold.
private val KEYWORDS: List<Pair<Ambience, Regex>> = listOf(
    Ambience.Storm to "storms?|stormy|thunder\\w*|lightning|gales?|tempests?",
    Ambience.Rain to "rain\\w*|drizzl\\w*|downpour",
    Ambience.Sea to "seas?|ocean\\w*|waves?|ships?|deck|harbou?rs?|docks?|piers?|boats?|sail\\w*|shores?|coast\\w*|" +
        "beach\\w*|tides?|islands?|isles?|surf|bay",
    Ambience.Swamp to "swamps?|marsh\\w*|bogs?|fens?|mires?|bayous?|wetlands?|reeds|frogs?|quagmire",
    Ambience.Cave to "caves?|caverns?|cavernous|tunnels?|dungeons?|crypts?|tombs?|underground|mines?|grottos?|" +
        "catacombs?|cellars?|sewers?|vaults?|lairs?|underdark|quarry|rubble",
    Ambience.Temple to "temples?|shrines?|altars?|chapels?|church\\w*|cathedrals?|sanctum|sanctuary|monaster\\w*|" +
        "abbey|rituals?|dais|sarcophag\\w*|statues?|runes?|priests?|priestess\\w*|holy|unholy",
    Ambience.Town to "taverns?|inns?|towns?|villages?|markets?|marketplace|city|cities|streets?|crowds?|crowded|" +
        "alehouses?|festivals?|innkeeper|patrons?",
    Ambience.Campfire to "campfires?|camp|bonfire|hearth",
    Ambience.Wind to "forests?|woods?|woodland|roads?|trails?|paths?|hills?|moors?|fields?|winds?|windswept|plains?|" +
        "mountains?|cliffs?|meadows?|ridges?|valleys?|outdoors|wilderness|sky|desert|dunes?|sand",
    Ambience.Interior to "rooms?|chambers?|halls?|hallways?|corridors?|offices?|desks?|library|libraries|towers?|" +
        "fortress\\w*|keeps?|castles?|manors?|mansions?|houses?|lounges?|laborator\\w*|bedrooms?|stair\\w*|upstairs|" +
        "shops?|study|kitchens?|furniture|shelves|bookshelves|lift|elevators?|workshops?|parlou?rs?|cabins?|barracks|" +
        "throne",
).map { (ambience, words) -> ambience to wholeWords(words) }

// Walls, floors and doors say indoors only when nothing else in the text says where.
private val INDOORS = wholeWords("floors?|walls?|doors?|doorways?|ceilings?|tables?|windows?")

private fun wholeWords(words: String): Regex = Regex("(?i)\\b($words)\\b")

/**
 * The sound [text] suggests: the one whose words it names most often, the first listed on a tie; indoors if it names
 * none of them but a wall, floor, door or the like; else quiet.
 */
internal fun guessAmbience(text: String): Ambience {
    var best = Ambience.None
    var most = 0
    for ((ambience, words) in KEYWORDS) {
        val count = words.findAll(text).count()
        if (count > most) {
            best = ambience
            most = count
        }
    }
    return if (best == Ambience.None && INDOORS.containsMatchIn(text)) Ambience.Interior else best
}
