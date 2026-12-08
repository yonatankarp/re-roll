package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell

/**
 * What a feature or one of its variants asks once picked, by its `kind`: spells, as a [SpellChoice]. Picks changed after a rest
 * are not played, but the spells are still asked. Every other kind of choice, and spells chosen any other way, are told
 * and not asked.
 */
internal val FEATURE_CHOICE: Reads<SpellChoice> = kinded(
    mapOf("spells" to { spellChoice() }),
    setOf("subclass", "feat", "skills", "weaponMastery", "weapons", "tools", "spellAbility", "option", "variant"),
)

private fun Keys.spellChoice(): SpellChoice? {
    val id = required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val most = required("maxLevel", Values.whole(least = 0, most = 9))?.let(Spell.Level::of)
    val list = optional("list", Values.contentId)
    val ritual = optional("ritual", Values.trueOrFalse) == true
    notPlayed("swap")
    val asked = told
    notPlayed(
        "schools", "freeCast", "minLevel", "from", "listOf", "also", "grows", "late", "ifKnown", "sameSchoolAs",
        "cantrips", "upToSlots", "ability",
    )
    return if (id != null && count != null && most != null && told == asked) SpellChoice(id, count, most, list, ritual) else null
}
