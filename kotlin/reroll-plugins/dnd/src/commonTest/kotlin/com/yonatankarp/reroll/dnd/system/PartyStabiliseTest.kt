package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion making a dying friend beside it Stable instead of attacking, moving or ending its turn: the player
// first, as its death ends the run, then the friend with the most failed saves; a friend that has failed none only
// when there is nothing else to do. Never instead of healing itself, picking up or dodging. The fighter companion on
// 5,5, the dying on row 6.

private val PLAYER = ActorId.PLAYER
private val B = ActorId("b")
private val C = ActorId("c")
private val D = ActorId("d")

/** The companion beside a goblin on 5,4, with [others] about. */
private fun besideAGoblin(vararg others: Pair<Actor, Square>, companion: Actor = aCompanion()) =
    theCompanionAmong(companion, aGoblin() to Square(5, 4), *others)

/** Three dying companions on row 6, the one at [worst] (0 to 2) on two failed saves, the others on one. */
private fun threeDying(worst: Int) = besideAGoblin(
    *listOf(B, C, D).mapIndexed { place, id -> aDyingCompanion(id, if (place == worst) 2 else 1) to Square(4 + place, 6) }
        .toTypedArray(),
)

class PartyStabiliseTest {
    @Test
    fun `a companion makes the dying player beside it stable rather than attack`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4), playerAt = Square(5, 6), playerHp = 0)
        val expected = stabiliseOption(PLAYER).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion attacks rather than help a dying friend that has failed no save`() {
        // Given
        val fight = besideAGoblin(aDyingCompanion(B) to Square(5, 6))
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion makes a dying friend that has failed a save stable rather than attack`() {
        // Given
        val fight = besideAGoblin(aDyingCompanion(B, failures = 1) to Square(5, 6))
        val expected = stabiliseOption(B).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion walks toward a far goblin rather than help a dying friend that has failed no save`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 25), aDyingCompanion(B) to Square(5, 6))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt companion takes its second wind rather than help a dying friend`() {
        // Given
        val fight = besideAGoblin(aDyingCompanion(B, failures = 1) to Square(5, 6), companion = aCompanion(hp = 4))
        val expected = secondWindOption(ALLY).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with its movement spent dodges rather than help a dying friend that has failed no save`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = emptyList()),
            aGoblin() to Square(5, 25),
            aDyingCompanion(B) to Square(5, 6),
        ).havingMoved(30)
        val expected = DODGE_OPTION.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing else to do a companion makes a dying friend that has failed no save stable`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = emptyList()),
            aGoblin() to Square(5, 25),
            aDyingCompanion(B) to Square(5, 6),
            playerHp = 5,
        ).havingMoved(30)
        val expected = stabiliseOption(B).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion picks up a dagger beside it before helping the dying player`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4), playerAt = Square(5, 6), playerHp = 0)
            .withLying(SrdItems.dagger, Square(4, 5))
        val expected = pickUpOption(0, "Dagger").id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three dying friends a companion helps the one with most failed saves when it is first`() {
        // Given
        val expected = stabiliseOption(B).id

        // When
        val actual = threeDying(worst = 0).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three dying friends a companion helps the one with most failed saves when it is in the middle`() {
        // Given
        val expected = stabiliseOption(C).id

        // When
        val actual = threeDying(worst = 1).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three dying friends a companion helps the one with most failed saves when it is last`() {
        // Given
        val expected = stabiliseOption(D).id

        // When
        val actual = threeDying(worst = 2).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two dying friends alike a companion helps the first`() {
        // Given
        val fight = besideAGoblin(
            aDyingCompanion(B, failures = 1) to Square(4, 6),
            aDyingCompanion(C, failures = 1) to Square(6, 6),
        )
        val expected = stabiliseOption(B).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion helps the dying player before a friend with two failed saves listed first`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(),
            aGoblin() to Square(5, 4),
            aDyingCompanion(B, failures = 2) to Square(4, 6),
            playerAt = Square(5, 6),
            playerHp = 0,
        )
        val expected = stabiliseOption(PLAYER).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charmed and hurt companion takes its second wind rather than help the dying player`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(hp = 3, effects = listOf(given(Condition.Charmed, by = GOBLIN))),
            aGoblin() to Square(5, 4),
            playerAt = Square(5, 6),
            playerHp = 0,
        )
        val expected = secondWindOption(ALLY).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cornered companion dodges rather than help the dying player`() {
        // Given
        val cornered = aCompanion(hp = 2, carrying = emptyList(), spent = usesSpent("second-wind" to 2))
        val fight = theCompanionAmong(
            cornered,
            *listOf(Square(4, 4), Square(5, 4), Square(6, 4), Square(4, 5)).mapIndexed { place, square ->
                aGoblin(goblinNumbered(place + 1)) to square
            }.toTypedArray(),
            playerAt = Square(5, 6),
            playerHp = 0,
        )
        val expected = DODGE_OPTION.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
