package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Scorching Ray's three rays, and one more for each higher slot: the wizard at level 5 (40 Hit Points, +6 to hit)
// knowing it alone, on 5,5, a goblin of 40 Hit Points on 5,1 and one of 10 on 9,1.

private val THE_RAY: KnownAction.Id = KnownAction.Id.Cast(SCORCHING_RAY.id)

private fun theRayAt(target: ActorId, slot: Int? = null) =
    TurnChoice.Use(THE_RAY, target, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot?.let(Spell.Level::of))

private fun aRayWizardsFight() = anArena(
    aWizardOnlyKnowing(SCORCHING_RAY, 5, 40) to Square(5, 5), aGoblin(hp = 40) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
)

/** A ray's attack roll at the goblin, a natural 15, and the [damage] it deals. */
private fun aRayHitting(damage: Int): List<Occurrence<DndEvent>> = listOf(
    reported(ActorId.PLAYER, THE_RAY, 15, 21, GOBLIN, 15, AttackOutcome.Hit(critical = false)),
    Occurrence.Own(DndEvent.Damaged(GOBLIN, damage, critical = false, massive = false, type = DamageType.Fire)),
)

class ScorchingRayUpcastTest {
    @Test
    fun `at level 5 it is offered at each goblin from its own slot, then again from a level 3 slot`() {
        // Given
        val fight = aRayWizardsFight()
        val key = "spell:srd52:spell/scorching-ray"
        val expected = listOf(
            castingOption(key, GOBLIN), castingOption(key, GOBLIN_2), castingOption(key, GOBLIN, slot = 3), castingOption(key, GOBLIN_2, slot = 3),
        )

        // When
        val actual = fight.castingOffered(key).filterNot { it.id.value.contains("|pick") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from its own level 2 slot it hurls three rays`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = aRayHitting(3) + aRayHitting(7) + aRayHitting(11)

        // When
        val actual = fight.orbed(casting(theRayAt(GOBLIN)), 15, 1, 2, 15, 3, 4, 15, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from a level 3 slot it hurls a fourth`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = aRayHitting(3) + aRayHitting(7) + aRayHitting(11) + aRayHitting(2)

        // When
        val actual = fight.orbed(casting(theRayAt(GOBLIN, slot = 3)), 15, 1, 2, 15, 3, 4, 15, 5, 6, 15, 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its three rays at the goblin of 10 are worth the share of it they likely take, less the level 2 slot`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = 3.3907999125000003

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theRayAt(GOBLIN_2)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `four rays at it from the level 3 slot are worth less, the goblin likely dropping either way`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = 3.20932486875

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theRayAt(GOBLIN_2, slot = 3)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `four rays at the goblin of 40 are worth more than three`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = 0.8786027249999999 to 1.11097861875

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theRayAt(GOBLIN))) to checkNotNull(fight.worthOfTheTurns(theRayAt(GOBLIN, slot = 3)))

        // Then
        assertEquals(expected.first, actual.first, 1e-9)
        assertEquals(expected.second, actual.second, 1e-9)
    }
}
