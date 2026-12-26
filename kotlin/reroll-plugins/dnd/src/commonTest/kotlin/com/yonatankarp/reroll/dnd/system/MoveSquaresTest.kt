package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a creature can move on its turn: as far as its speed less what it has moved, round walls and the creatures it
// can't pass, never stopping where another stands. Every expected list is the rules' own, square by square.

private val PLAYER = ActorId.PLAYER

private fun theFighterAt2x4(change: (Actor) -> Actor = { it }): DndState = aRoadsideFight().withPlayer(change)

private fun having(vararg conditions: Condition): (Actor) -> Actor =
    { it.copy(effects = conditions.map(::conditioned)) }

class MoveSquaresTest {
    @Test
    fun `the fighter can go 30 feet from the party's start, round the pines and the goblins`() {
        // Given
        val expected = FROM_THE_PARTY_START

        // When
        val actual = theFighterAt2x4().reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `brambles cost double and pines can't be entered`() {
        // Given
        val expected = FROM_BY_THE_BRAMBLES

        // When
        val actual = aRoadsideFight().standing(PLAYER, Square(10, 2)).disengaged().reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin moves at its stat block's speed`() {
        // Given
        val expected = A_GOBLIN_FROM_ITS_START

        // When
        val actual = aRoadsideFight().reachesOf(ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone creature crawls at double the cost`() {
        // Given
        val expected = PRONE_FROM_THE_PARTY_START

        // When
        val actual = theFighterAt2x4(having(Condition.Prone)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `feet already moved this turn are not to be moved again`() {
        // Given
        val expected = WITH_20_FEET_MOVED

        // When
        val actual = aRoadsideFight().standing(PLAYER, Square(2, 4), moved = 20).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that has moved its whole speed goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aRoadsideFight().standing(PLAYER, Square(2, 4), moved = 30).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled creature goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theFighterAt2x4(having(Condition.Grappled)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained creature goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theFighterAt2x4(having(Condition.Restrained)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned creature goes nowhere`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theFighterAt2x4(having(Condition.Stunned)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened creature won't end a move nearer what frightens it`() {
        // Given
        val expected = FRIGHTENED_OF_THE_FIRST_GOBLIN

        // When
        val actual = theFighterAt2x4 { it.copy(effects = listOf(fearOf(ROADSIDE_GOBLIN_1))) }.reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fear of a dead creature holds nobody back`() {
        // Given
        val dead = theFighterAt2x4 { it.copy(effects = listOf(fearOf(ROADSIDE_GOBLIN_1))) }.let { fight ->
            DndState(
                fight.actors.values.map { if (it.id == ROADSIDE_GOBLIN_1) it.copy(hp = 0) else it },
                fight.gold, fight.difficulty, fight.combat,
            )
        }
        val expected = FROM_THE_PARTY_START

        // When
        val actual = dead.reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature walks through an ally but can't stop there`() {
        // Given
        val expected = PAST_AN_ALLY

        // When
        val actual = aField(fighter(ALLY) to Square(4, 6)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature walks through a dying ally but can't stop there`() {
        // Given
        val expected = PAST_AN_ALLY

        // When
        val actual = aField(fighter(ALLY, hp = 0) to Square(4, 6)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe standing in the way must be walked round`() {
        // Given
        val expected = PAST_A_FOE

        // When
        val actual = aField(goblin(ActorId("foe")) to Square(4, 6)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead foe's square is open ground`() {
        // Given
        val expected = PAST_A_DEAD_FOE

        // When
        val actual = aField(goblin(ActorId("foe"), hp = 0) to Square(4, 6)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned foe can be walked through as difficult terrain but not stopped on`() {
        // Given
        val stunned = goblin(ActorId("foe")).copy(effects = listOf(conditioned(Condition.Stunned)))
        val expected = PAST_A_STUNNED_FOE

        // When
        val actual = aField(stunned to Square(4, 6)).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature walled in by foes goes nowhere`() {
        // Given
        val foes = listOf(3 to 6, 4 to 6, 5 to 6, 3 to 7, 5 to 7, 3 to 8, 4 to 8, 5 to 8)
            .mapIndexed { n, (x, y) -> goblin(ActorId("foe-$n")) to Square(x, y) }
        val expected = emptyList<String>()

        // When
        val actual = aField(*foes.toTypedArray()).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature walks through a wall of allies`() {
        // Given
        val allies =
            listOf(3 to 6, 4 to 6, 5 to 6).mapIndexed { n, (x, y) -> fighter(ActorId("ally-$n")) to Square(x, y) }
        val expected = WALLED_BY_ALLIES

        // When
        val actual = aField(*allies.toTypedArray()).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature walks through stunned foes as through difficult terrain`() {
        // Given
        val ring = listOf(3 to 6, 4 to 6, 5 to 6, 3 to 7, 5 to 7, 3 to 8, 4 to 8, 5 to 8)
        val stunned = ring.mapIndexed { n, (x, y) ->
            goblin(ActorId("foe-$n")).copy(effects = listOf(conditioned(Condition.Stunned))) to Square(x, y)
        }
        val expected = THROUGH_STUNNED_FOES

        // When
        val actual = aField(*stunned.toTypedArray()).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walks through dying party members as through difficult terrain`() {
        // Given
        val dying = listOf(1 to 0, 0 to 1, 1 to 1)
            .mapIndexed { n, (x, y) -> fighter(ActorId("dying-$n"), hp = 0) to Square(x, y) }
        val expected = A_GOBLIN_PAST_THE_DYING

        // When
        val actual = aField(*dying.toTypedArray()).reachesOf(ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hemmed in by party members standing goes nowhere`() {
        // Given
        val standing =
            listOf(1 to 0, 0 to 1, 1 to 1).mapIndexed { n, (x, y) -> fighter(ActorId("ally-$n")) to Square(x, y) }
        val expected = emptyList<String>()

        // When
        val actual = aField(*standing.toTypedArray()).reachesOf(ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }
}
