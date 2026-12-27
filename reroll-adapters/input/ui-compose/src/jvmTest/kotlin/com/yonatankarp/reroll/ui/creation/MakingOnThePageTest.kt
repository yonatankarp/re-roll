package com.yonatankarp.reroll.ui.creation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.SHIELD
import com.yonatankarp.reroll.ui.table.PAINTING
import com.yonatankarp.reroll.ui.table.PLATE
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals

// Making a hero on the game screen: the step in place of the choices, the hero beside it, a pick's details in a
// drawer, and the keys.
@OptIn(ExperimentalTestApi::class)
class MakingOnThePageTest {
    private fun theStep(at: String, open: PlayScreen.Open? = null) = theOldRoadOn(Page.of(HeroInTheMaking(at)), open = open)

    private val strength = "Carries Battleaxe, Heavy Crossbow, Chain Mail, Shield, Gaming Set"

    private val dwarfFighter = "Level 1 Dwarf Fighter · Soldier"

    @Test
    fun `on a desktop the hero being made takes the left page in place of the painting`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep("creation-species")) }
        val expected = true to 0

        // When
        val actual = onAllNodesWithText(strength).fetchSemanticsNodes().isNotEmpty() to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the hero being made is drawn once, with nothing to fold`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep("creation-species")) }
        val expected = 1 to 0

        // When
        val actual = onAllNodesWithText(dwarfFighter).fetchSemanticsNodes().size to
            onAllNodesWithContentDescription(YOUR_HERO).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the hero's abilities are read on its shields, each its modifier and score`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep("creation-species")) }
        val expected = listOf(
            listOf("STR", "+3", "17"), listOf("DEX", "+2", "15"), listOf("CON", "+1", "13"),
            listOf("INT", "-1", "8"), listOf("WIS", "+1", "12"), listOf("CHA", "+0", "10"),
        )

        // When
        val actual = onAllNodes(hasTestTag(SHIELD)).fetchSemanticsNodes().map { shield -> shield.config[SemanticsProperties.Text].map { it.text } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the hero's hit points, armour, speed and initiative are read on its card`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep("creation-species")) }
        val expected = listOf("HP", "12", "AC", "19", "Speed", "30 ft", "Initiative", "+2")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the hero being made is folded above the step, its title in view`() = inATabletWindow {
        // Given
        setContent { aPlay(theStep("creation-species"), WidthClass.Tablet) }
        val expected = true to false

        // When
        val actual = onAllNodesWithText(dwarfFighter).fetchSemanticsNodes().isNotEmpty() to
            onAllNodesWithText(strength).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick pressed on the next step while it still comes in is not given`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theStep("creation-species"))
        setContent { aPlay(screen, onPick = { given += it }) }
        waitForIdle()
        mainClock.autoAdvance = false
        val expected = emptyList<Option.Id>()

        // When
        screen = theStep("creation-class")
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Barbarian").performClick()
        mainClock.advanceTimeByFrame()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the hero being made is folded above the step, its title in view`() = onAPhone {
        // Given
        setContent { aPlay(theStep("creation-species"), WidthClass.Phone) }
        val expected = true to false

        // When
        val actual = onAllNodesWithText(dwarfFighter).fetchSemanticsNodes().isNotEmpty() to
            onAllNodesWithText(strength).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the hero being made heads the page, under no painting`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = makingAHero("creation-class")) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("Choose your class").fetchSemanticsNodes().isNotEmpty() }
        val expected = 0

        // When
        val actual = tagged(PAINTING) + tagged(PLATE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the hero being made unfolds by its button`() = onAPhone {
        // Given
        setContent { aPlay(theStep("creation-species"), WidthClass.Phone) }
        val expected = true

        // When
        onNodeWithContentDescription(YOUR_HERO).performScrollTo().performClick()
        val actual = onAllNodesWithText(strength).fetchSemanticsNodes().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the step heads the page alone, the scene's words left to the story it begins`() = inADesktopWindow {
        // Given
        setContent { aPlay(theStep("creation-ways-in")) }
        val expected = listOf(false, false, true)

        // When
        val actual = listOf(THE_ROAD_TITLE, "hoose your character.", "Who will you play?").map {
            onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key gives the pick its seal shows while a hero is made, never as one of the page's choices`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<ChoiceGroup.Choice>()
        val given = mutableListOf<Option.Id>()
        setContent { aPlay(theStep("creation-species"), onChoose = { chosen += it }, onPick = { given += it }) }
        waitForIdle()
        val expected = emptyList<ChoiceGroup.Choice>() to listOf(Option.Id("species:srd52:species/elf"))

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Three) }
        val actual = chosen.toList() to given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick pressed once the page has come in is sent up`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        setContent { aPlay(theStep("creation-species"), onPick = { given += it }) }
        waitForIdle()
        val expected = listOf(Option.Id("species:srd52:species/elf"))

        // When
        onNodeWithText("Elf").performScrollTo().performClick()
        val actual = given.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details are read in their drawer, headed by its label`() = inADesktopWindow {
        // Given
        val fighter = RecordedView.of("creation-ways-in").creation.doors[0].choices[1]
        setContent { aPlay(theStep("creation-ways-in", PlayScreen.Open.Details(fighter))) }
        val expected = listOf("Human Fighter", "Hollis Brand · Level 1 · Soldier", "STR 15", "Gear: Longsword, Shortbow, Chain Mail, Shield")

        // When
        val actual = expected.filter { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details are put away by their Close`() = inADesktopWindow {
        // Given
        var closed = 0
        val fighter = RecordedView.of("creation-ways-in").creation.doors[0].choices[1]
        setContent { aPlay(theStep("creation-ways-in", PlayScreen.Open.Details(fighter)), onClose = { closed++ }) }
        val expected = 1

        // When
        onNodeWithContentDescription("Close").performClick()
        val actual = closed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score raised by the keyboard keeps the focus on its plus, so it can be raised again`() = inADesktopWindow {
        // Given
        val raise = Option.Id("scores:str=8,dex=14,con=13,int=15,wis=12,cha=10")
        val answers = WatchedAnswers()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = makingAHero("creation-abilities", mapOf(raise to "creation-abilities")), answers = answers) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("Raising one score swaps it with the next.").fetchSemanticsNodes().isNotEmpty() }
        val dexterity = onNodeWithContentDescription("$RAISE Dexterity").performScrollTo()
        dexterity.requestFocus()
        val expected = listOf(raise) to true

        // When
        dexterity.performKeyInput { pressKey(Key.Enter) }
        waitUntil(timeoutMillis = PATIENCE) { answers.asked.isNotEmpty() }
        waitForIdle()
        val actual = answers.asked.map { it.first } to dexterity.fetchSemanticsNode().config[SemanticsProperties.Focused]

        // Then
        assertEquals(expected, actual)
    }
}
