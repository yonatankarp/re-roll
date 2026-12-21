package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hunter's Mark cast with a use of Favored Enemy instead of a slot: it spends the Bonus Action and one of the two uses,
// and marks the goblin while the ranger concentrates on it, cast so. It is offered at each foe in reach before the
// casts with a slot, while a use and the Bonus Action are left, even once a slot is spent this turn.

private val PLAYER = ActorId.PLAYER

private val FREELY_AT_THE_GOBLIN =
    TurnChoice.Cast(HUNTERS_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)), free = true)

private const val FREE_AT_THE_GOBLIN = "spell:srd52:spell/hunter-s-mark:free|goblin"
private const val FREE_AT_GOBLIN_2 = "spell:srd52:spell/hunter-s-mark:free|goblin-2"
private const val SLOT_AT_THE_GOBLIN = "spell:srd52:spell/hunter-s-mark|goblin"
private const val SLOT_AT_GOBLIN_2 = "spell:srd52:spell/hunter-s-mark|goblin-2"

class FreeHuntersMarkTest {
    @Test
    fun `cast with a use it spends the bonus action and the use and marks the goblin while the ranger concentrates`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("favored-enemy"), 1)),
            Occurrence.Own(DndEvent.ConcentrationStarted(PLAYER, MARKING_FREELY)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, MARKED_FREELY)),
        )

        // When
        val actual = theFavoredRangerBesideTheGoblins().played(DndFrame.TakeAction(PLAYER, FREELY_AT_THE_GOBLIN), rules = FAVORED_RANGER_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ranger's rapier hit on the goblin it marked with a use deals 1d6 force after its piercing`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 8, false, false, DamageType.Piercing)),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 4, false, false, DamageType.Force)),
            defeated(GOBLIN),
        )

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().played(DndFrame.AttackRoll(PLAYER, RAPIER, GOBLIN), 15, 5, 4, rules = FAVORED_RANGER_RULES)
            .events.filter { it is Occurrence.Told || (it is Occurrence.Own && it.event is DndEvent.Damaged) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fresh ranger is offered the cast with a use at each goblin before the casts with a slot`() {
        // Given
        val expected = listOf(FREE_AT_THE_GOBLIN, FREE_AT_GOBLIN_2, SLOT_AT_THE_GOBLIN, SLOT_AT_GOBLIN_2)

        // When
        val actual = theFavoredRangerBesideTheGoblins().huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use left the cast with a use is still offered`() {
        // Given
        val expected = listOf(FREE_AT_THE_GOBLIN, FREE_AT_GOBLIN_2, SLOT_AT_THE_GOBLIN, SLOT_AT_GOBLIN_2)

        // When
        val actual = theFavoredRangerBesideTheGoblins(aFavoredRanger(usesSpent("favored-enemy" to 1))).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent only the casts with a slot are offered`() {
        // Given
        val expected = listOf(SLOT_AT_THE_GOBLIN, SLOT_AT_GOBLIN_2)

        // When
        val actual = theFavoredRangerBesideTheGoblins(aFavoredRanger(usesSpent("favored-enemy" to 2))).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once a slot is spent this turn only the casts with a use are offered`() {
        // Given
        val expected = listOf(FREE_AT_THE_GOBLIN, FREE_AT_GOBLIN_2)
        val ranger = aFavoredRanger().copy(usedThisTurn = listOf(Actor.TurnMark.of("slotSpent")))

        // When
        val actual = theFavoredRangerBesideTheGoblins(ranger).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent and the bonus action left every cast is offered`() {
        // Given
        val expected = listOf(FREE_AT_THE_GOBLIN, FREE_AT_GOBLIN_2, SLOT_AT_THE_GOBLIN, SLOT_AT_GOBLIN_2)
        val ranger = aFavoredRanger().copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))

        // When
        val actual = theFavoredRangerBesideTheGoblins(ranger).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the bonus action spent no cast is offered`() {
        // Given
        val expected = emptyList<String>()
        val ranger = aFavoredRanger().copy(budget = Actor.Budget(action = true, bonusAction = false, reaction = true))

        // When
        val actual = theFavoredRangerBesideTheGoblins(ranger).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another spell the ranger knows is cast only with a slot`() {
        // Given
        val expected = listOf(FREE_AT_THE_GOBLIN, "spell:srd52:spell/cure-wounds|player", "spell:srd52:spell/hunter-s-mark|goblin")
        val ranger = thePlayer(SRD_HEALING_FAVORED_RANGER, hp = 6)

        // When
        val actual = anArena(ranger to Square(5, 5), aGoblin() to Square(5, 4)).huntersMarksOffered(also = "cure-wounds")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger barred from spells is offered no cast with a use`() {
        // Given
        val expected = emptyList<String>()
        val barred = ActiveEffect(
            ActiveEffect.Source.of("test:rage"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
        )
        val ranger = aFavoredRanger().copy(effects = listOf(barred))

        // When
        val actual = theFavoredRangerBesideTheGoblins(ranger).huntersMarksOffered()

        // Then
        assertEquals(expected, actual)
    }
}
