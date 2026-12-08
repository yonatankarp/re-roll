package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// When a Life cleric is offered Preserve Life: from level 3, with its action and a use of Channel Divinity left, once,
// while a creature of its side within 30 feet is Bloodied (at half its Hit Point maximum or less, the dying included,
// the dead not), itself included, none behind Total Cover. The level 3 Life cleric pregen on 5,5 at its 24 Hit Points
// unless the test says otherwise, an ally on the square the test names (6,5 unless said) and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER

private val OFFERED = listOf(PRESERVE_LIFE_OPTION)

private val NOT_OFFERED = emptyList<Option>()

private fun theClericWith(ally: Actor, at: Square = Square(6, 5), cleric: Actor = theLifeCleric()) =
    anArena(cleric to Square(5, 5), ally to at, aGoblin() to Square(5, 3))

/** The options of the turn going on in [fight] that use Preserve Life. */
private fun preserveLifeOffered(fight: DndState) = requireNotNull(ARENA_RULES.nextDecision(fight)).options
    .filter { it.id.value.startsWith("feature:srd52:feature/preserve-life:") }

class PreserveLifeOfferTest {
    @Test
    fun `an ally at exactly half its hit points is bloodied, so it is offered once`() {
        // Given
        val fight = theClericWith(anAlly(hp = 6))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally one above half is not bloodied, so it is not offered`() {
        // Given
        val fight = theClericWith(anAlly(hp = 7))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric itself at half its hit points is bloodied`() {
        // Given
        val fight = theClericWith(anAlly(), cleric = theLifeCleric(hp = 12))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric itself one above half is not`() {
        // Given
        val fight = theClericWith(anAlly(), cleric = theLifeCleric(hp = 13))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of an odd maximum of 17, 8 is bloodied`() {
        // Given
        val fight = theClericWith(aClericCompanion(level = 2, hp = 8))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of an odd maximum of 17, 9 is not`() {
        // Given
        val fight = theClericWith(aClericCompanion(level = 2, hp = 9))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied ally 30 feet off is in reach`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), at = Square(11, 5))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied ally 35 feet off is out of reach`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), at = Square(12, 5))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally is bloodied`() {
        // Given
        val fight = theClericWith(anAlly(hp = 0))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally is no one to heal`() {
        // Given
        val fight = theClericWith(anAlly(hp = 0, failures = 3))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied goblin is no one to heal`() {
        // Given
        val fight = anArena(theLifeCleric() to Square(5, 5), anAlly() to Square(6, 5), aGoblin(hp = 2) to Square(5, 3))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses of channel divinity spent it is not offered`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), cleric = theLifeCleric(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use left it is offered`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), cleric = theLifeCleric(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 1)))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent it is not offered`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), cleric = theLifeCleric(budget = Actor.Budget.Whole.without(Actor.Budget.Part.Action)))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn's spell slot spent is no bar`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3)).after(listOf(THE_TURNS_SLOT))
        val expected = OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric of no domain at level 3 is not offered it`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3), cleric = theClericAt(3))
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied ally behind a wall is beyond it`() {
        // Given
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(6, 4), Square(6, 5), Square(6, 6)))
        val fight = anArena(theLifeCleric() to Square(5, 5), anAlly(hp = 3) to Square(7, 5), aGoblin() to Square(5, 1), terrain = wall)
        val expected = NOT_OFFERED

        // When
        val actual = preserveLifeOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it comes after channel divinity's necrotic spark and before sacred flame`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3))
        val expected = listOf(
            "feature:srd52:feature/channel-divinity:2|goblin",
            "feature:srd52:feature/preserve-life:0|pick",
            "spell:srd52:spell/sacred-flame|goblin",
        )

        // When
        val ids = requireNotNull(ARENA_RULES.nextDecision(fight)).options.map { it.id.value }
        val at = ids.indexOf(PRESERVE_LIFE_OPTION.id.value)
        val actual = ids.subList(at - 1, at + 2)

        // Then
        assertEquals(expected, actual)
    }
}
