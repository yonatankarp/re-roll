package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attack rolls at a creature that took the Dodge have Disadvantage while it is neither Grappled, Restrained nor
// Incapacitated. A goblin warrior on 5,4 slashing at the fighter on 5,5 (Armor Class 19), on d20s showing 18 then 3: a
// roll with Disadvantage keeps the 3, one with Advantage the 18, and a single d20 is the 18.

private val PLAYER = ActorId.PLAYER

private fun theFighterDodging(vararg more: ActiveEffect) =
    thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dodge, by = PLAYER)) + more)

private fun aGoblinSlashingAt(fighter: Actor, goblin: Actor = aGoblin()) =
    attacked(anArena(goblin to Square(5, 4), fighter to Square(5, 5)), GOBLIN, SCIMITAR, PLAYER, 18, 3)

class DodgingTest {
    @Test
    fun `a goblin slashing at the dodging fighter rolls with disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS, setAside = 18)), listOf(18, 3))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled fighter is not dodging`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(given(Condition.Grappled, by = GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained fighter is not dodging, and is open to attack`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT, setAside = 3)), listOf(18, 3))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(given(Condition.Restrained, by = GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned fighter is not dodging, and is open to attack`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT, setAside = 3)), listOf(18, 3))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(given(Condition.Stunned, by = GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter's dodge cancels the advantage of attacking it from beside`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(given(Condition.Prone, by = GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded fighter still dodges, which cancels the advantage of attacking it`() {
        // Given
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(given(Condition.Blinded, by = GOBLIN)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter dodges an invisible goblin, which cancels the advantage of being unseen`() {
        // Given
        val invisible = aGoblin(effects = listOf(given(Condition.Invisible, by = GOBLIN)))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = aGoblinSlashingAt(theFighterDodging(), invisible)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge marked on the fighter by another creature counts as its own`() {
        // Given
        val dodging = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS, setAside = 18)), listOf(18, 3))

        // When
        val actual = aGoblinSlashingAt(dodging)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that dashed is not dodging`() {
        // Given
        val dashed = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dash, by = PLAYER)))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = aGoblinSlashingAt(dashed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword at a dodging goblin rolls with disadvantage`() {
        // Given
        val dodging = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), dodging to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 18)), listOf(18, 3))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dodging does not hamper the dodger's own attacks`() {
        // Given
        val fight = anArena(theFighterDodging() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 18, 23, GOBLIN, 15, A_HIT)), listOf(18))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 18, 3)

        // Then
        assertEquals(expected, actual)
    }
}
