package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

// Making a companion: the same steps a character is made by, each answered as a companion answers it.

/** The standard array, highest first. */
private val STANDARD_ARRAY = listOf(15, 14, 13, 12, 10, 8)

/**
 * The companion [member] sets out as, made in this order: a class drawn among those not in [taken], or among them all
 * once every class is taken; a species and a background, each drawn among all; the standard array placed by the
 * class's priority, and the background's increase, +2 to the one of its abilities the class wants most and +1 to the
 * next; then each pick the class's first level asks, then each its species and origin feats ask, as a companion makes
 * it. Placing each of the five highest scores
 * and taking the increase are each a draw among the one place the class prefers. It sets out with its starting gear and
 * tools, at its maximum Hit Points.
 */
internal fun Rulebook.companion(member: Actor, taken: Set<CharacterClass.Id>, dice: Dice): Actor {
    val fresh = classes.filter { it.id !in taken }
    val pool = fresh.ifEmpty { classes }
    check(pool.isNotEmpty()) { "There is no class to make a companion of" }
    val characterClass = pool[dice.below(pool.size)]
    check(species.isNotEmpty() && backgrounds.isNotEmpty()) { "There is no species or background to make a companion" }
    val species = species[dice.below(species.size)]
    val background = backgrounds[dice.below(backgrounds.size)]
    repeat(STANDARD_ARRAY.size - 1) { dice.below(1) }
    val scores = characterClass.priority.zip(STANDARD_ARRAY).toMap()
    val (best, next) = characterClass.priority.filter { it in background.abilities }
    dice.below(1)
    val increase = mapOf(best to 2, next to 1)
    val level = Level.of(1)
    fun answering(answered: List<CharacterBuild.Answer>): CharacterBuild {
        val entry = CharacterBuild.LevelEntry(characterClass, answered)
        return when (val result = CharacterBuild.of(scores.toAbilityScores(), species, background, increase, listOf(entry))) {
            is CharacterBuild.Result.Built -> result.build
            is CharacterBuild.Result.Refused -> error("${characterClass.id} can't make a companion: ${result.findings}")
        }
    }
    val classPicks = picksByPolicy(characterClass, level, dice, ::answering)
    val build = answering(classPicks + originPicksByPolicy(dice) { answering(classPicks + it) })
    val gear = startingGear(characterClass, build.abilities) + startingTools(characterClass, background)
    return member.copy(build = build, hp = build.maxHp, inventory = Actor.Inventory(gear, emptyList()))
}

private fun Map<Ability, Int>.toAbilityScores(): AbilityScores {
    fun score(ability: Ability) = Ability.Score.of(getValue(ability))
    return AbilityScores(
        strength = score(Ability.Strength),
        dexterity = score(Ability.Dexterity),
        constitution = score(Ability.Constitution),
        intelligence = score(Ability.Intelligence),
        wisdom = score(Ability.Wisdom),
        charisma = score(Ability.Charisma),
    )
}
