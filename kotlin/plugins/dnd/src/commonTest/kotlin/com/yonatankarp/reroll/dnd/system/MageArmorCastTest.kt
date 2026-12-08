package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Mage Armor: what it spends, and the Armor Class it leaves, as a goblin's scimitar (+4) rolling a 5 is reported
// against it. The wizard on 5,9 with a goblin warrior on 5,8 beside it.

private val PLAYER = ActorId.PLAYER

private fun theWizardBesideTheGoblin(wizard: Actor = aWizard(1), vararg others: Pair<Actor, Square>): DndState =
    anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8), *others)

private fun wardedBy(target: ActorId = PLAYER) = Occurrence.Own(DndEvent.EffectAdded(target, mageArmorFrom()))

private val ACTION_SPENT_ON_IT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

/** A goblin's scimitar at [target], rolling a 5: a miss, reported against the target's Armor Class. */
private fun DndState.scimitarAt(target: ActorId) = attacked(this, GOBLIN, SCIMITAR, target, 5).events

class MageArmorCastTest {
    @Test
    fun `cast on itself it spends the action, a level 1 slot and the turn's slot, then wards the wizard`() {
        // Given
        val fight = theWizardBesideTheGoblin()
        val expected = listOf(ACTION_SPENT_ON_IT, slotSpent(1), THE_TURNS_SLOT, wardedBy())

        // When
        val actual = fight.played(castingAt(MAGE_ARMOR.id, PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot it wards the same`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(3))
        val expected = listOf(ACTION_SPENT_ON_IT, slotSpent(2), THE_TURNS_SLOT, wardedBy())

        // When
        val actual = fight.played(castingAt(MAGE_ARMOR.id, PLAYER, slot = 2)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden wizard gives itself away before the ward`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(1).copy(effects = hiding(PLAYER)))
        val expected = listOf(
            ACTION_SPENT_ON_IT, slotSpent(1), THE_TURNS_SLOT,
            Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null)), wardedBy(),
        )

        // When
        val actual = fight.played(castingAt(MAGE_ARMOR.id, PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard keeping sleep up keeps its concentration`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(1).copy(concentratingOn = SLEEPING))
        val expected = listOf(ACTION_SPENT_ON_IT, slotSpent(1), THE_TURNS_SLOT, wardedBy())

        // When
        val actual = fight.played(castingAt(MAGE_ARMOR.id, PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast on an ally beside it wards the ally`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(1), aCompanion(pregen = SRD_FIGHTER) to Square(6, 9))
        val expected = listOf(ACTION_SPENT_ON_IT, slotSpent(1), THE_TURNS_SLOT, wardedBy(ALLY))

        // When
        val actual = fight.played(castingAt(MAGE_ARMOR.id, ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warded wizard has armor class 15`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(1).copy(effects = listOf(mageArmorFrom())))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 5, 9, PLAYER, 15, A_MISS))

        // When
        val actual = fight.scimitarAt(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter warded in its chain mail keeps armor class 19`() {
        // Given
        val fighter = aCompanion(pregen = SRD_FIGHTER, effects = listOf(mageArmorFrom()))
        val fight = theWizardBesideTheGoblin(aWizard(1), fighter to Square(5, 7))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 5, 9, ALLY, 19, A_MISS))

        // When
        val actual = fight.scimitarAt(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue warded in its leather keeps armor class 14, below what the ward would give`() {
        // Given
        val rogue = aCompanion(pregen = SRD_ROGUE, effects = listOf(mageArmorFrom()))
        val fight = theWizardBesideTheGoblin(aWizard(1), rogue to Square(5, 7))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 5, 9, ALLY, 14, A_MISS))

        // When
        val actual = fight.scimitarAt(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ward ends with the fight`() {
        // Given
        val fight = theWizardBesideTheGoblin(aWizard(1).copy(effects = listOf(mageArmorFrom())))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.CombatEnded).actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }
}
