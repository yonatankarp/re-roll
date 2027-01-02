package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the shipped Ranger's later features, and the saves a Rogue and a Monk learn, are read to; and extra damage dealt
// to the wounded written otherwise, told.

private val HUNTERS_MARK = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/hunter-s-mark")))

private const val VIGOUR = "{ kind: tempHp, amount: { dice: 1d8 } }"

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
    fun `tireless plays whole, its exhaustion and its temporary hit points`() {
        // Given
        val vigour = ActivationSeen(
            Feature.Activation.Cost.Action, Pool.of("tireless"), null, Feature.Activation.Reach.Itself, "temporary hit points" to 17, magic = true,
        )
        val expected = Triple(listOf<Any>(Passive.ShortRestEasesExhaustion), listOf(vigour), emptyList<String>())

        // When
        val tireless = shipped<FeatureEntry>("srd52:feature/tireless")
        val actual = Triple(tireless.passives.map(::seen), seen(tireless).activations, tireless.notPlayed.map { it.at })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flat number of temporary hit points, as fiendish vigor's in place of a spell, is told and left out`() {
        // Given
        val expected = emptyList<Any>() to listOf("activations.0.resolution.effects.0")

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/warlock-fiendish-vigor").let { read -> seen(read).activations to read.notPlayed.map { it.at } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points given to another or together with something else are told and left out`() {
        // Given
        val expected = listOf("activations.0.targeting", "activations.0.resolution").map { emptyList<Any>() to listOf(it) }

        // When
        val actual = listOf(
            "targeting: { creatures: 1, range: touch, side: ally }" to VIGOUR, "targeting: { self: true }" to "$VIGOUR, { kind: disengage }",
        ).map { (targeting, effects) ->
            aFeatureWith("activations: [{ cost: [bonusAction], $targeting, resolution: { kind: automatic, effects: [$effects] } }]")
                .let { read -> seen(read).activations to read.notPlayed.map { it.at } }
        }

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
