package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a sensible ranger weighs Hunter's Mark: three fifths of the mark's average a round, as a share of the foe's Hit
// Points, while the fight lasts, less the slot; nothing on a foe it marks already. Its hits on a marked foe are weighed
// with the mark's 1d6 Force. A fresh ranger beside a goblin marks it with its Bonus Action first.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun marking(target: ActorId) =
    TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(10)))

private fun stabbing(target: ActorId) = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("rapier")), target, UNHURT)

private val SHOOTING_THE_GOBLIN = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("heavy-crossbow")), GOBLIN, UNHURT)

class HuntersMarkPolicyTest {
    @Test
    fun `marking a goblin is worth three fifths of the mark a round over the fight less the slot`() {
        // Given
        val expected = 1.6715863828125004

        // When
        val actual = theRangerBesideTheGoblins().worthToTheRanger(marking(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking the goblin it marks already is worth nothing`() {
        // Given
        val expected = 0.0

        // When
        val actual = theRangerAndItsMarkedGoblin().worthToTheRanger(marking(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking the other goblin is worth as much as a mark on a fresh foe`() {
        // Given
        val expected = 1.556797394657939

        // When
        val actual = theRangerAndItsMarkedGoblin().worthToTheRanger(marking(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rapier at the marked goblin is weighed with the mark's force`() {
        // Given
        val expected = 1.2839990625000004

        // When
        val actual = theRangerAndItsMarkedGoblin().worthToTheRanger(stabbing(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heavy crossbow at the marked goblin is weighed with the mark's force`() {
        // Given
        val expected = 0.7703994375000003

        // When
        val actual = theRangerAndItsMarkedGoblin().worthToTheRanger(SHOOTING_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rapier at an unmarked goblin is weighed without it`() {
        // Given
        val expected = 0.8754539062500003

        // When
        val actual = anArena(aRanger() to Square(5, 5), aGoblin() to Square(5, 4)).worthToTheRanger(stabbing(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside one goblin marking it is worth less than the rapier and is still taken first`() {
        // Given
        val fight = anArena(aRanger() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = 0.659000234375 to Option.Id("spell:srd52:spell/hunter-s-mark|goblin")

        // When
        val actual = fight.worthToTheRanger(marking(GOBLIN)) to fight.rangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside two goblins a fresh ranger marks the one beside it first`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/hunter-s-mark|goblin")

        // When
        val actual = theRangerBesideTheGoblins().rangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking a goblin that resists force is worth less and the other goblin is marked instead`() {
        // Given
        val resisting = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Force)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theRangerBesideTheGoblins(goblin = aGoblin(effects = listOf(resisting)))
        val expected = 0.4588363828125 to Option.Id("spell:srd52:spell/hunter-s-mark|goblin-2")

        // When
        val actual = fight.worthToTheRanger(marking(GOBLIN)) to fight.rangersAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
