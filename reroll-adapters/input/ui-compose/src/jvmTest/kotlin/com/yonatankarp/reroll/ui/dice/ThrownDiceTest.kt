package com.yonatankarp.reroll.ui.dice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.fixtures.A_DAGGER_WITH_ADVANTAGE
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.THROW_THE_DAGGER
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The dice thrown on the table for the player's own rolls: read out, put away after a while, and skipped by any press
// or key, which still does what it does.
@OptIn(ExperimentalTestApi::class)
class ThrownDiceTest {
    private val theFightWithTheDiceRolling = theOldRoadOn(Page.of(aWalkInTheFight())).copy(thrown = listOf(THE_DAGGER_THROWN))

    @Test
    fun `the dice are read out roll by roll in the DM's words with their sums and never what they had to reach`() = inADesktopWindow {
        // Given
        setContent { BookTheme { ThrownDice(listOf(THE_DAGGER_THROWN, A_DAGGER_WITH_ADVANTAGE), onDone = {}) } }
        val expected = "Corin Vale's Throw Dagger strikes Goblin Chief. 13 + 6 = 19. " +
            "Goblin Chief takes Corin Vale's Throw Dagger. 17 + 6 = 23."

        // When
        val actual = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll the rule system says nothing of is read by its sum alone`() = inADesktopWindow {
        // Given
        setContent { BookTheme { ThrownDice(listOf(THE_DAGGER_THROWN.copy(said = null)), onDone = {}) } }
        val expected = "13 + 6 = 19."

        // When
        val actual = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dice are put away once they have lain at rest a while and not before`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { BookTheme { ThrownDice(listOf(THE_DAGGER_THROWN), onDone = { putAway += 1 }) } }
        val expected = 0 to 1

        // When
        mainClock.advanceTimeBy(ROLLING_AND_RESTING - A_MOMENT)
        val before = putAway
        mainClock.advanceTimeBy(A_MOMENT * 2)
        val actual = before to putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the system asks for less motion the dice are put away sooner`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { BookTheme(still = true) { ThrownDice(listOf(THE_DAGGER_THROWN), onDone = { putAway += 1 }) } }
        val expected = 0 to 1

        // When
        mainClock.advanceTimeBy(RESTING_STILL - A_MOMENT)
        val before = putAway
        mainClock.advanceTimeBy(A_MOMENT * 2)
        val actual = before to putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key while the dice roll puts them away and still picks its choice`() = inADesktopWindow {
        // Given
        var putAway = 0
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFightWithTheDiceRolling, onChoose = { chosen += it.option }, onPutAwayTheDice = { putAway += 1 }) }
        // The page has turned in, and the dice still roll.
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 1 to listOf(THROW_THE_DAGGER)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = putAway to chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice pressed while the dice roll puts them away and is still taken`() = inADesktopWindow {
        // Given
        var putAway = 0
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFightWithTheDiceRolling, onChoose = { chosen += it.option }, onPutAwayTheDice = { putAway += 1 }) }
        // The page has turned in, and the dice still roll.
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 1 to listOf(THROW_THE_DAGGER)

        // When
        onNodeWithText(THROW_THE_DAGGER_AT_THE_CHIEF).performClick()
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = putAway to chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a press on the pill under a die at rest reaches what lies beneath`() = inADesktopWindow {
        // Given
        var pressed = 0
        setContent {
            BookTheme {
                // Side by side, as the board and the dice are on the game screen.
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().clickable { pressed += 1 })
                    ThrownDice(listOf(THE_DAGGER_THROWN), onDone = {}, Modifier.align(Alignment.Center))
                }
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(AT_REST)
        val dice = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        val expected = 1

        // When: pressed on the pill, at the foot of the dice.
        dice.performMouseInput { click(Offset(centerX, bottom - NOTE_FOOT)) }
        mainClock.advanceTimeByFrame()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight the dice are thrown on the board`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFightWithTheDiceRolling) }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(PAGE_TURNED)
        val board = onNodeWithTag(BOARD).fetchSemanticsNode().boundsInRoot
        val expected = true

        // When: whether the dice lie wholly on the board.
        val dice = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).fetchSemanticsNode().boundsInRoot
        val actual = board.intersect(dice) == dice

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** How long a die tumbles, its total rises and it then lies at rest, in milliseconds. */
        const val ROLLING_AND_RESTING = 2_800L

        /** How long a die lies where the system asks for less motion, in milliseconds. */
        const val RESTING_STILL = 600L

        /** A frame or so either side of the moment the dice are put away. */
        const val A_MOMENT = 50L

        /** Long enough for a page to turn in, well before the dice are put away of themselves, in milliseconds. */
        const val PAGE_TURNED = 700L

        const val FRAMES = 3

        /** Long enough for a die to come to rest and its total to rise, with the pill under it, before it is put away, in milliseconds. */
        const val AT_REST = 1_500L

        /** A few pixels above the foot of the pill. */
        const val NOTE_FOOT = 4f

        /** The dagger's row, thrown at the chief, by the name it is drawn with. */
        const val THROW_THE_DAGGER_AT_THE_CHIEF = "Throw Dagger"
    }
}
