package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.library.LibraryKind
import com.yonatankarp.reroll.importer.page.JsRegex

private val armorClass = JsRegex("""\b(Armor Class|AC)\s*\d+""")
private val hitPoints = JsRegex("""\b(Hit Points|HP)\s*\d+""")
private val castingTime = JsRegex("""\bCasting Time\b""")
private val duration = JsRegex("""\bDuration\b""")
private val itemLine = JsRegex(
    """^\W*(Wondrous Item|Weapon|Armor|Potion|Ring|Rod|Staff|Wand|Scroll)\b[^\n]{0,80}\b(Common|Uncommon|Rare|Very Rare|Legendary|Artifact)\b""",
    "im",
)

/**
 * A section's kind from fifth edition's stat block wording: a monster where it gives an armour class and hit points,
 * a spell where it gives a casting time and a duration, a magic item where a line in its first 600 characters names an
 * item's type and then its rarity; null where it reads as none.
 */
fun libraryKindOf(body: String): LibraryKind? = when {
    armorClass.regex.containsMatchIn(body) && hitPoints.regex.containsMatchIn(body) -> LibraryKind.Monster
    castingTime.regex.containsMatchIn(body) && duration.regex.containsMatchIn(body) -> LibraryKind.Spell
    itemLine.regex.containsMatchIn(body.take(600)) -> LibraryKind.Item
    else -> null
}
