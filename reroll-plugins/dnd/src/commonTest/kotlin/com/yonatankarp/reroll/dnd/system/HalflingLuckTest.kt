package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A halfling's Luck on each D20 Test, a 1 on the d20 rolled again and the new roll standing: the fighter pregen as a
// halfling (Perception +3, longsword +5, Constitution save +4) on d20s showing the faces given in turn.

private val PLAYER = ActorId.PLAYER
private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

/** The fighter pregen as a halfling, with [effects] on it, at [hp] unless it stands at its full Hit Points. */
private fun theHalfling(effects: List<ActiveEffect> = emptyList(), hp: Int? = null): Actor =
    thePlayer(SRD_FIGHTER, effects = effects, hp = hp).copy(build = fighterPregen(1, HALFLING).built())

/** The halfling's swing at a goblin warrior (Armor Class 15) on d20s showing [faces]: what it rolled first, and the faces left. */
private fun swinging(halfling: Actor, vararg faces: Int): Pair<Occurrence<DndEvent>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val fight = anArena(halfling to Square(5, 5), aGoblin() to Square(5, 4))
    return ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, dice).events.first() to dice.left
}

class HalflingLuckTest {
    @Test
    fun `a halfling's natural 1 is rolled again and the new roll stands`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayer { theHalfling() }
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 9, total = 12)), listOf(d20(1), d20(9)))

        // When
        val actual = checkedOn(run, PERCEPTION_TO_SPOT_THE_AMBUSH, 1, 9, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human's natural 1 stands`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 1, total = 4), GM_OPPORTUNITY), listOf(d20(1)))

        // When
        val actual = checkedOn(run, PERCEPTION_TO_SPOT_THE_AMBUSH, 1, 9, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halfling's attack roll of 1 is rolled again and may hit`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT) to listOf(20)

        // When
        val actual = swinging(theHalfling(), 1, 10, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned halfling's attack rolls one 1 again beside its other die`() {
        // Given
        val poisoned = theHalfling(effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val expected = reported(PLAYER, LONGSWORD, 11, 16, GOBLIN, 15, A_HIT, setAside = 18) to listOf(20)

        // When
        val actual = swinging(poisoned, 11, 1, 18, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed halfling's save rolls its 1 again before the d4`() {
        // Given: the 12 in the place of the 1, then a 3 on the d4, and +4
        val expected = Saved(true, aSave(PLAYER, Ability.Constitution, 15, 12, 19), listOf(1, 12, 3))

        // When
        val actual = saving(theHalfling(effects = blessedBy(ALLY)), Ability.Constitution, 15, 1, 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halfling's death save of 1 is rolled again`() {
        // Given
        val fight = anArena(theHalfling(hp = 0) to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(12), 12)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave), fight, ScriptedDice(listOf(1, 12))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 1 on the one die of a test rolled again stands`() {
        // Given
        val dice = ScriptedDice(listOf(1, 20))
        val expected = D20Test(face(1), 6) to listOf(20)

        // When
        val test = theHalfling().rollD20Test(Edge.None, 5, null, dice, D20Test.Again(kept = null, added = 0))
        val actual = test to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
