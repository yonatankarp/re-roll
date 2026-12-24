package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight wholly underwater as it starts: every square deep water, the fighter (Constitution 15) and each goblin that
// breathes only air (Constitution 10) holding its breath, and no stat block water harms fielded; and a goblin arriving
// later holding its breath from its round.

private val PLAYER = ActorId.PLAYER

/** What starting [encounter] in a run as the fighter gives. */
private fun started(encounter: DndEncounter): List<Occurrence<DndEvent>> {
    val state = aRunAs(SRD_FIGHTER, WATER_RULES)
    return WATER_RULES.startEncounter(encounter, NO_WAY_OUT, state, seeded("reef")).events
}

private fun List<Occurrence<DndEvent>>.combatStarted(): DndEvent.CombatStarted =
    mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.CombatStarted }.single()

class UnderwaterStartTest {
    @Test
    fun `an underwater fight starts the fighter holding its breath for thirty rounds`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, breathUntil(PLAYER, 31)))

        // When
        val actual = started(theReef(GILLED_GOBLIN)).mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.EffectAdded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an underwater fight fields a goblin holding its breath for ten rounds`() {
        // Given
        val goblin = ActorId("reef:goblin-warrior-1")
        val expected = listOf(breathUntil(goblin, 11))

        // When
        val actual = started(theReef(GOBLIN_WARRIOR)).combatStarted().monsters.single().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an underwater fight fields a goblin that breathes water holding no breath`() {
        // Given
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = started(theReef(GILLED_GOBLIN)).combatStarted().monsters.single().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an underwater fight is fought on deep water on every square`() {
        // Given
        val fight = started(theReef(GILLED_GOBLIN)).combatStarted()
        val grid = fight.terrain.grid
        val expected = (0 until grid.width).flatMap { x -> (0 until grid.height).map { y -> Square(x, y) } }.toSet()

        // When
        val actual = fight.terrain.deep

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an underwater fight is told underwater`() {
        // Given
        val expected = true

        // When
        val actual = started(theReef(GILLED_GOBLIN)).combatStarted().underwater

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an underwater fight does not field a goblin that water harms`() {
        // Given
        val expected = listOf(ActorId("reef:gilled-goblin-1"))

        // When
        val actual = started(theReef(GILLED_GOBLIN, WATER_SHY_GOBLIN)).combatStarted().monsters.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water a fight fields a goblin that water harms holding no breath`() {
        // Given
        val expected = listOf(ActorId("reef:water-shy-goblin-1") to emptyList<ActiveEffect>())

        // When
        val actual = started(theReef(WATER_SHY_GOBLIN, underwater = false)).combatStarted().monsters.map { it.id to it.effects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin arriving underwater in round 3 holds its breath until its turn in round 13`() {
        // Given
        val arriving = ActorId("reef:goblin-warrior-2")
        val plan = FightPlan(listOf(FightPlan.Arrival(Arrives.Round(3), arriving, Monster.Id(GOBLIN_WARRIOR), Square(9, 9))), emptyMap(), emptyList())
        val fight = anUnderwaterArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 6), round = 3, plan = plan)
        val expected = listOf(breathUntil(arriving, 13))

        // When
        val actual = fight.arrivingAsTheRoundBegins(2, WATER_RULEBOOK).filterIsInstance<DndEvent.MonstersArrived>()
            .single().monsters.single().effects

        // Then
        assertEquals(expected, actual)
    }
}
