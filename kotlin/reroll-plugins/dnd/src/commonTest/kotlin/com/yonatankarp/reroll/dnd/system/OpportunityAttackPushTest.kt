package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenMastering
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A walk's Opportunity Attacks come before the mover sets out, in the order the walk leaves each reach, each provoked
// from the square it sets out from. When an earlier one's Push moves the mover off that square, every later one is lost,
// wherever the mover stands (weaker than printed when a later attacker still reaches it). The goblin on 5,4 walks north to 5,1 on its turn, leaving the
// reach of the fighter south of it on 5,5 and then of the ally west of it on 4,4; a warhammer's Push sends it to 5,2,
// 10 feet from the ally. By MASTERY_RULES.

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

/** The goblin on 5,5 walking east to 7,5 past the fighter's glaive on 4,3 and [ally] on 5,6, on dice showing [faces]. */
private fun theGoblinWalkingEast(ally: Actor, vararg faces: Int): Played =
    anArena(theFighterMastering("glaive") to Square(4, 3), ally to Square(5, 6), aGoblin() to Square(5, 5))
        .onTurnOf(GOBLIN)
        .played(DndFrame.Move(GOBLIN, Square(7, 5)), *faces, rules = MASTERY_RULES)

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
    fun `the ally's glaive attack is lost on the goblin pushed 10 feet from it, though it still reaches it`() {
        // Given: the fighter's 18 hits, its damage dice 1s; the ally's 2 is never rolled. Weaker than printed: the walk
        // going on from 5,2 to 5,1 would leave the glaive's reach (shortcut until #332)
        val expected = listOf(PLAYER)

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
    fun `the warhammer's opportunity attack pushes the goblin`() {
        // Given: the goblin's turn
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4)).onTurnOf(GOBLIN)
        val expected = listOf(Occurrence.Own(DndEvent.Moved(GOBLIN, Square(5, 2), 0, path = through("5,4 5,3 5,2")))) to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.masteryOfTheHit(swinging("warhammer"), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warhammer's opportunity attack at a goblin on the grid's edge pushes nothing`() {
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

    @Test
    fun `the ally's opportunity attack is lost on a goblin whose walk enters its reach from outside, once pushed out of it`() {
        // Given: the ally on 2,3, 15 feet from the goblin and from 5,2; the goblin walks west to 0,4, through the
        // ally's reach; the fighter's 18 hits, its damage dice 1s; the ally's 15 is never rolled
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(2, 3), aGoblin() to Square(5, 4))
            .onTurnOf(GOBLIN)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.played(DndFrame.Move(GOBLIN, Square(0, 4)), 18, 1, 1, 15, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's opportunity attack is lost on a goblin that set out one square beyond its reach, once pushed out of it`() {
        // Given: the ally on 3,3, 10 feet from the goblin's 5,4 and from 5,2; the goblin walks west to 0,4, through the
        // ally's reach; the fighter's 18 hits, its damage dice 1s; the ally's 15 is never rolled
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(3, 3), aGoblin() to Square(5, 4))
            .onTurnOf(GOBLIN)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.played(DndFrame.Move(GOBLIN, Square(0, 4)), 18, 1, 1, 15, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's opportunity attack is made at a goblin whose walk enters its reach from outside, when the warhammer misses`() {
        // Given: the ally on 2,3, 15 feet from the goblin; the goblin walks west to 0,4, through the ally's reach, as a
        // wall along row 5 leaves it no way round within its speed; the fighter's 2 misses; the ally's 2 misses
        val walls = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(it, 5) }.toTypedArray())
        val fight = anArena(
            theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(2, 3), aGoblin() to Square(5, 4),
            terrain = terrainOf(walls),
        ).onTurnOf(GOBLIN)
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = fight.played(DndFrame.Move(GOBLIN, Square(0, 4)), 2, 2, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later walk the same turn through the ally's reach is attacked, the push on the first walk long done`() {
        // Given: the goblin's walk north to 5,3 out of the fighter's reach, pushed to 5,2 by its 18 and 1s, then a
        // walk from 5,3 west to 0,3 through the reach of the ally on 2,2, as a wall along row 4 leaves it no way round
        // within its speed; the ally's 2 misses
        val walls = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(it, 4) }.toTypedArray())
        val walked = anArena(
            theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(2, 2), aGoblin() to Square(5, 4),
            terrain = terrainOf(walls),
        ).onTurnOf(GOBLIN)
            .played(DndFrame.Move(GOBLIN, Square(5, 3)), 18, 1, 1, rules = MASTERY_RULES).state
        val expected = listOf(ALLY)

        // When
        val actual = walked.played(DndFrame.Move(GOBLIN, Square(0, 3)), 2, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the walk's opportunity attacks are provoked from the square the goblin sets out from`() {
        // Given
        val fight = anArena(theFighterMastering("warhammer") to Square(5, 5), anAlly() to Square(4, 4), aGoblin() to Square(5, 4))
            .onTurnOf(GOBLIN)
        val expected = listOf(PLAYER, ALLY).map { Triple(it, true, Square(5, 4)) }

        // When
        val actual = MASTERY_RULES.runFrame(DndFrame.Move(GOBLIN, Square(5, 1)), fight, noDice()).next
            .filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.filterIsInstance<DndFrame.AttackRoll>()
            .map { Triple(it.attacker, it.opportunity, it.provokedFrom) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the walk's opportunity attacks come in the order it leaves each reach, not the initiative order`() {
        // Given: the goblin on 5,5 walks east to 7,5 by 6,4, leaving the reach of the ally on 5,6 on its first step and
        // that of the fighter's glaive on 4,3, earlier in the Initiative order, on its second; the ally's 2 misses, the
        // fighter's 2 misses
        val expected = listOf(ALLY, PLAYER)

        // When
        val actual = theGoblinWalkingEast(anAllyMastering("warhammer"), 2, 2).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glaive's opportunity attack is lost once the ally's warhammer, whose reach the walk leaves first, pushed the goblin`() {
        // Given: the ally's 18 hits, its damage dice 1s, pushing the goblin to 5,3; the fighter's 15 is never rolled
        val expected = listOf(ALLY)

        // When
        val actual = theGoblinWalkingEast(anAllyMastering("warhammer"), 18, 1, 1, 15).attackers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk that leaves a reach, comes back into it and leaves again is attacked from that reach at its first leaving`() {
        // Given: a wall on 4,5 and rough ground on 3,4 send the goblin on 4,6 to 4,3 by 3,5 and 4,4: out of the reach of
        // the ally on 5,5 on its first step, out of that of the fighter on 2,5, earlier in the Initiative order, on its
        // second, and back into the ally's reach to leave it again on its third, the only way with the 15 feet it has
        // left; the ally's 2 misses, the fighter's 2 misses
        val map = List(30) { ".".repeat(30) }.marked('#', Square(4, 5)).marked('~', Square(3, 4))
        val fight = anArena(theFighterMastering("club") to Square(2, 5), anAlly() to Square(5, 5), aGoblin() to Square(4, 6), terrain = terrainOf(map))
            .onTurnOf(GOBLIN).standing(GOBLIN, Square(4, 6), moved = 15)
        val expected = listOf(ALLY, PLAYER)

        // When
        val actual = fight.played(DndFrame.Move(GOBLIN, Square(4, 3)), 2, 2, rules = MASTERY_RULES).attackers

        // Then
        assertEquals(expected, actual)
    }
}
