package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Scorching Ray's rays hurled at one target or at several, each ray at the foe the player picks for it: the wizard at
// level 5 (+6 to hit) knowing it alone, on 5,5, goblins of 40 Hit Points on 5,1 and of 10 on 9,1, an ally on 6,5.

private val THE_RAY: KnownAction.Id = KnownAction.Id.Cast(SCORCHING_RAY.id)
private const val KEY = "spell:srd52:spell/scorching-ray"

private fun theRaysSpread(rays: Int, slot: Int? = null): TurnChoice.Cast =
    TurnChoice.Cast(SCORCHING_RAY.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(rays)), slot?.let(Spell.Level::of))

private fun aRayWizard() = aWizardOnlyKnowing(SCORCHING_RAY, 5, 40)

private fun aRayWizardsFight() = anArena(
    aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1), anAlly() to Square(6, 5),
)

private val HURLED = DndFrame.CastAt(ActorId.PLAYER, SCORCHING_RAY.id, null, listOf(GOBLIN_2, GOBLIN, GOBLIN))

private fun theRaysPicked(picked: List<ActorId>, rays: Int = 3, slot: Int? = null) = PickTargets(
    ActorId.PLAYER, Picking.OfSpell(SCORCHING_RAY.id, slot?.let(Spell.Level::of)),
    listOf(PickTargets.Candidate(GOBLIN, 40), PickTargets.Candidate(GOBLIN_2, 10)), rays, darts = true, picked,
)

/** A ray's attack roll at [target], a natural 15, and the [damage] it deals. */
private fun aRayHitting(target: ActorId, damage: Int): List<Occurrence<DndEvent>> = listOf(
    reported(ActorId.PLAYER, THE_RAY, 15, 21, target, 15, AttackOutcome.Hit(critical = false)),
    Occurrence.Own(DndEvent.Damaged(target, damage, critical = false, massive = false, type = DamageType.Fire)),
)

class ScorchingRaySpreadTest {
    @Test
    fun `beside each goblin it is offered spread one ray at a time, from its own slot and from a level 3 slot`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = listOf(
            Option(Option.Id("$KEY|pick"), "$KEY: choose where 3 go"),
            Option(Option.Id("$KEY|pick|3"), "$KEY: choose where 4 go (level 3 slot)"),
        )

        // When
        val actual = fight.castingOffered(KEY).filter { it.id.value.contains("|pick") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spread offers come after those at each goblin`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = listOf(
            castingOption(KEY, GOBLIN), castingOption(KEY, GOBLIN_2), castingOption(KEY, GOBLIN, slot = 3), castingOption(KEY, GOBLIN_2, slot = 3),
            Option(Option.Id("$KEY|pick"), "$KEY: choose where 3 go"),
            Option(Option.Id("$KEY|pick|3"), "$KEY: choose where 4 go (level 3 slot)"),
        )

        // When
        val actual = fight.castingOffered(KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beyond the rays' 120 feet is not among those a ray may go at`() {
        // Given
        val fight = anArena(
            aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
            aGoblin(GOBLIN_3) to Square(5, 35), terrain = openGround(40, 40),
        )
        val expected = theRaysPicked(emptyList())

        // When
        val actual = fight.played(DndFrame.ChooseTargets(ActorId.PLAYER, SCORCHING_RAY.id, null, emptyList())).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind Total Cover is not among those a ray may go at`() {
        // Given
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..10).map { Square(10, it) }.toTypedArray())
        val fight = anArena(
            aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
            aGoblin(GOBLIN_3) to Square(12, 5), terrain = terrainOf(wall),
        )
        val expected = theRaysPicked(emptyList())

        // When
        val actual = fight.played(DndFrame.ChooseTargets(ActorId.PLAYER, SCORCHING_RAY.id, null, emptyList())).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two rays at the same goblin stay two as the next is asked for`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = theRaysPicked(listOf(GOBLIN_2, GOBLIN_2))

        // When
        val actual = fight.played(DndFrame.ChooseTargets(ActorId.PLAYER, SCORCHING_RAY.id, null, listOf(GOBLIN_2, GOBLIN_2))).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one goblin in reach its rays are not offered spread`() {
        // Given
        val fight = anArena(aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 1))

        // When
        val actual = fight.castingOffered(KEY).filter { it.id.value.contains("|pick") }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a spell attack of one beam is not offered spread`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))

        // When
        val actual = fight.castingOffered("spell:srd52:spell/chromatic-orb").filter { it.id.value.contains("|pick") }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `spreading them asks where the first of three rays goes, at either goblin but not the ally, and spends nothing`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = Played(emptyList(), fight, theRaysPicked(emptyList()))

        // When
        val actual = fight.played(DndFrame.TakeAction(ActorId.PLAYER, theRaysSpread(3)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from a level 3 slot there are four rays to aim`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = theRaysPicked(emptyList(), rays = 4, slot = 3)

        // When
        val actual = fight.played(DndFrame.TakeAction(ActorId.PLAYER, theRaysSpread(4, slot = 3))).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ray may go at the goblin already aimed at again`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = DndFrame.ChooseTargets(ActorId.PLAYER, SCORCHING_RAY.id, null, listOf(GOBLIN_2, GOBLIN_2))

        // When
        val actual = theRaysPicked(listOf(GOBLIN_2)).answered(PickTargets.adding(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rays can't be hurled until every one is aimed`() {
        // Given
        val asked = theRaysPicked(listOf(GOBLIN_2, GOBLIN))

        // When
        val actual = asked.options.none { it.id == PickTargets.CAST }

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a ray can't be aimed at the ally`() {
        // Given
        val asked = theRaysPicked(emptyList())

        // When / Then
        assertFailsWith<Refusal> { asked.answered(PickTargets.adding(ALLY)) }
    }

    @Test
    fun `hurled, each ray rolls at its own goblin in the order picked`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = aRayHitting(GOBLIN_2, 3) + aRayHitting(GOBLIN, 7) + aRayHitting(GOBLIN, 11)

        // When
        val actual = fight.orbed(HURLED, 15, 1, 2, 15, 3, 4, 15, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hurled, they spend the level 2 slot and the action`() {
        // Given
        val fight = aRayWizardsFight()
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(2))

        // When
        val actual = fight.played(HURLED, 15, 1, 2, 15, 3, 4, 15, 5, 6).events
            .filter { (it as? Occurrence.Own)?.event.let { e -> e is DndEvent.BudgetSpent || e is DndEvent.ResourceSpent } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hurled from a level 3 slot, they spend that slot`() {
        // Given
        val fight = aRayWizardsFight()
        val hurled = DndFrame.CastAt(ActorId.PLAYER, SCORCHING_RAY.id, Spell.Level.of(3), listOf(GOBLIN_2, GOBLIN, GOBLIN, GOBLIN))
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(3))

        // When
        val actual = fight.played(hurled, 15, 1, 2, 15, 3, 4, 15, 5, 6, 15, 1, 1).events
            .filter { (it as? Occurrence.Own)?.event.let { e -> e is DndEvent.BudgetSpent || e is DndEvent.ResourceSpent } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's judge leaves spreading them to the player, weighing it as nothing`() {
        // Given
        val fight = aRayWizardsFight()

        // When
        val actual = fight.worthOfTheTurns(theRaysSpread(3))

        // Then
        assertNull(actual)
    }

    @Test
    fun `asked where a ray goes, the rules turn back to the turn's choice`() {
        // Given
        val fight = aRayWizardsFight()
        val asked = fight.askedBy(DndFrame.ChooseTargets(ActorId.PLAYER, SCORCHING_RAY.id, null, emptyList()))

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice())

        // Then
        assertEquals(PickTargets.BACK.id, actual)
    }
}
