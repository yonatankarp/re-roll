package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val UNPLAYED_KINDS = setOf("subclass", "skills", "weaponMastery", "weapons", "tools", "spellAbility", "option", "variant")

/**
 * What a feature asks once taken, by its `kind`: spells, as a [SpellChoice]. Picks changed after a rest are not played,
 * but the spells are still asked, and they are cast with the character's spellcasting ability, whichever the choice names. Every other kind of choice, and spells chosen any other way, are told and not asked.
 */
internal val FEATURE_CHOICE: Reads<SpellChoice> = kinded(mapOf("spells" to { spellChoice() }), UNPLAYED_KINDS + "feat")

/**
 * What one of a feature's variants asks once picked, by its `kind`: spells, as a feature's are, or a Fighting Style feat.
 * A feat of any other category, and every other kind of choice, are told and not asked.
 */
internal val VARIANT_CHOICE: Reads<VariantChoice> = kinded(
    mapOf("spells" to { spellChoice() }, "feat" to { fightingStyle() }),
    UNPLAYED_KINDS,
)

private val FEAT_CATEGORY = mapOf("fightingStyle" to Unit)

private fun Keys.fightingStyle(): VariantChoice.FightingStyle? {
    val id = required("id", Values.text)
    val category = required("category", Values.oneOf(FEAT_CATEGORY, setOf("origin", "general", "epicBoon", "darkGift")))
    return if (id != null && category != null) VariantChoice.FightingStyle(id) else null
}

private fun Keys.spellChoice(): SpellChoice? {
    val id = required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val most = required("maxLevel", Values.whole(least = 0, most = 9))?.let(Spell.Level::of)
    val list = optional("list", Values.contentId)
    val ritual = optional("ritual", Values.trueOrFalse) == true
    // shortcut: the spells are cast with the character's one spellcasting ability, whatever ability the choice names;
    // the content shipped names only the asking class's own. Keep the ability on the pick once a spell's ability can differ.
    optional("ability", Values.oneOf(Words.abilities))
    notPlayed("swap")
    val asked = told
    notPlayed(
        "schools", "freeCast", "minLevel", "from", "listOf", "also", "grows", "late", "ifKnown", "sameSchoolAs",
        "cantrips", "upToSlots",
    )
    return if (id != null && count != null && most != null && told == asked) SpellChoice(id, count, most, list, ritual) else null
}
