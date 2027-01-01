package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road, on the seed that has the fighter alone win its Initiative on a 14 over the goblins' 9 and 3
// and stand on the party's first start, 2,4. A member of the party set apart is not in it, while another member is;
// with every member apart, they fight it all the same, as no one else is there to.

private val PLAYER = ActorId.PLAYER

/** The fighter pregen and its ally, a fighter too, with [ally] in its place. */
private fun theFighterAndItsAlly(ally: Actor = aCompanion(ALLY)) = aRunAs(SRD_FIGHTER).joinedBy(ally)

/** Who is in the fight's order and where each one stands. */
private fun DndState.orderAndPlaces() = Pair(combat?.order, combat?.placement?.positions)

/** The fight on the road begun on the seed named above. */
private fun DndState.onTheRoad() = fighting(ROADSIDE_FIGHT, "start-0")

private val THE_GOBLINS_PLACES = arrayOf(ROADSIDE_GOBLIN_1 to Square(9, 4), ROADSIDE_GOBLIN_2 to Square(9, 6))

class ApartFromFightsTest {
    @Test
    fun `an ally set apart is neither in the fight's order nor on its map`() {
        // Given
        val expected = Pair(listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), mapOf(PLAYER to Square(2, 4), *THE_GOBLINS_PLACES))

        // When
        val actual = theFighterAndItsAlly().withApart(ALLY).onTheRoad().orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player's character set apart its ally fights in its place`() {
        // Given
        val expected = Pair(listOf(ALLY, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), mapOf(ALLY to Square(2, 4), *THE_GOBLINS_PLACES))

        // When
        val actual = theFighterAndItsAlly().withApart(PLAYER).onTheRoad().orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player's character set apart the fight goes on with the ally's turn`() {
        // Given
        val expected = ALLY

        // When
        val actual = THE_RULES.nextDecision(theFighterAndItsAlly().withApart(PLAYER).onTheRoad())?.actor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every member set apart they all fight, as if none were`() {
        // Given
        val expected = Pair(listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), mapOf(PLAYER to Square(2, 4), *THE_GOBLINS_PLACES))

        // When
        val actual = aRunAs(SRD_FIGHTER).withApart(PLAYER).onTheRoad().orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally apart while the rest is dead is fielded alone`() {
        // Given
        val dead = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) }
        val expected = listOf(ALLY, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2)

        // When
        val actual = dead.joinedBy(aCompanion(ALLY)).withApart(ALLY).onTheRoad().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the story left on an ally apart waits for its own next fight`() {
        // Given
        val onTheAlly = PendingCondition(ALLY, Condition.Poisoned)
        val run = theFighterAndItsAlly().afterAll(
            DndEvent.ConditionPending(PendingCondition(PLAYER, Condition.Poisoned)),
            DndEvent.ConditionPending(onTheAlly),
        ).withApart(ALLY)
        val expected = listOf(onTheAlly)

        // When
        val actual = run.onTheRoad().pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally stable at 0 hit points apart does not get up after a fight it was not in`() {
        // Given
        val run = theFighterAndItsAlly(aCompanion(ALLY, hp = 0).copy(deathSaves = Actor.DeathSaves.Stable)).withApart(ALLY)
        val expected = 0

        // When
        val actual = run.onTheRoad().afterAll(DndEvent.CombatEnded).actors.getValue(ALLY).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the share of damage leans on no player set apart, only on the ally in the fight`() {
        // Given: alone at its full 12 Hit Points the fighter takes 0.705 of the damage on this seed
        val run = theFighterAndItsAlly().withPlayer { it.copy(hp = 2) }.withApart(PLAYER)
        val expected = PartyShare.of(0.705)

        // When
        val actual = run.onTheRoad().combat?.partyShare

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the story left on a dead ally is dropped as the fight starts`() {
        // Given
        val dead = aCompanion(ALLY, hp = 0).copy(deathSaves = Actor.DeathSaves(0, 3))
        val run = theFighterAndItsAlly(dead).afterAll(DndEvent.ConditionPending(PendingCondition(ALLY, Condition.Poisoned)))
        val expected = emptyList<PendingCondition>()

        // When
        val actual = run.onTheRoad().pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally set apart lends a fighter low on hit points none of its own, as if it fought alone`() {
        // Given: the fighter alone at 2 Hit Points, which the party leans on
        val expected = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 2) }.onTheRoad().combat?.partyShare

        // When
        val actual = theFighterAndItsAlly().withPlayer { it.copy(hp = 2) }.withApart(ALLY).onTheRoad().combat?.partyShare

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the fighter and its ally both set apart they both fight, as if neither were`() {
        // Given
        val expected = theFighterAndItsAlly().onTheRoad().orderAndPlaces()

        // When
        val actual = theFighterAndItsAlly().withApart(PLAYER).withApart(ALLY).onTheRoad().orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the story left on an ally apart is used up by a fight it is in, everyone being apart`() {
        // Given
        val run = theFighterAndItsAlly().afterAll(DndEvent.ConditionPending(PendingCondition(ALLY, Condition.Poisoned)))
            .withApart(PLAYER).withApart(ALLY)
        val expected = emptyList<PendingCondition>()

        // When
        val actual = run.onTheRoad().pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally set apart keeps its failed death saves after a fight it was not in`() {
        // Given
        val expected = Actor.DeathSaves(0, 1)
        val run = theFighterAndItsAlly(aCompanion(ALLY, hp = 0).copy(deathSaves = expected)).withApart(ALLY)

        // When
        val actual = run.onTheRoad().afterAll(DndEvent.CombatEnded).actors.getValue(ALLY).deathSaves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally set apart keeps its concentration after a fight it was not in`() {
        // Given
        val expected = ActiveEffect.Source.of("spell:srd52:spell/bless")
        val run = theFighterAndItsAlly(aCompanion(ALLY).copy(concentratingOn = expected)).withApart(ALLY)

        // When
        val actual = run.onTheRoad().afterAll(DndEvent.CombatEnded).actors.getValue(ALLY).concentratingOn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the story left on an ally both dead and set apart is dropped as the fight starts`() {
        // Given
        val dead = aCompanion(ALLY, hp = 0).copy(deathSaves = Actor.DeathSaves(0, 3))
        val run = theFighterAndItsAlly(dead).afterAll(DndEvent.ConditionPending(PendingCondition(ALLY, Condition.Poisoned))).withApart(ALLY)
        val expected = emptyList<PendingCondition>()

        // When
        val actual = run.onTheRoad().pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally set apart keeps its effects after a fight it was not in`() {
        // Given
        val expected = listOf(ActiveEffect(ActiveEffect.Source.of("test:knocked-down"), PLAYER, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded))
        val run = theFighterAndItsAlly(aCompanion(ALLY).copy(effects = expected)).withApart(ALLY)

        // When
        val actual = run.onTheRoad().afterAll(DndEvent.CombatEnded).actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every member set apart one stable at 0 hit points gets up after the fight they all fought`() {
        // Given
        val run = theFighterAndItsAlly(aCompanion(ALLY, hp = 0).copy(deathSaves = Actor.DeathSaves.Stable)).withApart(PLAYER).withApart(ALLY)
        val expected = 1

        // When
        val actual = run.onTheRoad().afterAll(DndEvent.CombatEnded).actors.getValue(ALLY).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the share of damage leans on a fighter low on hit points as if no one were apart, everyone being apart`() {
        // Given: the fighter at 2 Hit Points and its ally in the fight, as with no one apart
        val expected = PartyShare.of(0.47)

        // When
        val actual = theFighterAndItsAlly().withPlayer { it.copy(hp = 2) }.withApart(PLAYER).withApart(ALLY).onTheRoad().combat?.partyShare

        // Then
        assertEquals(expected, actual)
    }
}
