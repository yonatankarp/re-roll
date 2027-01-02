package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action that fills an emanation (the howler, HowlerFixture): every creature within its feet of the
// howler, but the howler itself, saves, wherever it is aimed. The howler on 10,10, its turn, first in the Initiative
// order; the others in the order given.

private val HOWLER = ActorId("howler")
private val PLAYER = ActorId.PLAYER
private val HOWL = KnownAction.Id.Printed(0)
private val VISAGE = KnownAction.Id.Printed(1)
private val CORNER_GOBLIN = ActorId("goblin-corner")
private val FAR_GOBLIN = ActorId("goblin-far")

/** The howler on 10,10 and [others] each on its square, in that Initiative order, on [terrain]. */
private fun theHowlerAmong(vararg others: Pair<Actor, Square>, terrain: Terrain = openGround(30, 30)): DndState =
    anArena(fighter(HOWLER, Actor.Side.Enemy, hp = 40, statBlock = A_HOWLER) to Square(10, 10), *others, terrain = terrain)

/** Whom the howler's [action] catches meant for [foe], in the order they save. */
private fun DndState.caughtBy(action: KnownAction.Id.Printed, foe: ActorId): List<ActorId> {
    val howler = actors.getValue(HOWLER)
    val printed = requireNotNull(howler.saveActionOf(action, ARENA_RULEBOOK))
    return aimedToCatch(howler, printed, action.index, actors.getValue(foe), ARENA_RULEBOOK)?.caught.orEmpty().map { it.id }
}

/** The howler's [action] meant for the fighter, played through on dice showing [faces]. */
private fun DndState.howled(action: KnownAction.Id, vararg faces: Int): Played =
    played(DndFrame.TakeAction(HOWLER, TurnChoice.Use(action, PLAYER, TurnChoice.Use.Looks.HitPoints(12))), *faces)

private fun Played.damaged(): List<DndEvent.Damaged> = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }

private fun thunder(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Thunder)

/** The creatures the howler has Frightened after [this] play, in the Initiative order. */
private fun Played.frightened(): List<ActorId> = state.everyoneIn()
    .filter { creature -> creature.effects.any { it.what == ActiveEffect.What.Has(Condition.Frightened) && it.caster == HOWLER } }
    .map { it.id }

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class MonsterEmanationSaveTest {
    @Test
    fun `an emanation catches every creature at least half within its feet of the one making it, of either side, but not its maker`() {
        // Given: 15 feet round 10,10: a goblin three squares east, the ally three west and two north, over half its
        // square within them; a goblin three squares off both ways, its square all but out of them, and one four south
        val fight = theHowlerAmong(
            thePlayer(SRD_FIGHTER) to Square(11, 10), aGoblin() to Square(13, 10), anAlly() to Square(7, 8),
            aGoblin(CORNER_GOBLIN) to Square(13, 13), aGoblin(FAR_GOBLIN) to Square(10, 14),
        )
        val expected = listOf(PLAYER, GOBLIN, ALLY)

        // When
        val actual = fight.caughtBy(HOWL, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation catches the same creatures whichever foe it is meant for`() {
        // Given: the fighter and the ally on opposite sides of the howler, three squares off
        val fight = theHowlerAmong(thePlayer(SRD_FIGHTER) to Square(13, 10), anAlly() to Square(7, 10))
        val expected = listOf(setOf(PLAYER, ALLY), setOf(PLAYER, ALLY))

        // When
        val actual = listOf(PLAYER, ALLY).map { foe -> fight.caughtBy(HOWL, foe).toSet() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation's damage is rolled once, then the foe it is meant for saves before the others in the initiative order`() {
        // Given: a goblin and the ally ahead of the fighter in the Initiative order; the 2d6 shows 3 and 4, the fighter's
        // save 1, the goblin's 20, the ally's 1, and a success takes none
        val fight = theHowlerAmong(aGoblin() to Square(10, 12), anAlly() to Square(10, 8), thePlayer(SRD_FIGHTER) to Square(12, 10))
        val expected = listOf(thunder(PLAYER, 7), thunder(ALLY, 7))

        // When
        val actual = fight.howled(HOWL, 3, 4, 1, 20, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in an emanation behind total cover from the one making it is not caught`() {
        // Given: a wall down column 12 between the howler and a goblin on 13,10
        val walled = groundWith(walls = (8..12).map { Square(12, it) }.toSet())
        val fight = theHowlerAmong(thePlayer(SRD_FIGHTER) to Square(11, 10), aGoblin() to Square(13, 10), terrain = walled)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.caughtBy(HOWL, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation spreads from anywhere on its maker's square, so a line along a wall's face reaches a creature past it`() {
        // Given: walls two squares long between the howler and a goblin on 13,10, one leaving open only the line along
        // the top of their row, from the howler's northern corners, the other only the line along its foot, from its
        // southern corners, so no one corner reaches the goblin past both
        val walls = mapOf(
            "open along the top" to setOf(Square(12, 10), Square(12, 11)),
            "open along the foot" to setOf(Square(12, 9), Square(12, 10)),
        )
        val expected = walls.mapValues { listOf(PLAYER, GOBLIN) }

        // When
        val actual = walls.mapValues { (_, squares) ->
            theHowlerAmong(thePlayer(SRD_FIGHTER) to Square(11, 10), aGoblin() to Square(13, 10), terrain = groundWith(walls = squares)).caughtBy(HOWL, PLAYER)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught in an emanation saves with the cover it has from the one making it`() {
        // Given: a goblin two squares east of the howler behind a second goblin, and the fighter it is meant for two south
        // of the first goblin, with nothing between them; the 2d6 shows 3 and 4, the fighter's save 1, the second goblin's
        // 1, the goblin's 9, +2 and +2 for its half cover, meets DC 13
        val fight = theHowlerAmong(thePlayer(SRD_FIGHTER) to Square(12, 12), aGoblin(GOBLIN_2) to Square(11, 10), aGoblin() to Square(12, 10))
        val expected = listOf(thunder(PLAYER, 7), thunder(GOBLIN_2, 7))

        // When
        val actual = fight.howled(HOWL, 3, 4, 1, 1, 9).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation is offered at each foe it would catch, and at none past it`() {
        // Given: the fighter three squares east, the ally four squares west
        val fight = theHowlerAmong(thePlayer(SRD_FIGHTER) to Square(13, 10), anAlly() to Square(6, 10))
        val expected = listOf("monster:0|player", "monster:1|player")

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation for those who see its maker catches none who is blinded, and is not offered at one`() {
        // Given: the ally blinded beside the howler, the fighter seeing it
        val blinded = anAlly().copy(effects = listOf(given(Condition.Blinded, by = ALLY)))
        val fight = theHowlerAmong(blinded to Square(9, 10), thePlayer(SRD_FIGHTER) to Square(11, 10))
        val expected = listOf("monster:0|ally", "monster:0|player", "monster:1|player") to listOf(PLAYER)

        // When
        val actual = fight.offered() to fight.caughtBy(VISAGE, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an emanation that deals no damage frightens those who fail and not those who succeed`() {
        // Given: the fighter's save shows 1, the ally's 20
        val fight = theHowlerAmong(anAlly() to Square(9, 10), thePlayer(SRD_FIGHTER) to Square(11, 10))
        val expected = listOf(PLAYER)

        // When
        val actual = fight.howled(VISAGE, 1, 20).frightened()

        // Then
        assertEquals(expected, actual)
    }
}
