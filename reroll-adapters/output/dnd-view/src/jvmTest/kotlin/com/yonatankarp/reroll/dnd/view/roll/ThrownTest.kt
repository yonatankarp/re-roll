package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Which of the rolls at the roadside are Hollis Brand's own to throw on the table: the d20s Hollis rolls, not an
// ally's or a goblin's, nor the damage Hollis takes.

private fun thrownByTheHero(event: DndEvent) = THE_VIEW.roll(event, THE_ROADSIDE)?.mine

private val AN_ATTACK_ON_HOLLIS = Against.Attack(ActorId.PLAYER, 16, AttackOutcome.Miss)

class ThrownTest {
    @Test
    fun `hollis's attack is thrown as the hero's`() {
        // Given
        val expected = true

        // When
        val actual = thrownByTheHero(
            DndEvent.RollReported(ActorId.PLAYER, D20Face.TWENTY, 25, Against.Attack(ROADSIDE_GOBLIN_1, 15, AttackOutcome.Hit(critical = true))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's attack on hollis is not the hero's`() {
        // Given
        val expected = false

        // When
        val actual = thrownByTheHero(DndEvent.RollReported(ROADSIDE_GOBLIN_1, D20Face.TWENTY, 24, AN_ATTACK_ON_HOLLIS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage hollis takes is not thrown as the hero's`() {
        // Given
        val expected = false

        // When
        val actual = thrownByTheHero(DndEvent.Damaged(ActorId.PLAYER, 4, critical = false, massive = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's death save is thrown as the hero's`() {
        // Given
        val expected = true

        // When
        val actual = thrownByTheHero(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's death save is not the hero's`() {
        // Given
        val expected = false

        // When
        val actual = thrownByTheHero(DndEvent.DeathSaveRolled(ROADSIDE_GOBLIN_1, D20Face.TWENTY, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's saving throw is thrown as the hero's`() {
        // Given
        val expected = true

        // When
        val actual = thrownByTheHero(DndEvent.RollReported(ActorId.PLAYER, D20Face.TWENTY, 22, Against.Save(Ability.Wisdom, Dc.of(13))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's skill check is thrown as the hero's`() {
        // Given
        val expected = true

        // When
        val actual = thrownByTheHero(
            DndEvent.RollReported(ActorId.PLAYER, D20Face.TWENTY, 23, Against.Check(Dc.of(12), Against.Check.Made.WithSkill(Skill.Perception))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally's attack is not the hero's`() {
        // Given
        val expected = false

        // When
        val actual = thrownByTheHero(
            DndEvent.RollReported(ALLY, D20Face.TWENTY, 25, Against.Attack(ROADSIDE_GOBLIN_1, 15, AttackOutcome.Hit(critical = true))),
        )

        // Then
        assertEquals(expected, actual)
    }
}
