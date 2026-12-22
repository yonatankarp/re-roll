package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenMastering
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A walk's Opportunity Attacks come before the mover sets out, in the Initiative order. When an earlier one's Push
// moves the mover, a later one is made only if its attacker still has the mover within reach where it was pushed to.
// The goblin on 5,4 walks north to 5,1 on its turn, leaving the reach of the fighter south of it on 5,5 and then of the
// ally west of it on 4,4; a warhammer's Push sends it to 5,2, 10 feet from the ally. By MASTERY_RULES.

private val PLAYER = ActorId.PLAYER

/** The ally mastering the SRD weapon named [item], carrying only it. */
private fun anAllyMastering(item: String): Actor = anAlly().copy(
    build = fighterPregenMastering(item).built(),
    inventory = Actor.Inventory(listOf(srdItem(item)), emptyList()),
)

/** The goblin's walk to 5,1 past the fighter with [weapon] and [ally], on d20s and damage dice showing [faces]. */
private fun theGoblinWalkingAway(weapon: String, ally: Actor, vararg faces: Int, others: List<Pair<Actor, Square>> = emptyList()): Played =
    anArena(theFighterMastering(weapon) to Square(5, 5), ally to Square(4, 4), aGoblin() to Square(5, 4), *others.toTypedArray())
        .onTurnOf(GOBLIN)
        .played(DndFrame.Move(GOBLIN, Square(5, 1)), *faces, rules = MASTERY_RULES)

/** Who rolled an attack, in turn. */
private val Played.attackers: List<ActorId>
    get() = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.RollReported>()
        .filter { it.against is DndEvent.RollReported.Against.Attack }.map { it.actor }

class OpportunityAttackPushTest {
    @Test
    fun `the ally's opportunity attack is lost once the fighter's warhammer pushed the goblin out of its reach`() {
        // Given: the fighter's 18 hits, its damage dice 1s; the ally's 15 is never rolled
        val expected = listOf(PLAYER)

        // When
        val actual = theGoblinWalkingAway("warhammer", anAlly(), 18, 1, 1, 15).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's lost opportunity attack does not go to another goblin beside it`() {
        // Given: a second goblin on 3,4, beside the ally; the fighter's 18 hits, its damage dice 1s; the ally's 15 is never rolled
        val expected = listOf(PLAYER)

        // When
        val actual = theGoblinWalkingAway("warhammer", anAlly(), 18, 1, 1, 15, others = listOf(aGoblin(GOBLIN_2) to Square(3, 4))).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's glaive still reaches the goblin pushed 10 feet from it`() {
        // Given: the fighter's 18 hits, its damage dice 1s; the ally's 2 misses
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = theGoblinWalkingAway("warhammer", anAllyMastering("glaive"), 18, 1, 1, 2).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a club, which does not push, both opportunity attacks are made`() {
        // Given: the fighter's 18 hits, its damage dice 1s; the ally's 2 misses
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = theGoblinWalkingAway("club", anAlly(), 18, 1, 1, 2).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `when the warhammer misses, pushing nothing, both opportunity attacks are made`() {
        // Given: the fighter's 2 misses; the ally's 2 misses
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = theGoblinWalkingAway("warhammer", anAlly(), 2, 2).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin pushed out of the ally's reach still finishes its walk`() {
        // Given
        val expected = Square(5, 1)

        // When
        val actual = theGoblinWalkingAway("warhammer", anAlly(), 18, 1, 1, 15).state.combat?.placement?.positions?.get(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warhammer's opportunity attack pushes the goblin and marks it pushed`() {
        // Given: the goblin's turn
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4)).onTurnOf(GOBLIN)
        val expected = listOf(DndEvent.Moved(GOBLIN, Square(5, 2), 0), DndEvent.OncePerTurnUsed(GOBLIN, PUSHED))
            .map { Occurrence.Own(it) } to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warhammer's opportunity attack at a goblin on the grid's edge pushes nothing and marks nothing`() {
        // Given: the goblin's turn
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 1), aGoblin() to Square(5, 0)).onTurnOf(GOBLIN)
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's opportunity attack is lost on a goblin fleeing dissonant whispers once the warhammer pushed it out of its reach`() {
        // Given: on the fighter's turn the goblin flees from it (its forced flight, fledFrom) past the fighter and the
        // ally; the fighter's 18 hits, its damage dice 1s; the ally's 15 is never rolled
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(4, 4), aGoblin() to Square(5, 4))
        val expected = listOf(PLAYER)

        // When
        val actual = fight.played(DndFrame.FleeFrom(GOBLIN, PLAYER), 18, 1, 1, 15, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }
}
