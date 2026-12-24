package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The d20 set aside beside the one that counted, as the table throws the rolls at the roadside: the other die of a
// roll with Advantage or Disadvantage lies beside it, a d20 like it, and a roll of one die lies alone.

private fun setAsideAt(event: DndEvent): Roll.Kept? = THE_VIEW.roll(event, THE_ROADSIDE)?.setAside

private val HOLLIS_AT_THE_GOBLIN = Against.Attack(ROADSIDE_GOBLIN_1, 15, AttackOutcome.Hit(critical = false))

class ThrownSetAsideTest {
    @Test
    fun `hollis's attack with advantage lies with its lower d20 set aside`() {
        // Given
        val expected = Roll.Kept(20, 5)

        // When
        val actual = setAsideAt(DndEvent.RollReported(ActorId.PLAYER, D20Face.of(17), 23, HOLLIS_AT_THE_GOBLIN, D20Face.of(5)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's check with disadvantage lies with its higher d20 set aside`() {
        // Given
        val expected = Roll.Kept(20, 18)

        // When
        val actual = setAsideAt(DndEvent.RollReported(ROADSIDE_GOBLIN_1, D20Face.of(2), 3, Against.Check(Dc.of(12)), D20Face.of(18)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's attack on one d20 lies alone`() {
        // Given
        val expected: Roll.Kept? = null

        // When
        val actual = setAsideAt(DndEvent.RollReported(ActorId.PLAYER, D20Face.of(17), 23, HOLLIS_AT_THE_GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's death save with advantage lies with its lower d20 set aside`() {
        // Given
        val expected = Roll.Kept(20, 3)

        // When
        val actual = setAsideAt(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(15), 15, D20Face.of(3)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's death save on one d20 lies alone`() {
        // Given
        val expected: Roll.Kept? = null

        // When
        val actual = setAsideAt(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(12), 12))

        // Then
        assertEquals(expected, actual)
    }
}
