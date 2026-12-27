package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.dice.Dice

// Making a companion: the same steps a character is made by, each answered as a companion answers it.

/**
 * The companion [member] sets out as, made in this order: a class drawn among those not in [taken], or among them all
 * once every class is taken; a species and a background, each drawn among all; the standard array placed by the
 * class's priority, and the background's increase, +2 to the one of its abilities the class wants most and +1 to the
 * next; then each pick the class's first level asks, then each its species and origin feats ask, as a companion makes
 * it. Placing each of the five highest scores and taking the increase are each a draw among the one place the class
 * prefers. It sets out with its starting gear and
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
    repeat(ScoreMethod.STANDARD_ARRAY.size - 1) { dice.below(1) }
    val scores = recommendedScores(characterClass)
    dice.below(1)
    val increase = recommendedIncrease(characterClass, background)
    fun answering(answered: List<CharacterBuild.Answer>) =
        built(scores, species, background, increase, characterClass, answered)
    val classPicks = picksByPolicy(characterClass, Level.of(1), dice, ::answering)
    val build = answering(classPicks + originPicksByPolicy(dice) { answering(classPicks + it) })
    val kit = startingKit(characterClass, background, build.abilities)
    return member.copy(build = build, hp = build.maxHp, inventory = Actor.Inventory(kit, emptyList()))
}
