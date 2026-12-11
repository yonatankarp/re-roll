package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a species or a feat asks as a character is made, by its `kind`: skills to be proficient in, one of the options
 * it names, one of the origin feats, or the ability its spells are cast with, each under its `id`.
 * Expertise, picks changed after a rest, a bonus to checks with the skills picked, more than one option, a feat of
 * another category, and every other kind of choice are not played yet; such a question is told and not asked.
 */
internal val ORIGIN_QUESTION: Reads<OriginQuestion> = kinded(
    mapOf(
        "skills" to { skills() },
        "option" to { option() },
        "feat" to { feat() },
        "spellAbility" to { spellAbility() },
    ),
    KnownKinds.choices,
)

private fun Keys.skills(): OriginQuestion? {
    val id = required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val from = required("from", Values.list(Values.oneOf(Words.skills), atLeastOne = true))
    notPlayed("expertise", "swap", "bonus")
    notPlayedWhenTrue("orExpertise")
    return if (id != null && count != null && from != null && allPlayed) OriginQuestion.Asked(OriginChoice.Skills(id, count, from)) else null
}

private fun Keys.option(): OriginQuestion? {
    val id = required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val from = required("from", Values.list(Values.contentId, atLeastOne = true))
    notPlayed("swap")
    if (count != null && count != 1) notPlayed("count")
    return if (id != null && from != null && allPlayed) OriginQuestion.Lineage(id, from) else null
}

private fun Keys.feat(): OriginQuestion? {
    val id = required("id", Values.text)
    val origin = required("category", Values.oneOf(mapOf("origin" to Unit), setOf("general", "fightingStyle", "epicBoon", "darkGift")))
    return if (id != null && origin != null) OriginQuestion.OriginFeat(id) else null
}

private fun Keys.spellAbility(): OriginQuestion? {
    val id = required("id", Values.text)
    val from = required("from", Values.list(Values.oneOf(Words.abilities), atLeastOne = true))
    return if (id != null && from != null) OriginQuestion.Asked(OriginChoice.SpellAbility(id, from)) else null
}
