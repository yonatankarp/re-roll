package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Placement
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.Terrain
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.REARGUARD_LOOT
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// A fight as the state keeps it, and the event that begins one.

private val PLAYER = ActorId.PLAYER
private val GOBLIN = ActorId("goblin")
private val ROADSIDE = Encounter.Id("roadside")
private val ON_THE_ROAD = placed(16, 11, PLAYER to Square(2, 4), GOBLIN to Square(9, 4))

private val ROAD_GROUND = openGround(16, 11)

/** A fight's start on the road, with no way out and no loot unless the test says otherwise. */
private fun aStartOf(
    order: List<ActorId>,
    monsters: List<Actor> = emptyList(),
    placement: Placement = ON_THE_ROAD,
    terrain: Terrain = ROAD_GROUND,
    options: Encounter.Options = NO_WAY_OUT,
    loot: DndEncounter.Loot? = null,
) = DndEvent.CombatStarted(ROADSIDE, monsters, order, placement, terrain, options, loot, partyShare = null)

private fun aCombat(
    index: Int = 0,
    round: Int = 1,
    placement: Placement = ON_THE_ROAD,
    terrain: Terrain = ROAD_GROUND,
    options: Encounter.Options = NO_WAY_OUT,
    loot: DndEncounter.Loot? = null,
    calmRounds: Int = 0,
    moved: Map<ActorId, Int> = emptyMap(),
) = Combat(
    ROADSIDE, listOf(PLAYER, GOBLIN), index, round, placement, terrain, options, loot, calmRounds, moved,
    partyShare = null,
    emptyList(),
)

class CombatTest {
    @Test
    fun `a fight begun brings its monsters in after everyone already there, at the top of round 1`() {
        // Given
        val run = DndState(listOf(fighter(PLAYER)))
        val begun = aStartOf(listOf(GOBLIN, PLAYER), monsters = listOf(goblin(GOBLIN)))
        val expected = DndState(
            listOf(fighter(PLAYER), goblin(GOBLIN)),
            combat = Combat(
                ROADSIDE, listOf(GOBLIN, PLAYER), 0, 1, ON_THE_ROAD, ROAD_GROUND, NO_WAY_OUT, null, 0, emptyMap(), null,
                emptyList(),
            ),
        )

        // When
        val actual = run.after(begun)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is one of those in its order`() {
        // Given
        val expected = "Turn 2 is not one of the 2 in the order"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aCombat(index = 2) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's turn is never before the first`() {
        // Given
        val expected = "Turn -1 is not one of the 2 in the order"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aCombat(index = -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's rounds count from 1`() {
        // Given
        val expected = "A fight's rounds count from 1, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aCombat(round = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fights apart only in where someone stood are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(placement = placed(16, 11, PLAYER to Square(2, 5), GOBLIN to Square(9, 4)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in the size of their grid are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(placement = placed(17, 11, PLAYER to Square(2, 4), GOBLIN to Square(9, 4)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in whose turn it is are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(index = 1)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in their round are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(round = 2)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the same fight twice is the same and hashes alike`() {
        // Given
        val expected = aCombat().let { it to it.hashCode() }

        // When
        val actual = aCombat().let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `states apart only in a fight going on are not the same`() {
        // Given
        val expected = DndState(listOf(fighter(PLAYER), goblin(GOBLIN)))

        // When
        val actual = aFight(fighter(PLAYER), goblin(GOBLIN))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a fight has someone in it`() {
        // Given
        val expected = "A fight has someone in it"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            aStartOf(emptyList())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's start keeps its own copy of the order`() {
        // Given
        val order = mutableListOf(PLAYER, GOBLIN)
        val begun = aStartOf(order)
        val expected = listOf(PLAYER, GOBLIN)

        // When
        order.clear()
        val actual = begun.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fight starts apart only in where someone stood are not the same`() {
        // Given
        val expected = aStartOf(listOf(PLAYER))

        // When
        val actual = aStartOf(listOf(PLAYER), placement = placed(16, 11))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `an event about a creature keeps the fight going on`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN))
        val expected = fight.combat

        // When
        val actual = fight.after(damaged(GOBLIN, 3)).combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fights apart only in how they may end are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(options = Encounter.Options(true, false, false))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in their loot are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(loot = REARGUARD_LOOT)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in their calm rounds are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = aCombat(calmRounds = 1)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fight starts apart only in their loot are not the same`() {
        // Given
        val expected = aStartOf(listOf(PLAYER))

        // When
        val actual =
            aStartOf(listOf(PLAYER), loot = REARGUARD_LOOT)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fight starts apart only in how they may end are not the same`() {
        // Given
        val expected = aStartOf(listOf(PLAYER))

        // When
        val actual = aStartOf(listOf(PLAYER), options = Encounter.Options(true, true, false))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights weighed at different shares of the party's damage are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = Combat(
            expected.encounter, expected.order, expected.index, expected.round, expected.placement, expected.terrain,
            expected.options, expected.loot, expected.calmRounds, emptyMap(), PartyShare.of(0.15),
            emptyList(),
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights with different weapons lying about are not the same`() {
        // Given
        val expected = aCombat()

        // When
        val actual = Combat(
            expected.encounter, expected.order, expected.index, expected.round, expected.placement, expected.terrain,
            expected.options, expected.loot, expected.calmRounds, emptyMap(), null,
            listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER)),
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a fight begun keeps the share of the party's damage it was weighed at`() {
        // Given
        val share = PartyShare.of(0.6)
        val begun = DndEvent.CombatStarted(
            ROADSIDE, listOf(goblin(GOBLIN)), listOf(PLAYER, GOBLIN), ON_THE_ROAD, ROAD_GROUND, NO_WAY_OUT, null, share,
        )
        val expected = share

        // When
        val actual = DndState(listOf(fighter(PLAYER))).after(begun).combat?.partyShare

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's share of the party's damage holds as turns pass, creatures move and take damage`() {
        // Given
        val share = PartyShare.of(0.6)
        val begun = DndEvent.CombatStarted(
            ROADSIDE, listOf(goblin(GOBLIN)), listOf(PLAYER, GOBLIN), ON_THE_ROAD, ROAD_GROUND, NO_WAY_OUT, null, share,
        )
        val fight = DndState(listOf(fighter(PLAYER))).after(begun)
        val events = listOf(
            DndEvent.TurnAdvanced, DndEvent.Moved(GOBLIN, Square(8, 4), 5), damaged(PLAYER, 3), DndEvent.TurnAdvanced,
        )
        val expected = events.map { share }

        // When
        val actual = events.map { fight.after(it).combat?.partyShare }

        // Then
        assertEquals(expected, actual)
    }
}
