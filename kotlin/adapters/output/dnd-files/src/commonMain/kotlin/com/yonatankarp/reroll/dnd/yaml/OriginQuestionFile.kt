package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.OriginChoice

/**
 * What a species or a feat asks as a character is made, by its `kind`: skills to be proficient in, one of the options
 * it names, one of the origin feats, or the ability its spells are cast with. Each has an `id`, checked and not kept.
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
    required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val from = required("from", Values.list(Values.oneOf(Words.skills), atLeastOne = true))
    notPlayed("expertise", "swap", "bonus")
    notPlayedWhenTrue("orExpertise")
    return if (count != null && from != null && allPlayed) OriginQuestion.Asked(OriginChoice.Skills(count, from)) else null
}

private fun Keys.option(): OriginQuestion? {
    required("id", Values.text)
    val count = required("count", Values.whole(least = 1))
    val from = required("from", Values.list(Values.contentId, atLeastOne = true))
    notPlayed("swap")
    if (count != null && count != 1) notPlayed("count")
    return if (from != null && allPlayed) OriginQuestion.Lineage(from) else null
}

private fun Keys.feat(): OriginQuestion? {
    required("id", Values.text)
    val origin = required("category", Values.oneOf(mapOf("origin" to Unit), setOf("general", "fightingStyle", "epicBoon", "darkGift")))
    return OriginQuestion.OriginFeat.takeIf { origin != null }
}

private fun Keys.spellAbility(): OriginQuestion? {
    required("id", Values.text)
    val from = required("from", Values.list(Values.oneOf(Words.abilities), atLeastOne = true))
    return from?.let { OriginQuestion.Asked(OriginChoice.SpellAbility(it)) }
}
