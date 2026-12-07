package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Magic Missile on offer: three darts, one more for each higher slot level, while the action and a slot are left and
// a foe stands within 120 feet. For each slot: all the darts at each foe in reach, choosing where they go, and each at
// the foe with the fewest Hit Points. The wizard on 5,5, goblin warriors beside it.

private val THE_GOBLIN = aGoblin() to Square(5, 4)
private val A_HURT_GOBLIN = aGoblin(GOBLIN_2, hp = 4) to Square(6, 4)

private fun facingTheGoblin(wizard: Actor): DndState = anArena(wizard to Square(5, 5), THE_GOBLIN)

/** Every option of this turn that casts a spell, in the order offered. */
private fun DndState.spellsOffered(): List<Option.Id> =
    checkNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id }.filter { it.value.startsWith("spell:") }

class MagicMissileOfferTest {
    @Test
    fun `the wizard at level 1 may send its darts at either goblin, choose where they go, or at the weakest`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = listOf(magicMissileAt(GOBLIN), magicMissileAt(GOBLIN_2, "bloodied"), choosingDarts(), dartsAtTheWeakest())

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 3 it is offered again with a level 2 slot, with four darts to choose where they go`() {
        // Given
        val fight = facingTheGoblin(aWizard(3))
        val expected = magicMissileOffers(GOBLIN) +
            listOf(magicMissileAt(GOBLIN, slot = 2), choosingDarts(4, slot = 2), dartsAtTheWeakest(slot = 2))

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 1 slots spent the wizard has four darts to send with the slot it would spend`() {
        // Given
        val fight = facingTheGoblin(aWizard(3, slotsSpent(1 to 4)))
        val expected = listOf(magicMissileAt(GOBLIN), choosingDarts(4), dartsAtTheWeakest())

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no slot left it is not offered`() {
        // Given
        val fight = facingTheGoblin(aWizard(1, slotsSpent(1 to 2)))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent it is not offered`() {
        // Given
        val wizard = aWizard(1).copy(budget = Actor.Budget.Whole.without(Actor.Budget.Part.Action))
        val fight = facingTheGoblin(wizard)
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 120 feet off is in reach`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 29), aGoblin() to Square(5, 5))
        val expected = magicMissileOffers(GOBLIN)

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only goblin 130 feet off it is not offered`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 29), aGoblin() to Square(5, 3))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin that has the wizard charmed is not offered as a target`() {
        // Given
        val charmed = aWizard(1).copy(effects = listOf(given(Condition.Charmed, by = GOBLIN_2)))
        val fight = anArena(charmed to Square(5, 5), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = magicMissileOffers(GOBLIN)

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile is offered in its place among the spells, after the cantrips and before acid arrow`() {
        // Given
        val fight = anArena(aWizard(3) to Square(5, 5), THE_GOBLIN, aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = listOf(
            "spell:srd52:spell/fire-bolt|goblin", "spell:srd52:spell/fire-bolt|goblin-2",
            "spell:srd52:spell/ray-of-frost|goblin", "spell:srd52:spell/ray-of-frost|goblin-2",
            "$MAGIC_MISSILE_KEY|goblin", "$MAGIC_MISSILE_KEY|goblin-2", "$MAGIC_MISSILE_KEY|pick", "$MAGIC_MISSILE_KEY|all",
            "$MAGIC_MISSILE_KEY|goblin|2", "$MAGIC_MISSILE_KEY|goblin-2|2", "$MAGIC_MISSILE_KEY|pick|2",
            "$MAGIC_MISSILE_KEY|all|2", "$SLEEP_KEY|aim", "$MAGE_ARMOR_KEY|player",
            "$ACID_ARROW_KEY|goblin", "$ACID_ARROW_KEY|goblin-2",
        ).map(Option::Id)

        // When
        val actual = fight.spellsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind total cover is sent no darts, one in the open is`() {
        // Given
        val fight = anArena(
            aWizard(1) to Square(1, 2), aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 8),
            terrain = A_WALL_BETWEEN,
        )
        val expected = magicMissileOffers(GOBLIN_2)

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already down is sent no darts`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = magicMissileOffers(GOBLIN_2)

        // When
        val actual = fight.castingOffered(MAGIC_MISSILE_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
