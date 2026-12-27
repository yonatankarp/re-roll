package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.conditionFrom
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The d20 a roll with Advantage or Disadvantage sets aside, as the log keeps it beside the one that counted: the lower
// under Advantage, the higher under Disadvantage, whichever was rolled first; none for a roll of one die. A check, a
// saving throw and an attack roll, each on the faces given.

private val PLAYER = ActorId.PLAYER

/** The die set aside by the one roll reported in [events], none where it set none aside. */
private fun setAsideIn(events: List<DndEvent>): Int? = events.filterIsInstance<DndEvent.RollReported>().single().setAside?.value

/** The lucky wizard's Fire Bolt from 5,5 at a goblin warrior on 5,1, its Luck Point spent or not as [luck] says. */
private fun firing(luck: Luck, vararg faces: Int): List<DndEvent> {
    val fight: DndState = anArena(aLuckyWizard(tests = setOf(Passive.Lucky.Test.Attack)) to Square(5, 5), aGoblin() to Square(5, 1))
    val frame = DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN).lucked(luck)
    return ARENA_RULES.runFrame(frame, fight, ScriptedDice(faces.toList())).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
}

class SetAsideTest {
    @Test
    fun `a poisoned character's check sets aside the higher d20, rolled second`() {
        // Given
        val poisoned = aRunAs(SRD_FIGHTER).withPlayer { it.copy(effects = listOf(conditionFrom(Condition.Poisoned))) }
        val expected = listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 4, total = 7, setAside = 15))

        // When
        val actual = checkedOn(poisoned, PERCEPTION_TO_SPOT_THE_AMBUSH, 4, 15).events.take(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check on one d20 sets none aside`() {
        // Given
        val expected = listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 4, total = 7))

        // When
        val actual = checkedOn(aRunAs(SRD_FIGHTER), PERCEPTION_TO_SPOT_THE_AMBUSH, 4, 15).events.take(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin's dexterity save sets aside the lower d20, rolled first`() {
        // Given
        val dodging = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val expected = aSave(GOBLIN, Ability.Dexterity, 15, natural = 14, total = 16, setAside = 3)

        // When
        val actual = saving(dodging, Ability.Dexterity, 15, 3, 14).rolled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin's dexterity save sets aside the higher d20, rolled first`() {
        // Given
        val restrained = aGoblin(effects = listOf(given(Condition.Restrained, by = PLAYER)))
        val expected = aSave(GOBLIN, Ability.Dexterity, 15, natural = 3, total = 5, setAside = 14)

        // When
        val actual = saving(restrained, Ability.Dexterity, 15, 14, 3).rolled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save on one d20 sets none aside`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Constitution, 15, natural = 3, total = 3)

        // When
        val actual = saving(aGoblin(), Ability.Constitution, 15, 3, 14).rolled

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a luck point spent on an attack roll sets aside the lower d20`() {
        // Given
        val expected = 3

        // When
        val actual = setAsideIn(firing(Luck.Spent, 3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll with no luck spent sets none aside`() {
        // Given
        val expected: Int? = null

        // When
        val actual = setAsideIn(firing(Luck.Declined, 3, 15))

        // Then
        assertEquals(expected, actual)
    }
}
