package com.yonatankarp.reroll.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import com.yonatankarp.reroll.ui.fixtures.thePointBuySpent
import com.yonatankarp.reroll.ui.fixtures.theWandererOnOffer
import com.yonatankarp.reroll.ui.fixtures.theWanderersFeat
import com.yonatankarp.reroll.ui.fixtures.theWanderersRaises
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * Making a hero as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860, each reached through the game's own
 * routes from the shelf, the step drawn from the goblin ambush's moment recorded under its name, and the point buy and an
 * older book's background, which no recording reached, from the recorded steps changed by hand. Each is compared with its committed picture when CI
 * verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class CreationPicturesTest {
    @Test
    fun `the ways in on a desktop`() = inADesktopWindow {
        // Given
        begin(WAYS_IN)
        val expected = "creation-ways-in-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the ways in on a phone`() = onAPhone {
        // Given
        begin(WAYS_IN)
        val expected = "creation-ways-in-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the question asked behind a way in on a desktop`() = inADesktopWindow {
        // Given
        askedTheQuestion()
        val expected = "creation-question-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the question asked behind a way in on a phone`() = onAPhone {
        // Given
        askedTheQuestion()
        val expected = "creation-question-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the heroes an answer leads to on a desktop`() = inADesktopWindow {
        // Given
        answered()
        val expected = "creation-answered-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the heroes an answer leads to on a phone`() = onAPhone {
        // Given
        answered()
        val expected = "creation-answered-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the ready heroes on a desktop`() = inADesktopWindow {
        // Given
        atTheReadyHeroes()
        val expected = "creation-ready-heroes-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the ready heroes on a phone`() = onAPhone {
        // Given
        atTheReadyHeroes()
        val expected = "creation-ready-heroes-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a ready hero's details on a desktop`() = inADesktopWindow {
        // Given
        readingAHerosDetails()
        val expected = "creation-hero-details-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a ready hero's details on a phone`() = onAPhone {
        // Given
        readingAHerosDetails()
        val expected = "creation-hero-details-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the species on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-species")
        val expected = "build-species-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the species on a phone`() = onAPhone {
        // Given
        begin("creation-species")
        val expected = "build-species-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the class on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-class")
        val expected = "build-class-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the class on a phone`() = onAPhone {
        // Given
        begin("creation-class")
        val expected = "build-class-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the background on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-background")
        val expected = "build-background-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the background on a phone`() = onAPhone {
        // Given
        begin("creation-background")
        val expected = "build-background-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities by the standard array on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-abilities")
        val expected = "build-abilities-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities by the standard array on a phone`() = onAPhone {
        // Given
        begin("creation-abilities")
        val expected = "build-abilities-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities by point buy with every point spent on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-abilities", thePointBuySpent())
        val expected = "build-point-buy-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the abilities by point buy with every point spent on a phone`() = onAPhone {
        // Given
        begin("creation-abilities", thePointBuySpent())
        val expected = "build-point-buy-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the skills and spells on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-skills")
        val expected = "build-skills-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the skills and spells on a phone`() = onAPhone {
        // Given
        begin("creation-skills")
        val expected = "build-skills-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the name on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-name", theNameAsked())
        val expected = "build-name-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the name on a phone`() = onAPhone {
        // Given
        begin("creation-name", theNameAsked())
        val expected = "build-name-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a name typed on a desktop`() = inADesktopWindow {
        // Given
        named()
        val expected = "build-name-typed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a name typed on a phone`() = onAPhone {
        // Given
        named()
        val expected = "build-name-typed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an older book's background among the backgrounds on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-background", theWandererOnOffer())
        scrolledTo("Wanderer")
        val expected = "build-older-background-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an older book's background among the backgrounds on a phone`() = onAPhone {
        // Given
        begin("creation-background", theWandererOnOffer())
        scrolledTo("Wanderer")
        val expected = "build-older-background-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an older book's background raising any abilities on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-abilities", theWanderersRaises())
        scrolledToLast("CHA")
        val expected = "build-any-raises-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an older book's background raising any abilities on a phone`() = onAPhone {
        // Given
        begin("creation-abilities", theWanderersRaises())
        scrolledToLast("CHA")
        val expected = "build-any-raises-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the origin feat an older book's background asks on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-skills", theWanderersFeat())
        scrolledToLast("Skilled")
        val expected = "build-background-feat-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the origin feat an older book's background asks on a phone`() = onAPhone {
        // Given
        begin("creation-skills", theWanderersFeat())
        scrolledToLast("Skilled")
        val expected = "build-background-feat-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the review on a desktop`() = inADesktopWindow {
        // Given
        begin("creation-review")
        val expected = "build-review-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the review on a phone`() = onAPhone {
        // Given
        begin("creation-review")
        val expected = "build-review-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    /** Begins a run on the old road from the shelf making a hero at the moment recorded as [at], or with [creation] in its place. */
    private fun ComposeUiTest.begin(at: String, creation: Creation = RecordedView.of(at).creation) {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = makingAHero(at, creation = creation)) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(creation.heading).fetchSemanticsNodes().isNotEmpty() }
        pointerAway()
    }

    /** Scrolled to the last of the picks labelled [text], so the group it ends is in view whole. */
    private fun ComposeUiTest.scrolledToLast(text: String) {
        onAllNodesWithText(text).onLast().performScrollTo()
        pointerAway()
    }

    /** The page scrolled until [text] is in view, the pointer then taken off it. */
    private fun ComposeUiTest.scrolledTo(text: String) {
        onNodeWithText(text).performScrollTo()
        pointerAway()
    }

    /** At the step that asks the hero's name, another typed in its field, then Esc, so no cursor blinks in the picture. */
    private fun ComposeUiTest.named() {
        begin("creation-name", theNameAsked())
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText)).performScrollTo().apply {
            performTextClearance()
            performTextInput("Bruni Ironhold")
            performKeyInput { pressKey(Key.Escape) }
        }
        pointerAway()
    }

    private fun ComposeUiTest.askedTheQuestion() {
        begin(WAYS_IN)
        press("Answer a question", "How do you like to play?")
    }

    private fun ComposeUiTest.answered() {
        askedTheQuestion()
        press("With magic", "With magic: heroes for you")
    }

    private fun ComposeUiTest.atTheReadyHeroes() {
        begin(WAYS_IN)
        press("Pick a ready hero", "Human Cleric")
    }

    private fun ComposeUiTest.readingAHerosDetails() {
        atTheReadyHeroes()
        onNodeWithContentDescription("Details of Human Fighter").performScrollTo().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("Gear: Longsword", substring = true).fetchSemanticsNodes().isNotEmpty() }
        pointerAway()
    }

    private fun ComposeUiTest.press(label: String, then: String) {
        onNodeWithText(label).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(then).fetchSemanticsNodes().isNotEmpty() }
        pointerAway()
    }

    /** Takes the pointer off whatever it last pressed, so no control is drawn as hovered in the picture. */
    private fun ComposeUiTest.pointerAway() {
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        waitForIdle()
    }

    private companion object {
        const val WAYS_IN = "creation-ways-in"
    }
}
