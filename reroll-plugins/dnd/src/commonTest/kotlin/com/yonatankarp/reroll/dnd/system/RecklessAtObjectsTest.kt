package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack on an object is an attack roll of the turn as one on a creature is, so Reckless Attack is decided before it
// and holds for it. The barbarian on 5,5 beside a crate of Armor Class 15 on 5,4 and a goblin on 5,6; its longsword adds
// 5 (Strength 17, proficiency 2) and its shortbow 3 (Dexterity 13).

private val PLAYER = ActorId.PLAYER

private fun theBarbarianBesideACrate(vararg marks: Actor.TurnMark): DndState = anArenaWith(
    listOf(Combat.Thing(aCrate(), 10)), aRecklessBarbarian(*marks) to Square(5, 5), aGoblin(hp = 30) to Square(5, 6),
)

/** What the barbarian's longsword swung at the crate tells, on d20s showing [faces]. */
private fun DndState.swungAtTheCrate(vararg faces: Int): List<Occurrence<DndEvent>> = ARENA_RULES.runFrame(
    DndFrame.TakeAction(PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE)), this, ScriptedDice(faces.toList()),
).events

class RecklessAtObjectsTest {
    @Test
    fun `a barbarian that attacked a crate may no longer decide to attack recklessly`() {
        // Given
        val fight = theBarbarianBesideACrate()
        val expected = true to false

        // When
        val before = RECKLESS_OPTION in featuresOffered(fight)
        val after = RECKLESS_OPTION in featuresOffered(fight.after(fight.swungAtTheCrate(2)))
        val actual = before to after

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reckless barbarian attacks a crate with advantage`() {
        // Given: 4 and 9 on the two d20s, 9 kept, plus 5
        val expected = listOf(rolledAgainst(9, 14, 15, hit = false, setAside = 4))

        // When
        val actual = theBarbarianBesideACrate(RECKLESS).smashing(4, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reckless barbarian shoots at a crate with disadvantage alone beside a goblin`() {
        // Given: 9 and 4 on the two d20s, 4 kept, plus 3
        val expected = listOf(rolledAgainst(4, 7, 15, hit = false, setAside = 9, with = WITH_THE_SHORTBOW))

        // When
        val actual = theBarbarianBesideACrate(RECKLESS).smashing(9, 4, action = WITH_THE_SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that attacked a crate recklessly is open to the goblin's attack`() {
        // Given: 2 and 9 on the two d20s, 9 kept, plus 4 against the barbarian's Armor Class of 15
        val fight = theBarbarianBesideACrate(RECKLESS)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 9, 13, PLAYER, 15, A_MISS, setAside = 2))

        // When
        val actual = attacked(fight.after(fight.swungAtTheCrate(2, 3)).onTurnOf(GOBLIN), GOBLIN, SCIMITAR, PLAYER, 2, 9).events

        // Then
        assertEquals(expected, actual)
    }
}
