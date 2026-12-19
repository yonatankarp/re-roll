package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Offering Thunderwave while a foe stands within the cube's 15 feet, and aiming it at one of the wizard's eight
// neighbours, clockwise from north, the best for the wizard first: each foe caught counts 1, each friend 2 against.

private val THUNDERWAVE_OFFER = castOption(THUNDERWAVE_KEY, "aim", "aim it")

/** The neighbours the wizard on 5,5 aims at, with whom the cube catches there, on its turn among [others]. */
private fun aimsAmong(vararg others: Pair<Actor, Square>, wizardAt: Square = THE_WIZARDS_SQUARE) =
    anArena(aThunderingWizard() to wizardAt, *others).let { fight ->
        (fight.askedBy(castingThunderwave().next(fight)).resume as? AimArea)?.squares.orEmpty()
    }

/** The frame casting this Thunderwave runs next: the aim asked for. */
private fun DndFrame.next(fight: DndState): DndFrame =
    when (val next = ARENA_RULES.runFrame(this, fight, noDice()).next.single()) {
        is Next.Run -> next.frame
        is Next.Ask -> error("$this asks at once")
    }

/** The companion's aim at its Thunderwave, as the rules answer it. */
private fun DndState.aimedByTheRules(): Option.Id =
    ARENA_RULES.policy(askedBy(DndFrame.AimingArea(ALLY, THUNDERWAVE.id, null)), this, noDice())

/** The wizard companion on 5,5 knowing Thunderwave, among [others], the player far off. */
private fun theThunderingCompanionAmong(vararg others: Pair<Actor, Square>) =
    theCompanionAmong(aCompanion(pregen = SRD_WIZARD, build = aThunderingWizardsBuild()), *others)

/** A fighter companion of the party, [id]. */
private fun aFriend(id: String) = aCompanion(ActorId(id))

class ThunderwaveAimTest {
    @Test
    fun `a wizard of level 3 is offered it with its level 1 slot and its level 2 slot`() {
        // Given
        val fight = theThunderingWizardAmong(aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(5, 1), wizard = aThunderingWizard(level = 3))
        val expected = listOf(THUNDERWAVE_OFFER, castOption(THUNDERWAVE_KEY, "aim", "aim it", slot = 2))

        // When
        val actual = fight.castingOffered(THUNDERWAVE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 15 feet off diagonally is within reach`() {
        // Given
        val fight = theThunderingWizardAmong(aGoblin() to Square(8, 8))
        val expected = listOf(THUNDERWAVE_OFFER)

        // When
        val actual = fight.castingOffered(THUNDERWAVE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 20 feet off is out of reach`() {
        // Given
        val fight = theThunderingWizardAmong(aGoblin() to Square(5, 1))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(THUNDERWAVE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both level 1 slots spent it is not offered`() {
        // Given
        val fight = theThunderingWizardAmong(aGoblin() to Square(5, 3), wizard = aThunderingWizard(spent = slotsSpent(1 to 2)))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(THUNDERWAVE_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the neighbours catching the most foes for the fewest friends come first, the first of equals first`() {
        // Given
        val others = arrayOf(aGoblin() to Square(5, 3), aGoblin(GOBLIN_2) to Square(6, 2), anAlly() to Square(4, 4), aGoblin(GOBLIN_3) to Square(2, 5))
        val expected = listOf(
            AimArea.Aim(Square(6, 4), listOf(GOBLIN_2)),
            AimArea.Aim(Square(5, 4), listOf(GOBLIN, GOBLIN_2, ALLY)),
            AimArea.Aim(Square(6, 5), emptyList()),
            AimArea.Aim(Square(6, 6), emptyList()),
            AimArea.Aim(Square(5, 6), emptyList()),
            AimArea.Aim(Square(4, 6), emptyList()),
            AimArea.Aim(Square(4, 5), listOf(ALLY, GOBLIN_3)),
            AimArea.Aim(Square(4, 4), listOf(ALLY)),
        )

        // When
        val actual = aimsAmong(*others)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the map's corner only the neighbours on the map are offered`() {
        // Given
        val expected = listOf(
            AimArea.Aim(Square(1, 0), listOf(GOBLIN)), AimArea.Aim(Square(1, 1), listOf(GOBLIN)), AimArea.Aim(Square(0, 1), listOf(GOBLIN)),
        )

        // When
        val actual = aimsAmong(aGoblin() to Square(1, 1), wizardAt = Square(0, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim it where it catches the most`() {
        // Given
        val fight = theThunderingCompanionAmong(aGoblin(goblinNumbered(1)) to Square(5, 3), aGoblin(goblinNumbered(2)) to Square(6, 2))
        val expected = Option.Id("5,4")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules catch a friend with three goblins`() {
        // Given
        val fight = theThunderingCompanionAmong(
            aGoblin(goblinNumbered(1)) to Square(4, 3), aGoblin(goblinNumbered(2)) to Square(5, 3), aGoblin(goblinNumbered(3)) to Square(6, 3),
            aFriend("f2") to Square(5, 4),
        )
        val expected = Option.Id("5,4")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules turn back where a goblin stands behind two friends`() {
        // Given
        val fight = theThunderingCompanionAmong(aGoblin(goblinNumbered(1)) to Square(5, 3), aFriend("f2") to Square(5, 4), aFriend("f3") to Square(6, 4))
        val expected = Option.Id("back")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the map's far corner only the neighbours on the map are offered`() {
        // Given
        val expected = listOf(
            AimArea.Aim(Square(29, 28), listOf(GOBLIN)), AimArea.Aim(Square(28, 29), listOf(GOBLIN)), AimArea.Aim(Square(28, 28), listOf(GOBLIN)),
        )

        // When
        val actual = aimsAmong(aGoblin() to Square(28, 28), wizardAt = Square(29, 29))

        // Then
        assertEquals(expected, actual)
    }
}
