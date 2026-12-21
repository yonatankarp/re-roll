package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Preserve Life used on those picked: the action, a use of Channel Divinity, the cleric's hiding given away, then five
// times its Cleric level (15 at level 3, no dice) shared out, the one with the most room first (the first picked of
// equals), each up to half its Hit Point maximum (a dying one's from 0); each picked, in the order picked, regains its
// share, if any, unless it can't regain Hit Points, whose share is lost all the same. The level 3 Life cleric pregen on
// 5,5 with the creatures each test names.

private val PLAYER = ActorId.PLAYER
private val DYING = ActorId("ally-2")
private val FIRST = ActorId("cleric-1")
private val SECOND = ActorId("cleric-2")

private val UNHEALABLE = ActiveEffect(ActiveEffect.Source.of("test:x"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)

/** The cleric at 10, a fighter ally at 3 on 6,5 and a dying one on 7,5, and a goblin on 5,3. */
private fun theBloodiedParty(cleric: Actor = theLifeCleric(hp = 10), ally: Actor = anAlly(hp = 3)) = anArena(
    cleric to Square(5, 5), ally to Square(6, 5), anAlly(DYING, hp = 0) to Square(7, 5), aGoblin() to Square(5, 3),
)

/** The cleric at 20, two dying level 3 clerics of 24 Hit Points on 6,5 and 7,5 (the first as [first]), a fighter ally at 3 on 5,6, and a goblin. */
private fun twoDyingClerics(first: Actor = aClericCompanion(FIRST, hp = 0)) = anArena(
    theLifeCleric(hp = 20) to Square(5, 5),
    first to Square(6, 5),
    aClericCompanion(SECOND, hp = 0) to Square(7, 5),
    anAlly(hp = 3) to Square(5, 6),
    aGoblin() to Square(5, 3),
)

private fun DndState.preserved(picked: List<ActorId>) =
    ARENA_RULES.runFrame(preservingLifeOf(picked), this, ScriptedDice(emptyList())).let { it.events to it.next }

class PreserveLifeHealTest {
    @Test
    fun `each picked is healed up to half its maximum, in the order picked`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + listOf(regained(PLAYER, 2), regained(ALLY, 3), regained(DYING, 6)) to DONE_ACTING

        // When
        val actual = theBloodiedParty().preserved(listOf(PLAYER, ALLY, DYING))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the most room is filled first, and one left without a share regains nothing`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + listOf(regained(FIRST, 12), regained(SECOND, 3)) to DONE_ACTING

        // When
        val actual = twoDyingClerics().preserved(listOf(ALLY, FIRST, SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two with the same room the first picked is filled first`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + listOf(regained(SECOND, 12), regained(FIRST, 3)) to DONE_ACTING

        // When
        val actual = twoDyingClerics().preserved(listOf(SECOND, FIRST))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden cleric gives itself away once it has paid, before the healing`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + HIDING_GIVEN_AWAY + regained(ALLY, 3) to DONE_ACTING

        // When
        val actual = theBloodiedParty(cleric = theLifeCleric(hp = 10, effects = hiding(PLAYER))).preserved(listOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that can't regain hit points is healed nothing`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + regained(PLAYER, 2) to DONE_ACTING

        // When
        val actual = theBloodiedParty(ally = anAlly(hp = 3).copy(effects = listOf(UNHEALABLE))).preserved(listOf(ALLY, PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the share of one that can't regain hit points is lost all the same`() {
        // Given
        val expected = PRESERVE_LIFE_PAID + regained(SECOND, 3) to DONE_ACTING

        // When
        val actual = twoDyingClerics(first = aClericCompanion(FIRST, hp = 0).copy(effects = listOf(UNHEALABLE))).preserved(listOf(FIRST, SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric, the ally and the dying ally end at half their maximum`() {
        // Given
        val fight = theBloodiedParty()
        val expected = listOf(12, 6, 6)

        // When
        val actual = fight.played(preservingLifeOf(listOf(PLAYER, ALLY, DYING))).state.actors.let { actors -> listOf(PLAYER, ALLY, DYING).map { actors.getValue(it).hp } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying cleric of an odd maximum of 17 is healed to half of it rounded down`() {
        // Given
        val fight = anArena(theLifeCleric(hp = 20) to Square(5, 5), aClericCompanion(FIRST, level = 2, hp = 0) to Square(6, 5), aGoblin() to Square(5, 3))
        val expected = PRESERVE_LIFE_PAID + regained(FIRST, 8) to DONE_ACTING

        // When
        val actual = fight.preserved(listOf(FIRST))

        // Then
        assertEquals(expected, actual)
    }
}
