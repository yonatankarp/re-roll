package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a sensible barbarian weighs Rage: its Resistances are worth a share of an average foe's round, its damage and
// Advantage a share of its own, less what being barred from spells costs it and the rage it spends; nothing while it
// already rages. A fresh turn takes it with the Bonus Action before attacking. Its damage is weighed on Strength attacks
// only. The barbarian beside a goblin.

private val SWINGING_AT_THE_GOBLIN = swinging("longsword", GOBLIN)

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

class RagePolicyTest {
    @Test
    fun `rage beside a goblin is worth its changes less the rage it spends`() {
        // Given
        val expected = 0.48038976562500024

        // When
        val actual = aGoblinBesideTheBarbarian().worthOfTheTurns(RAGING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rage is worth less among two goblins with a cleric beside`() {
        // Given
        val fight = anArena(
            aBarbarian() to Square(5, 5), aCompanion(ActorId("c1"), SRD_CLERIC) to Square(6, 6),
            aGoblin() to Square(5, 4), aGoblin(goblinNumbered(2)) to Square(9, 9),
        )
        val expected = 0.4563702773437502

        // When
        val actual = fight.worthOfTheTurns(RAGING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rage is worth nothing to a barbarian already raging`() {
        // Given
        val raging = aGoblinBesideTheBarbarian(aBarbarian(*raged(103).toTypedArray())).inRound(3)
        val expected = 0.0

        // When
        val actual = raging.worthOfTheTurns(RAGING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's longsword is weighed with its rage damage`() {
        // Given
        val raging = aGoblinBesideTheBarbarian(aBarbarian(*raged(103).toTypedArray(), budget = BONUS_ACTION_SPENT)).inRound(3)
        val expected = 0.6366937500000002

        // When
        val actual = raging.worthOfTheTurns(TurnChoice.Use(LONGSWORD, GOBLIN, UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs a raging barbarian's shortbow without rage damage, as it goes by dexterity`() {
        // Given
        val raging = aGoblinBesideTheBarbarian(aBarbarian(*raged(103).toTypedArray(), budget = BONUS_ACTION_SPENT)).inRound(3)
        val expected = 0.10046531250000003

        // When
        val actual = raging.worthOfTheTurns(TurnChoice.Use(SHORTBOW, GOBLIN, UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rage is worth nothing to a raging barbarian blessed before it raged`() {
        // Given
        val blessed = aBarbarian(*(listOf(BLESSED_BY_A_CLERIC) + raged(103)).toTypedArray())
        val expected = 0.0

        // When
        val actual = aGoblinBesideTheBarbarian(blessed).inRound(3).worthOfTheTurns(RAGING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fresh barbarian beside a goblin rages first`() {
        // Given
        val expected = RAGE_OPTION.id

        // When
        val actual = aGoblinBesideTheBarbarian().partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with its action spent still rages`() {
        // Given
        val expected = RAGE_OPTION.id

        // When
        val actual = aGoblinBesideTheBarbarian(aBarbarian(budget = ACTION_SPENT)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian with a fresh turn swings its longsword`() {
        // Given
        val raging = aGoblinBesideTheBarbarian(aBarbarian(*raged(103).toTypedArray())).inRound(3)
        val expected: Option.Id = SWINGING_AT_THE_GOBLIN

        // When
        val actual = raging.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
