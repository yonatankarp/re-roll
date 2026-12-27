package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.Passive

/** What a question asks, as words, its id and the ids of what it offers, the same for one read and one the rules are tested with. */
fun seen(question: OriginQuestion): Any = when (question) {
    is OriginQuestion.Asked -> seen(question.choice)
    is OriginQuestion.Lineage -> Triple("lineage", question.id, question.options.map { it.toString() })
    is OriginQuestion.OriginFeat -> "origin feat" to question.id
}

/** What a choice the rules are tested with asks, as [seen] words a question read. */
fun seen(choice: OriginChoice): Any = when (choice) {
    is OriginChoice.Skills -> listOf("skills", choice.id, choice.count, choice.from)
    is OriginChoice.SpellAbility -> Triple("spell ability", choice.id, choice.from)
    is OriginChoice.Lineage -> Triple("lineage", choice.id, choice.lineages.map { it.id.toString() })
    is OriginChoice.Feat -> "origin feat" to choice.id
}

/** What a species the rules are tested with does all the time: its traits' passives, each seen. */
fun traitPassives(species: Species): List<Any> = species.traits.flatMap { it.passives }.map(::seen)

/** What the traits of the species read under [id] do all the time, each trait read from the shipped features. */
fun shippedTraitPassives(id: String): List<Any> =
    shipped<SpeciesEntry>(id).traits.flatMap { shipped<FeatureEntry>(it.toString()).passives }.map(::seen)

/** The passives of the shipped feature named [id], each seen, those always knowing a spell left to the spells it gives. */
fun shippedPassives(id: String): List<Any> = shipped<FeatureEntry>(id).passives.map(::seen)

/** The passives a feature the rules are tested with has, each seen, those always knowing spells left out. */
fun playedWithoutSpells(passives: List<Passive>): List<Any> = passives.filterNot { it is Passive.PreparedSpells }.map(::seen)
