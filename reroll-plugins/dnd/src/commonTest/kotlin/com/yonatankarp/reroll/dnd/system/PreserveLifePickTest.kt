package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Choosing whom Preserve Life heals, one by one, before anything is spent: the Bloodied creatures of the cleric's side
// in reach, in the Initiative order, each added once; once one is picked it may be used; taking one back, and turning
// back to choose something else. The level 3 Life cleric pregen on 5,5 at 10 of its 24 Hit Points, a fighter ally at 3
// on 6,5, a dying one on 7,5, an unhurt one on 5,6 and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER
private val DYING = ActorId("ally-2")
private val UNHURT = ActorId("ally-3")

private val PRESERVING = Picking.OfFeature(PRESERVE_LIFE.id, 0, "Preserve Life")

private val CANDIDATES = listOf(PickTargets.Candidate(PLAYER, 10), PickTargets.Candidate(ALLY, 3), PickTargets.Candidate(DYING, 0))

private val BACK = Option(Option.Id("back"), "Choose something else")

private fun theBloodiedParty() = anArena(
    theLifeCleric(hp = 10) to Square(5, 5),
    anAlly(hp = 3) to Square(6, 5),
    anAlly(DYING, hp = 0) to Square(7, 5),
    anAlly(UNHURT) to Square(5, 6),
    aGoblin() to Square(5, 3),
)

private fun picked(ids: List<ActorId> = emptyList()) = PickTargets(PLAYER, PRESERVING, CANDIDATES, 20, false, ids)

class PreserveLifePickTest {
    @Test
    fun `taking it asks whom to heal among the bloodied in the initiative order, and spends nothing`() {
        // Given
        val fight = theBloodiedParty()
        val expected = Played(emptyList(), fight, picked())

        // When
        val actual = fight.played(usingPreserveLife())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choice names preserve life, how many it may heal and those picked`() {
        // Given
        val asked = theBloodiedParty().askedBy(choosingWhomToPreserve())
        val expected = listOf("dnd5.5e:targets:player:1|feature:srd52:feature/preserve-life:0|20|", "Preserve Life: choose up to 20 targets (0 of 20).")

        // When
        val actual = listOf(asked.id, asked.prompt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the cleric picked the choice says so`() {
        // Given
        val asked = theBloodiedParty().askedBy(choosingWhomToPreserve(listOf(PLAYER)))
        val expected = listOf("dnd5.5e:targets:player:1|feature:srd52:feature/preserve-life:0|20|player", "Preserve Life: choose up to 20 targets (1 of 20).")

        // When
        val actual = listOf(asked.id, asked.prompt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at first each bloodied creature may be added, or the cleric turns back`() {
        // Given
        val asked = picked()
        val expected = listOf(Option(Option.Id("+player"), "Add player (10 HP)"), Option(Option.Id("+ally"), "Add ally (3 HP)"), Option(Option.Id("+ally-2"), "Add ally-2 (0 HP)"), BACK)

        // When
        val actual = asked.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the cleric is picked it may be used, or the cleric taken back`() {
        // Given
        val asked = picked(listOf(PLAYER))
        val expected = listOf(Option(Option.Id("cast"), "Cast Preserve Life (1 of 20)"), Option(Option.Id("-player"), "Remove player"), Option(Option.Id("+ally"), "Add ally (3 HP)"), Option(Option.Id("+ally-2"), "Add ally-2 (0 HP)"), BACK)

        // When
        val actual = asked.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adding the ally chooses again with it picked`() {
        // Given
        val asked = picked(listOf(PLAYER))
        val expected = choosingWhomToPreserve(listOf(PLAYER, ALLY))

        // When
        val actual = asked.answered(Option.Id("+ally"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the cleric back chooses again without it`() {
        // Given
        val asked = picked(listOf(PLAYER, ALLY))
        val expected = choosingWhomToPreserve(listOf(ALLY))

        // When
        val actual = asked.answered(Option.Id("-player"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using it heals those picked`() {
        // Given
        val asked = picked(listOf(PLAYER, ALLY))
        val expected = preservingLifeOf(listOf(PLAYER, ALLY))

        // When
        val actual = asked.answered(Option.Id("cast"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back chooses something else, having spent nothing`() {
        // Given
        val fight = theBloodiedParty()
        val expected = Played(emptyList(), fight)

        // When
        val actual = fight.played(picked(listOf(PLAYER)).answered(BACK.id))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing again with the same picked is the same step`() {
        // Given
        val expectedHash = choosingWhomToPreserve(listOf(PLAYER, ALLY)).hashCode()
        val expected = choosingWhomToPreserve(listOf(PLAYER, ALLY)) to expectedHash

        // When
        val actual = choosingWhomToPreserve(listOf(PLAYER, ALLY)).let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing again with others picked is not the same`() {
        // Given
        val expected = choosingWhomToPreserve(listOf(PLAYER))

        // When
        val actual = choosingWhomToPreserve(listOf(ALLY))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `using it on the same picked is the same step`() {
        // Given
        val expectedHash = preservingLifeOf(listOf(PLAYER, ALLY)).hashCode()
        val expected = preservingLifeOf(listOf(PLAYER, ALLY)) to expectedHash

        // When
        val actual = preservingLifeOf(listOf(PLAYER, ALLY)).let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using it on others is not the same`() {
        // Given
        val expected = preservingLifeOf(listOf(PLAYER, ALLY))

        // When
        val actual = preservingLifeOf(listOf(ALLY, PLAYER))

        // Then
        assertNotEquals(expected, actual)
    }
}
