package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.dice.Dice

// The picks a character's species and origin feats ask as it is made, after its class's, and how a companion makes them.

/**
 * The next origin pick once [answered] are taken: the species' choices in the order it asks them, then those of its
 * background's feat, then those of each feat picked at the species' choices, each as many times as it counts, until one
 * offers nothing, which passes over what is left of it. None once every pick is answered. [answering] gives the
 * character with some of the origin's picks answered, its first level's other picks all taken.
 */
internal fun nextOriginPick(
    answered: List<CharacterBuild.Answer>,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): Walked.Ahead<OriginChoice, OriginPick>? {
    val origin = answering(emptyList())
    val species = walk(origin.species.choices, { it.count }, answered, 0, answering, CharacterBuild::offered)
    val taken = when (species) {
        is Walked.Ahead -> return species
        is Walked.Through -> species.taken
    }
    val picked = answered.take(taken).flatMap { answer ->
        when (answer) {
            is CharacterBuild.Answer.Feats -> answer.feats
            is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Spells,
            is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage,
            is CharacterBuild.Answer.SpellAbility, is CharacterBuild.Answer.WeaponMastery,
            is CharacterBuild.Answer.Abilities, is CharacterBuild.Answer.Invocation,
            -> emptyList()
        }
    }
    val featChoices = (listOfNotNull(origin.background.feat) + picked).flatMap { it.choices }
    return when (val feats = walk(featChoices, { it.count }, answered, taken, answering, CharacterBuild::offered)) {
        is Walked.Ahead -> feats
        is Walked.Through -> null
    }
}

/** Every origin pick, made as a companion makes them. */
internal fun originPicksByPolicy(
    dice: Dice,
    answering: (List<CharacterBuild.Answer>) -> CharacterBuild,
): List<CharacterBuild.Answer> {
    val answered = mutableListOf<CharacterBuild.Answer>()
    while (true) {
        val ahead = nextOriginPick(answered, answering) ?: return answered
        answered += originPolicyPick(ahead, dice).answer
    }
}

/**
 * A companion's origin pick: one of those it prefers, if any is on offer, else any, drawn alike. It prefers to cast its
 * species' spells with its highest of the abilities on offer, the first listed of equals.
 */
internal fun originPolicyPick(ahead: Walked.Ahead<OriginChoice, OriginPick>, dice: Dice): OriginPick {
    val preferred = when (val choice = ahead.choice) {
        is OriginChoice.SpellAbility -> {
            val best = choice.from.maxBy { ahead.character.abilities[it].value }
            ahead.picks.filter { it == OriginPick.SpellAbility(best) }
        }
        is OriginChoice.Skills, is OriginChoice.Lineage, is OriginChoice.Feat -> emptyList()
    }
    val pool = preferred.ifEmpty { ahead.picks }
    return pool[dice.below(pool.size)]
}
