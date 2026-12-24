package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a creature's state does to its saving throw: a Strength or Dexterity save fails without a roll while it is
// Paralyzed, Petrified, Stunned or Unconscious, at 0 Hit Points too; a Dexterity save has Advantage while it is Dodging
// and Disadvantage while it is Restrained. A goblin warrior (Constitution +0, Dexterity +2).

private val PLAYER = ActorId.PLAYER
private val FAILED_WITHOUT_A_ROLL = Saved(false, null, emptyList())

private fun aGoblinWho(vararg conditions: Condition) = aGoblin(effects = conditions.map { given(it, by = PLAYER) })

class SavingThrowFailedOutrightTest {
    @Test
    fun `a stunned goblin fails a dexterity save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(aGoblinWho(Condition.Stunned), Ability.Dexterity, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin fails a strength save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(aGoblinWho(Condition.Stunned), Ability.Strength, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin rolls a constitution save`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 12, 12), listOf(12))

        // When
        val actual = saving(aGoblinWho(Condition.Stunned), Ability.Constitution, 10, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed goblin fails a dexterity save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(aGoblinWho(Condition.Paralyzed), Ability.Dexterity, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified goblin fails a strength save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(aGoblinWho(Condition.Petrified), Ability.Strength, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious goblin fails a dexterity save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(aGoblinWho(Condition.Unconscious), Ability.Dexterity, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter at 0 hit points fails a dexterity save without a roll`() {
        // Given
        val expected = FAILED_WITHOUT_A_ROLL

        // When
        val actual = saving(thePlayer(SRD_FIGHTER, hp = 0), Ability.Dexterity, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated goblin still rolls a dexterity save`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Dexterity, 10, 12, 14), listOf(12))

        // When
        val actual = saving(aGoblinWho(Condition.Incapacitated), Ability.Dexterity, 10, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin saves dexterity with advantage`() {
        // Given
        val dodging = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val expected = Saved(true, aSave(GOBLIN, Ability.Dexterity, 15, 14, 16, setAside = 3), listOf(3, 14))

        // When
        val actual = saving(dodging, Ability.Dexterity, 15, 3, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin saves constitution with no advantage`() {
        // Given
        val dodging = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 15, 3, 3), listOf(3))

        // When
        val actual = saving(dodging, Ability.Constitution, 15, 3, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dodging while grappled is not dodging its dexterity save`() {
        // Given
        val held = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN), given(Condition.Grappled, by = PLAYER)))
        val expected = Saved(false, aSave(GOBLIN, Ability.Dexterity, 15, 3, 5), listOf(3))

        // When
        val actual = saving(held, Ability.Dexterity, 15, 3, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin saves dexterity with disadvantage`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Dexterity, 10, 3, 5, setAside = 14), listOf(14, 3))

        // When
        val actual = saving(aGoblinWho(Condition.Restrained), Ability.Dexterity, 10, 14, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin saves constitution as ever`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 14, 14), listOf(14))

        // When
        val actual = saving(aGoblinWho(Condition.Restrained), Ability.Constitution, 10, 14, 3)

        // Then
        assertEquals(expected, actual)
    }
}
