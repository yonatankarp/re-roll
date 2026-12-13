package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road fought from u8a with the first attack each turn offers, as the old game recorded it: its start,
// the first round, in which Bram's Guiding Bolt fells the goblin warrior and Tobin steps up beside the road, and the
// second, in which Tobin's battleaxe leaves the chief on 2 of his 15 hit points.
class StandingTest {
    private val begun = RecordedView.of("combat-begun").combat
    private val firstRound = RecordedView.of("combat-first-round")
    private val struck = RecordedView.of("combat-struck").combat
    private val roundTwo = RecordedView.of("combat-round-two")

    private fun List<Combat.Fighter>.of(id: ActorId): Combat.Fighter = single { it.id == id }

    /** How a fighter stands: its health, square, whether it is its turn, and its conditions. */
    private val Combat.Fighter.stance get() = listOf(health, square, acting, conditions)

    private fun List<Cue>.placeOf(cue: Cue): Int = indexOf(cue).also { require(it >= 0) { "No $cue among $this" } }

    @Test
    fun `before any cue plays every fighter stands where and how it did before the answer`() {
        // Given
        val expected = struck.fighters.map { it.stance }

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, NONE_PLAYED).map { it.stance }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief keeps what he had left until the battleaxe lands`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = struck.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound) - 1).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the battleaxe landing leaves the chief with what the answer left him`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = roundTwo.combat.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound)).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow that tells no health leaves its fighter as the answer left it`() {
        // Given
        val untold = Cue.Hurt(THE_CHIEF, amount = 9, said = "Goblin Chief takes 9 slashing damage.")
        val expected = roundTwo.combat.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, listOf(untold), 0).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passes to tobin as his turn plays and to no one else`() {
        // Given
        val tobinsTurn = Cue.Turned(TOBIN)
        val expected = listOf(TOBIN)

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(tobinsTurn)).filter { it.acting }.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobin stands where the fight began him until his step plays`() {
        // Given
        val step = firstRound.cues.filterIsInstance<Cue.Moved>().single()
        val expected = begun.fighters.of(TOBIN).square

        // When
        val actual = standing(begun, firstRound.combat, firstRound.cues, firstRound.cues.placeOf(step) - 1).of(TOBIN).square

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobins step brings him to the square it tells`() {
        // Given
        val step = firstRound.cues.filterIsInstance<Cue.Moved>().single()
        val expected = firstRound.combat.fighters.of(TOBIN).square

        // When
        val actual = standing(begun, firstRound.combat, firstRound.cues, firstRound.cues.placeOf(step)).of(TOBIN).square

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief going down as the fight ends leaves him with nothing on the board held`() {
        // Given
        val won = RecordedView.of("combat-won").cues
        val down = won.filterIsInstance<Cue.Down>().single()
        val expected = 0f

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, won, won.placeOf(down)).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once every cue has played every fighter stands as the answer left it`() {
        // Given
        val expected = roundTwo.combat.fighters

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.lastIndex)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun by the answer stands as the answer left it`() {
        // Given
        val expected = begun.fighters

        // When
        val actual = standing(null, begun, RecordedView.of("combat-begun").cues, NONE_PLAYED)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        const val NONE_PLAYED = -1
    }
}
