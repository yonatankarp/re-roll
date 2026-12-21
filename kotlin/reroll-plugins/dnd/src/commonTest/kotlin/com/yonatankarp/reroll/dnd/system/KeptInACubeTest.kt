package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The snare (KeptTogetherFixture): up to three foes of the caster's choice inside one 10-foot cube (two squares each
// way, from the square aimed at) aimed within 30 feet. The wizard on 5,10; a goblin on 5,4, 30 feet off; a goblin of 4
// Hit Points beside it on 6,4; a third on 9,8, 20 feet off but no cube holds it with the first.

private fun theSnareFight(vararg more: Pair<com.yonatankarp.reroll.dnd.state.Actor, Square>) = anArena(
    aWizardKnowingOnly(CUBE_SNARE) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 4) to Square(6, 4),
    *more,
)

// The wide snare's caster on 5,10, a goblin on 5,4 and another on 8,4 with a wall two squares thick between them.
private fun theWalledSnareFight() = anArena(
    aWizardKnowingOnly(WIDE_SNARE) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(8, 4),
    terrain = walledOn(*(0..9).flatMap { listOf(Square(6, it), Square(7, it)) }.toTypedArray()),
)

// The wide snare's caster on 5,10 and a goblin on 5,5 behind a wall on row 8 from it, open to the squares round it.
private fun theScreenedGoblin() = anArena(
    aWizardKnowingOnly(WIDE_SNARE) to Square(5, 10), aGoblin() to Square(5, 5),
    terrain = walledOn(Square(4, 8), Square(5, 8), Square(6, 8)),
)

// The wide snare's caster on 5,10 seeing goblins on 5,4 and 8,4, a wall two squares thick between them on rows 0 to 5.
private fun theWallBetweenGoblins() = anArena(
    aWizardKnowingOnly(WIDE_SNARE) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(8, 4),
    terrain = walledOn(*(0..5).flatMap { listOf(Square(6, it), Square(7, it)) }.toTypedArray()),
)

private fun theThreeGoblins() = theSnareFight(aGoblin(GOBLIN_3) to Square(9, 8))

class KeptInACubeTest {
    @Test
    fun `with none picked each goblin a cube in range can hold may be added`() {
        // Given
        val fight = theThreeGoblins()
        val expected = listOf("+goblin", "+goblin-2", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once one is picked only a goblin sharing a cube with it may be added`() {
        // Given
        val fight = theThreeGoblins()
        val expected = listOf("cast", "-goblin", "+goblin-2", "back")

        // When
        val actual = fight.pickOptions(CUBE_SNARE, listOf(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin outside every cube holding the first is refused`() {
        // Given
        val fight = theThreeGoblins()

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CUBE_SNARE, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin on the first's row too far along it for one cube is refused`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(9, 4))

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CUBE_SNARE, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin on the first's column too far down it for one cube is refused`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(5, 7))

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CUBE_SNARE, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin one square past the cube's side along the first's row is refused`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(7, 4))

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CUBE_SNARE, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin one square past the cube's side down the first's column is refused`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(5, 6))

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(CUBE_SNARE, "+goblin-3", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-3", refused.message)
    }

    @Test
    fun `a goblin behind a wall from the caster but open to a cube's aim in range is offered`() {
        // Given
        val fight = theScreenedGoblin()
        val expected = listOf("+goblin", "back")

        // When
        val actual = fight.pickOptions(WIDE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules count a goblin behind a wall from the caster but open to the cube's aim`() {
        // Given
        val fight = theScreenedGoblin()
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.thePlayersPicks(WIDE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the caster sees but walled off from every aim of a cube holding the first is refused`() {
        // Given
        val fight = theWallBetweenGoblins()

        // When
        val refused = assertFailsWith<Refusal> { fight.answering(WIDE_SNARE, "+goblin-2", listOf(GOBLIN)) }

        // Then
        assertEquals("Not a choice of target now: +goblin-2", refused.message)
    }

    @Test
    fun `the rules count no goblin the caster sees but walled off from the cube's aim`() {
        // Given
        val fight = theWallBetweenGoblins()
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.thePlayersPicks(WIDE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules count no goblin behind a wall from the cube's aim`() {
        // Given
        val fight = theWalledSnareFight()
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.thePlayersPicks(WIDE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind a wall from every aim of a cube holding the first is not offered`() {
        // Given
        val fight = theWalledSnareFight()
        val expected = listOf("cast", "-goblin", "back")

        // When
        val actual = fight.pickOptions(WIDE_SNARE, listOf(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with fewer goblins in the cube than the snare takes it is cast at those picked`() {
        // Given
        val fight = theThreeGoblins()
        val expected = listOf("cast", "-goblin", "-goblin-2", "back")

        // When
        val actual = fight.pickOptions(CUBE_SNARE, listOf(GOBLIN, GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin no cube aimed within range can reach is not offered`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(5, 1))
        val expected = listOf("+goblin", "+goblin-2", "back")

        // When
        val actual = fight.pickOptions(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past range is offered where a cube aimed within range holds it`() {
        // Given
        val fight = theSnareFight(aGoblin(GOBLIN_3) to Square(12, 10))
        val expected = listOf("+goblin", "+goblin-2", "+goblin-3", "back")

        // When
        val actual = fight.pickOptions(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules pick the cube holding the most goblins, the one nearest to dropping first`() {
        // Given
        val fight = theThreeGoblins()
        val expected = listOf(GOBLIN_2, GOBLIN)

        // When
        val actual = fight.thePlayersPicks(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of cubes holding as many the rules take the first aimed row by row`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CUBE_SNARE) to Square(5, 10), aGoblin(GOBLIN_3) to Square(9, 8), aGoblin() to Square(5, 4),
        )
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.thePlayersPicks(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube holding more goblins than the snare takes counts only as many as it takes`() {
        // Given
        val fight = anArena(
            aWizardKnowingOnly(CUBE_SNARE) to Square(5, 10),
            aGoblin(goblinNumbered(1)) to Square(8, 7), aGoblin(goblinNumbered(2)) to Square(9, 7),
            aGoblin(goblinNumbered(3)) to Square(8, 8), aGoblin(goblinNumbered(4)) to Square(9, 8),
            aGoblin(goblinNumbered(5)) to Square(5, 4), aGoblin(goblinNumbered(6)) to Square(6, 4), aGoblin(goblinNumbered(7)) to Square(5, 5),
        )
        val expected = listOf(5, 6, 7).map(::goblinNumbered)

        // When
        val actual = fight.thePlayersPicks(CUBE_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin picked that fails its save is restrained`() {
        // Given
        val fight = theThreeGoblins()
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.afflictedBy(castingAtAll(CUBE_SNARE, listOf(GOBLIN, GOBLIN_2)), 2, 19)

        // Then
        assertEquals(expected, actual)
    }
}
