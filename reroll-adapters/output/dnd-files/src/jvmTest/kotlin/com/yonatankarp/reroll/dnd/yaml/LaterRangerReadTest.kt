package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the shipped Ranger's later features, and the saves a Rogue and a Monk learn, are read to; and extra damage dealt
// to the wounded written otherwise, told.

private val HUNTERS_MARK = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/hunter-s-mark")))

private fun passivesAndTold(read: FeatureEntry) = read.passives.map(::seen) to read.notPlayed.map { it.at }

private fun aWoundedFoeBonus(rest: String) = aFeatureWithPassives("{ kind: extraDamage, dice: 1d8, when: targetHurt, $rest }")

class LaterRangerReadTest {
    @Test
    fun `colossus slayer is the option of hunter's prey that deals a d8 to the wounded, and horde breaker one that does nothing`() {
        // Given
        val expected = mapOf("colossus-slayer" to listOf(Passive.WoundedFoeDamage(DiceExpression.of("1d8"))), "horde-breaker" to emptyList())

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/hunter-s-prey").variants.mapValues { it.value.passives }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `foe slayer gives hunter's mark a d10, whole`() {
        // Given
        val expected = listOf<Any>(Passive.MarkDice(HUNTERS_MARK, DiceExpression.of("1d10"))) to emptyList<String>()

        // When
        val actual = passivesAndTold(shipped("srd52:feature/foe-slayer"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tireless plays its exhaustion`() {
        // Given
        val expected = listOf<Passive>(Passive.ShortRestEasesExhaustion)

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/tireless").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `slippery mind gives proficiency in wisdom and charisma saves, whole`() {
        // Given
        val expected = listOf<Any>("save proficiency" to setOf(Ability.Wisdom, Ability.Charisma)) to emptyList<String>()

        // When
        val actual = passivesAndTold(shipped("srd52:feature/slippery-mind"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disciplined survivor gives proficiency in every save`() {
        // Given
        val expected = listOf<Any>("save proficiency" to Ability.entries.toSet())

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/disciplined-survivor").passives.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice for the wounded on every hit, with anything in hand, of another type or unarmed are told and left out`() {
        // Given
        val expected = listOf("passives.0", "passives.0", "passives.0.type", "passives.0.with").map { emptyList<Any>() to listOf(it) }

        // When
        val actual = listOf(
            "with: weapon", "oncePerTurn: true", "with: weapon, oncePerTurn: true, type: fire", "with: unarmed, oncePerTurn: true",
        ).map { passivesAndTold(aWoundedFoeBonus(it)) }

        // Then
        assertEquals(expected, actual)
    }
}
