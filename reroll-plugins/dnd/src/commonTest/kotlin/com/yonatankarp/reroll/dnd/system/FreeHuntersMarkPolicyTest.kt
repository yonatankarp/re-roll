package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a sensible ranger weighs Hunter's Mark cast with a use of Favored Enemy: as the cast with a slot, less a use's
// price in place of the slot's. Beside two goblins, where slots come cheap, it still marks with the slot; with only a
// goblin 30 feet away it marks with the use. A goblin its mark is on, cast either way, is worth marking no more. Cast
// with the use it spends no slot, so the ranger marks so with its action spent, or with the last slot a healer keeps.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun marking(target: ActorId, free: Boolean = false) =
    TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(10)), free = free)

class FreeHuntersMarkPolicyTest {
    @Test
    fun `marking a goblin with a use is worth the mark less a use`() {
        // Given
        val expected = 1.5665319140625003

        // When
        val actual = theFavoredRangerBesideTheGoblins().worthToTheFavoredRanger(marking(GOBLIN, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside two goblins a fresh ranger still marks the one beside it with a slot`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/hunter-s-mark|goblin")

        // When
        val actual = theFavoredRangerBesideTheGoblins().favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one goblin thirty feet away the ranger marks it with a use`() {
        // Given
        val fight = anArena(aFavoredRanger() to Square(5, 5), aGoblin() to Square(5, 11))
        val expected = listOf(0.7158787182904411, 0.473669804227941) to Option.Id("spell:srd52:spell/hunter-s-mark:free|goblin")

        // When
        val actual = listOf(fight.worthToTheFavoredRanger(marking(GOBLIN, free = true)), fight.worthToTheFavoredRanger(marking(GOBLIN))) to
            fight.favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking with a use the goblin it marked so is worth nothing`() {
        // Given
        val expected = 0.0

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().worthToTheFavoredRanger(marking(GOBLIN, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking with a slot the goblin it marked with a use is worth nothing`() {
        // Given
        val expected = 0.0

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().worthToTheFavoredRanger(marking(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking with a use the goblin it marked with a slot is worth nothing`() {
        // Given
        val expected = 0.0
        val fight = theFavoredRangerBesideTheGoblins(aFavoredRanger(concentratingOn = MARKING), aGoblin(effects = listOf(MARKED_BY_THE_RANGER)))

        // When
        val actual = fight.worthToTheFavoredRanger(marking(GOBLIN, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hunter's mark on a goblin another ranger marks is still weighed, as on a fresh foe`() {
        // Given
        val byAnother = ActiveEffect(
            MARKING_FREELY, ActorId("ranger-2"), ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)),
            ActiveEffect.Lasts.WhileConcentrating,
        )
        val fight = theFavoredRangerBesideTheGoblins(goblin = aGoblin(effects = listOf(byAnother)))
        val expected = 1.5665319140625003

        // When
        val actual = fight.worthToTheFavoredRanger(marking(GOBLIN, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking the other goblin with a use is worth as much as on a fresh foe`() {
        // Given
        val expected = 1.427230216532939

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().worthToTheFavoredRanger(marking(GOBLIN_2, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rapier at the goblin marked with a use is weighed with the mark's force`() {
        // Given
        val expected = 1.2839990625000004

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin()
            .worthToTheFavoredRanger(TurnChoice.Use(KnownAction.Id.Wielded(srdItem("rapier")), GOBLIN, UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on its next turn the ranger stabs the goblin it marked with a use`() {
        // Given
        val expected = Option.Id("weapon:srd52:item/rapier|goblin")

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the ranger marks the goblin thirty feet away with a use`() {
        // Given
        val ranger = aFavoredRanger().copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = anArena(ranger to Square(5, 5), aGoblin() to Square(5, 11))
        val expected = Option.Id("spell:srd52:spell/hunter-s-mark:free|goblin")

        // When
        val actual = fight.favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger knowing cure wounds with its last slot left still marks the goblin thirty feet away with a use`() {
        // Given
        val ranger = thePlayer(SRD_HEALING_FAVORED_RANGER, hp = 12).copy(spent = slotsSpent(1 to 1))
        val fight = anArena(ranger to Square(5, 5), aGoblin() to Square(5, 11))
        val expected = Option.Id("spell:srd52:spell/hunter-s-mark:free|goblin")

        // When
        val actual = fight.favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent and no use left the ranger spends no slot on the mark and passes`() {
        // Given
        val ranger = aFavoredRanger(spent = usesSpent("favored-enemy" to 2))
            .copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = anArena(ranger to Square(5, 5), aGoblin() to Square(5, 11))
        val expected = Option.Id("pass")

        // When
        val actual = fight.favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
