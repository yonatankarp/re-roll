package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Pack Tactics: the SRD's wolf (Bite +4) has Advantage on an attack roll against a creature if one of its allies is
// within 5 feet of that creature and isn't Incapacitated. The wolf on 5,4 bites the fighter (Armor Class 19) on 5,5,
// a goblin warrior of the wolf's side standing where the test puts it. Advantage keeps the higher of two d20s.

private val PLAYER = ActorId.PLAYER
private val THE_WOLF = ActorId("wolf")
private val BITE = KnownAction.Id.Printed(0)

/** The wolf on [side], a party's as a summoned beast is, with [effects] given by the fighter. */
private fun aWolf(side: Actor.Side = Actor.Side.Enemy, effects: List<Condition> = emptyList()) = Actor(
    THE_WOLF, side, 11, 0, Actor.DeathSaves(0, 0), effects.map { given(it, by = PLAYER) }, Actor.Exhaustion.of(0),
    Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null,
    heroicInspiration = false, monster = Monster.Id(SRD_WOLF),
)

/** The wolf on 5,4 and the fighter on 5,5, with [others] where they stand. */
private fun theWolfAtTheFighter(vararg others: Pair<Actor, Square>, wolf: Actor = aWolf()): DndState =
    anArena(wolf to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), *others)

private fun DndState.bitten(vararg faces: Int): Attacked = attacked(this, THE_WOLF, BITE, PLAYER, *faces)

private val BITTEN_WITH_ADVANTAGE = Attacked(listOf(reported(THE_WOLF, BITE, 15, 19, PLAYER, 19, A_HIT, setAside = 3)), listOf(3, 15))

private val BITTEN_PLAINLY = Attacked(listOf(reported(THE_WOLF, BITE, 3, 7, PLAYER, 19, A_MISS)), listOf(3))

class PackTacticsTest {
    @Test
    fun `a wolf bites the fighter with advantage while a goblin of its side stands beside the fighter`() {
        // Given
        val expected = BITTEN_WITH_ADVANTAGE

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(4, 5)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while the goblin beside the fighter is incapacitated`() {
        // Given
        val goblin = aGoblin(effects = listOf(given(Condition.Incapacitated, by = PLAYER)))
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(goblin to Square(4, 5)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while the goblin beside the fighter is at 0 hit points`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin(hp = 0) to Square(4, 5)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while its goblin stands 10 feet from the fighter`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(5, 7)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while its goblin is in the fight with no square`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(4, 5)).withoutSquare(GOBLIN).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while only the fighter's own ally stands beside the fighter`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(anAlly() to Square(4, 5)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior without pack tactics attacks the fighter plainly while another goblin stands beside the fighter`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(GOBLIN_2) to Square(4, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS)), listOf(3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned wolf bites the fighter with one d20, its disadvantage cancelling the advantage of the goblin beside`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(4, 5), wolf = aWolf(effects = listOf(Condition.Poisoned))).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf of the party bites a goblin with advantage while the fighter stands beside the goblin`() {
        // Given
        val fight = anArena(aWolf(Actor.Side.Party) to Square(5, 4), aGoblin() to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(4, 5))
        val expected = Attacked(listOf(reported(THE_WOLF, BITE, 15, 19, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = attacked(fight, THE_WOLF, BITE, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf biting the goblin of its own side alone has no advantage from that goblin`() {
        // Given
        val fight = anArena(aWolf() to Square(5, 4), aGoblin() to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(9, 9))
        val expected = Attacked(listOf(reported(THE_WOLF, BITE, 3, 7, GOBLIN, 15, A_MISS)), listOf(3))

        // When
        val actual = attacked(fight, THE_WOLF, BITE, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a judge of the fight takes the wolf's bite at the fighter to be likely made with advantage while a goblin stands beside the fighter`() {
        // Given
        val fight = theWolfAtTheFighter(aGoblin() to Square(4, 5))
        val wolf = fight.actors.getValue(THE_WOLF)
        val bite = wolf.knownActions(ARENA_RULEBOOK).single { it.id == BITE }
        val expected = Edge.Advantage

        // When
        val actual = fight.likelyEdge(wolf, fight.actors.getValue(PLAYER), bite, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while its goblin stands beside the wolf but 10 feet from the fighter`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(5, 3)).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wolf bites the fighter plainly while the fighter has no square, wherever its goblin stands`() {
        // Given
        val expected = BITTEN_PLAINLY

        // When
        val actual = theWolfAtTheFighter(aGoblin() to Square(9, 9)).withoutSquare(PLAYER).bitten(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a wolf's form bites the fighter with advantage while another goblin stands beside the fighter`() {
        // Given
        val inAWolfsForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_WOLF), emptySet())),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = anArena(
            aGoblin(effects = listOf(inAWolfsForm)) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5),
            aGoblin(GOBLIN_2) to Square(4, 5),
        )
        val expected = Attacked(listOf(reported(GOBLIN, BITE, 15, 19, PLAYER, 19, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = attacked(fight, GOBLIN, BITE, PLAYER, 3, 15)

        // Then
        assertEquals(expected, actual)
    }
}
