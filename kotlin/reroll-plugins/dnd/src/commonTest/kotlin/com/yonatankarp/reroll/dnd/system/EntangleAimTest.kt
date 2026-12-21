package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ENTANGLE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Offering Entangle while a foe stands within its 90 feet, and aiming it at any square within them, row by row, the
// best for the wizard first: each foe caught counts 1, each friend 2 against; the wizard is never caught. The cube spans
// 4 by 4 squares, the square aimed at the north-west of its middle four.

private val ENTANGLE_OFFER = castOption(ENTANGLE_KEY, "aim", "aim it")

/** The squares the wizard on 5,5 aims at, with whom the cube catches there, among [others]. */
private fun aimsAmong(vararg others: Pair<Actor, Square>) =
    theEntanglingWizardAmong(*others).let { fight ->
        (fight.askedBy(castingSpell(ENTANGLE.id, TurnChoice.Cast.Aim.Area).next(fight)).resume as? AimArea)?.squares.orEmpty()
    }

/** The frame casting this Entangle runs next: the aim asked for. */
private fun DndFrame.next(fight: DndState): DndFrame =
    when (val next = ARENA_RULES.runFrame(this, fight, noDice()).next.single()) {
        is Next.Run -> next.frame
        is Next.Ask -> error("$this asks at once")
    }

/** The companion's aim at its Entangle, as the rules answer it. */
private fun DndState.aimedByTheRules(): Option.Id =
    ARENA_RULES.policy(askedBy(DndFrame.AimingArea(ALLY, ENTANGLE.id, null)), this, noDice())

/** The wizard companion on 5,5 knowing Entangle, among [others], the player far off. */
private fun theEntanglingCompanionAmong(vararg others: Pair<Actor, Square>) =
    theCompanionAmong(aCompanion(pregen = SRD_WIZARD, build = anEntanglingWizardsBuild()), *others)

/** Goblin `g`[number] on [square]. */
private fun goblin(number: Int, square: Square) = aGoblin(goblinNumbered(number)) to square

/** [square] aimed at, catching [caught]. */
private fun aim(square: Square, vararg caught: String) = AimArea.Aim(square, caught.map(::ActorId))

class EntangleAimTest {
    @Test
    fun `a goblin 90 feet off is within reach`() {
        // Given
        val fight = theEntanglingWizardAmong(goblin(1, Square(23, 5)))
        val expected = listOf(ENTANGLE_OFFER)

        // When
        val actual = fight.castingOffered(ENTANGLE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 95 feet off is out of reach`() {
        // Given
        val fight = theEntanglingWizardAmong(goblin(1, Square(24, 5)))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(ENTANGLE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is aimed at every square within 90 feet on the map, those catching both goblins first, row by row`() {
        // Given
        val g1 = "g1"
        val g2 = "g2"
        val expected = listOf(
            576, aim(Square(11, 4), g1, g2), aim(Square(12, 4), g1, g2), aim(Square(13, 4), g1, g2),
            aim(Square(11, 5), g1, g2), aim(Square(12, 5), g1, g2), aim(Square(13, 5), g1, g2),
        )

        // When
        val actual = aimsAmong(goblin(1, Square(12, 5)), goblin(2, Square(13, 6))).let { listOf(it.size) + it.take(6) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend caught counts against, so the squares catching the goblin alone come first`() {
        // Given
        val g1 = "g1"
        val expected = listOf(
            aim(Square(10, 3), g1), aim(Square(10, 4), g1), aim(Square(10, 5), g1), aim(Square(10, 6), g1),
            aim(Square(0, 0)), aim(Square(1, 0)),
        )

        // When
        val actual = aimsAmong(goblin(1, Square(12, 5)), anAlly() to Square(13, 5)).take(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard is never caught, so the first square catching a goblin beside it comes first`() {
        // Given
        val g1 = "g1"
        val expected = listOf(aim(Square(4, 3), g1), aim(Square(5, 3), g1))

        // When
        val actual = aimsAmong(goblin(1, Square(6, 5))).take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim a companion's entangle at the first square catching both goblins`() {
        // Given
        val fight = theEntanglingCompanionAmong(goblin(1, Square(12, 5)), goblin(2, Square(13, 6)))
        val expected = Option.Id("11,4")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim it away from a friend beside the only goblin`() {
        // Given
        val fight = theEntanglingCompanionAmong(goblin(1, Square(12, 5)), aCompanion(ActorId("f2")) to Square(12, 6))
        val expected = Option.Id("10,3")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with three goblins spread wider than the cube the rules aim it at the first square of the best catch`() {
        // Given
        val fight = theEntanglingCompanionAmong(goblin(1, Square(12, 5)), goblin(2, Square(16, 5)), goblin(3, Square(12, 9)))
        val expected = Option.Id("10,3")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }
}
