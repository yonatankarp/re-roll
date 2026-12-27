package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stat block's challenge rating is one SRD 5.2.1 prints, 0, 1/8, 1/4, 1/2 or a whole number up to 30, and is kept
// on the monster to be read; it plays nothing yet.
class MonsterChallengeTest {
    private fun aStatBlock(challenge: Challenge?) = Monster(
        12, 10, abilityScores(), 2, 1,
        listOf(
            action("Claw", 4, 5, printed("1d6", 2, DamageType.Slashing)),
            Monster.SaveAction("Lash", 60, Monster.Save(Ability.Wisdom, Dc.of(13), listOf(printed("2d6", null, DamageType.Psychic)), halved = true)),
        ),
        null, initiative = 0, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null,
        bonusTactics = emptySet(), creatureType = CreatureType.Beast, challenge = challenge,
    )

    @Test
    fun `every rating printed is kept as written`() {
        // Given
        val ratings = listOf(0.0, 0.125, 0.25, 0.5) + (1..30).map(Int::toDouble)
        val expected = ratings

        // When
        val actual = ratings.map { aStatBlock(Challenge(it)).challenge?.rating }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block made with no rating has none`() {
        // Given
        val expected = null

        // When
        val actual = aStatBlock(null).challenge

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rating no stat block prints cannot be made`() {
        // Given
        val ratings = listOf(-1.0, -0.125, 0.3, 0.75, 1.5, 30.5, 31.0)
        val expected = ratings.map { "A challenge rating is 0, 1/8, 1/4, 1/2 or a whole number from 1 to 30, not $it" }

        // When
        val actual = ratings.map { assertFailsWith<IllegalArgumentException> { Challenge(it) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving out a save action keeps the rating`() {
        // Given
        val expected = Challenge(0.25) to null

        // When
        val leftOut = aStatBlock(Challenge(0.25)).leavingOut(setOf(1))
        val actual = leftOut.challenge to leftOut.saveAction(1)

        // Then
        assertEquals(expected, actual)
    }
}
