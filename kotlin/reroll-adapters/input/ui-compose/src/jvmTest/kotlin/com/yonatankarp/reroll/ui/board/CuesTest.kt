package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board plays of the last answer, the fight on the road as recorded when the goblin warrior fell asleep: the
// goblins' shots at the wizard, the warrior falling prone and incapacitated and the chief's wound, read out one after
// another, put away once played or by any key, which still does what it does.
@OptIn(ExperimentalTestApi::class)
class CuesTest {
    private val theCues = RecordedView.of("combat-gained").cues
    private val theCuesPlaying = theOldRoadOn(Page.of(aWalkInTheFight("combat-gained"))).copy(cues = theCues)
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun androidx.compose.ui.test.ComposeUiTest.said(): String =
        onNode(readOut).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    @Test
    fun `the goblin warriors shot is read out in the journals words as it plays`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying) }
        val expected = "Goblin Warrior · Shortbow → Corin Vale · 3 + 4 = 7 vs AC 12, miss"

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chiefs wound is read out last in the systems words`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying) }
        val expected = "Goblin Chief takes 5 psychic damage."

        // When
        mainClock.advanceTimeBy(ALL_PLAYED - A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cues are put away once each has played and not before`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying, onPutAwayTheCues = { putAway += 1 }) }
        val expected = 0 to 1

        // When
        mainClock.advanceTimeBy(ALL_PLAYED - A_MOMENT)
        val before = putAway
        mainClock.advanceTimeBy(A_MOMENT * 2)
        val actual = before to putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the system asks for less motion the cues are put away sooner`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying, onPutAwayTheCues = { putAway += 1 }, still = true) }
        val expected = 0 to 1

        // When
        mainClock.advanceTimeBy(ALL_PLAYED_STILL - A_MOMENT)
        val before = putAway
        mainClock.advanceTimeBy(A_MOMENT * 2)
        val actual = before to putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key while the cues play puts them away and still picks its choice`() = inADesktopWindow {
        // Given
        var putAway = 0
        val chosen = mutableListOf<Option.Id>()
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying, onChoose = { chosen += it.option }, onPutAwayTheCues = { putAway += 1 }) }
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 1 to listOf(theCuesPlaying.page!!.numbered.first().option)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = putAway to chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key putting the players own dice away leaves the cues to play after them`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying.copy(thrown = listOf(THE_DAGGER_THROWN)), onPutAwayTheCues = { putAway += 1 }) }
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 0

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warrior falling prone is read out third after both shots`() = inADesktopWindow {
        // Given
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying) }
        val expected = "Goblin Warrior is prone."

        // When
        mainClock.advanceTimeBy(BOTH_SHOTS + A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a press on the board while the cues play puts them away`() = inADesktopWindow {
        // Given
        var putAway = 0
        mainClock.autoAdvance = false
        setContent { aPlay(theCuesPlaying, onPutAwayTheCues = { putAway += 1 }) }
        mainClock.advanceTimeBy(PAGE_TURNED)
        val expected = 1

        // When
        onAllNodes(isRoot()).onFirst().performTouchInput { click(center) }
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = putAway

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another fighters die lands halfway between it and the one it rolled at`() {
        // Given
        val theWarrior = Offset(400f, 100f)
        val theWizard = Offset(200f, 300f)
        val expected = Offset(300f, 200f)

        // When
        val actual = landingOf(theWarrior, theWizard, SQUARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die rolled at no one lands a square over the one who rolled it`() {
        // Given
        val theWarrior = Offset(400f, 100f)
        val expected = Offset(400f, 100f - SQUARE)

        // When
        val actual = landingOf(theWarrior, null, SQUARE)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The goblins' two shots, in milliseconds. */
        const val BOTH_SHOTS = 900L + 900L

        /** A square of the board, in pixels. */
        const val SQUARE = 48f

        /** Two shots, two conditions and a wound, one after another, in milliseconds. */
        const val ALL_PLAYED = 900L + 900L + 550L + 550L + 650L

        /** The same where the system asks for less motion: none longer than 600ms. */
        const val ALL_PLAYED_STILL = 600L + 600L + 550L + 550L + 600L

        /** Room either side of a moment for the frames the board waits on as the page comes and between cues, in milliseconds. */
        const val A_MOMENT = 250L

        /** Long enough for the page to have turned in, in milliseconds. */
        const val PAGE_TURNED = 700L

        /** Frames enough for a press to be taken. */
        const val FRAMES = 3
    }
}
