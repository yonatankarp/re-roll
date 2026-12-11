package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.A_GOBLIN_STRIKES
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.END_HERE
import com.yonatankarp.reroll.ui.fixtures.HELD_FAST
import com.yonatankarp.reroll.ui.fixtures.KEEP_PLAYING
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.MENU
import com.yonatankarp.reroll.ui.fixtures.NO_ATTIC
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.RESTART
import com.yonatankarp.reroll.ui.fixtures.SHORTBOW_DETAIL
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.STAND_FIRM
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TO_THE_FIGHT
import com.yonatankarp.reroll.ui.fixtures.TO_THE_SIDE
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.TURN_HOME
import com.yonatankarp.reroll.ui.fixtures.UNDO
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.boundsOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.pressOnTheBar
import com.yonatankarp.reroll.ui.fixtures.tagged
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PlayTest {
    private val turningHome = ChoiceGroup.Choice(TURN_HOME, TURNING_HOME, null)

    @Test
    fun `the page reads the scene and then what happened on the way`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight")) }
        val expected = listOf(THE_AMBUSH_READS, A_GOBLIN_STRIKES)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choices are numbered across their groups under each group's heading`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight")) }
        val expected = listOf(TO_THE_FIGHT, "1", "2", TO_THE_SIDE, "3", "4", "5")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice shows its small print`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight")) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(SHORTBOW_DETAIL, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the choice that ends the adventure early says so`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = listOf(TURNING_HOME)

        // When
        val actual = onAllNodesWithText(ENDS_HERE, substring = true).fetchSemanticsNodes().map { node ->
            node.config[SemanticsProperties.Text].first { it.text != ENDS_HERE && it.text.toIntOrNull() == null }.text
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing a choice sends it up`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theOldRoadAt("road"), onChoose = { chosen += it.option }) }
        val expected = listOf(UP_THE_HILL)

        // When
        onNodeWithText("Take the hill path", substring = true).performClick()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number key picks the choice of that number with nothing pressed first`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theOldRoadAt("fight"), onChoose = { chosen += it.option }) }
        val expected = listOf(STAND_FIRM)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Four) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number past the last choice picks nothing`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theOldRoadAt("road"), onChoose = { chosen += it.option }) }
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Three) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no number key picks a choice while one is being asked about`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theOldRoadAt("road", asking = turningHome), onChoose = { chosen += it.option }) }
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's button sends up that the party's drawer is to open`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road"), onParty = { pressed += PARTY }) }
        val expected = listOf(PARTY)

        // When
        pressOnTheBar(PARTY)
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the question of leaving is asked over the page while the screen has it open`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent {
            aPlay(theOldRoadAt("road", open = PlayScreen.Open.Leaving), onClose = { pressed += KEEP_PLAYING }, onMenu = { pressed += LEAVE })
        }
        val expected = listOf(KEEP_PLAYING, LEAVE)

        // When
        onNodeWithText(KEEP_PLAYING).performClick()
        onNodeWithText(LEAVE).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    // The question's dialog holds the keyboard, so the number key that raised it is let go unseen by the page.
    @Test
    fun `a number key that raised a question picks again once the question is put away`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        var screen by mutableStateOf(theOldRoadAt("road"))
        setContent {
            aPlay(screen, onChoose = { chosen += it.option; screen = theOldRoadAt("road", asking = it) }, onClose = { screen = theOldRoadAt("road") })
        }
        onAllNodes(isRoot()).onFirst().performKeyInput { keyDown(Key.Two) }
        waitForIdle()
        onAllNodes(isRoot()).onFirst().performKeyInput { keyUp(Key.Two) }
        onNodeWithText(KEEP_PLAYING).performClick()
        val expected = listOf(TURN_HOME, TURN_HOME)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Two) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked whether to end the adventure with the choice named`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", asking = turningHome)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("“$TURNING_HOME” ends this adventure", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ending the adventure there and keeping on playing are each sent up`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent {
            aPlay(theOldRoadAt("road", asking = turningHome), onEndHere = { pressed += END_HERE }, onClose = { pressed += KEEP_PLAYING })
        }
        val expected = listOf(KEEP_PLAYING, END_HERE)

        // When
        onNodeWithText(KEEP_PLAYING).performClick()
        onNodeWithText(END_HERE).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused answer is told above the choices`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fight", refusal = HELD_FAST)) }
        val expected = true

        // When
        val actual = boundsOf(HELD_FAST).bottom <= boundsOf(TO_THE_FIGHT).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending is headed by its title in place of the choices`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("safe-road")) }
        val expected = listOf("The Road Is Safe", PLAY_AGAIN, BACK_TO_THE_MENU) to emptyList<String>()

        // When
        val shown = expected.first.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }
        val actual = shown to listOf("1").filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending tells what the run counted`() = inADesktopWindow {
        // Given
        val counted = aWalkOnTheOldRoad(at = "safe-road").copy(tally = listOf("3 foes defeated", "1 level gained"))
        setContent { aPlay(theOldRoadOn(Page.of(counted))) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("3 foes defeated · 1 level gained").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending of a run that counted nothing tells no tally`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("safe-road")) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(" · ", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's death is told as such`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("fallen")) }
        val expected = listOf("You have died", "Your story ends here, whatever became of your companions.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat the hero lives through is the party's fall`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("overrun")) }
        val expected = listOf("Your party has fallen", "Nobody is left standing to carry on.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end is told as one`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("hollow")) }
        val expected = listOf("A dead end", "The story has no choices left to offer you.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `play again and the way back to the menu are each sent up`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("home"), onPlayAgain = { pressed += PLAY_AGAIN }, onMenu = { pressed += BACK_TO_THE_MENU }) }
        val expected = listOf(PLAY_AGAIN, BACK_TO_THE_MENU)

        // When
        onNodeWithText(PLAY_AGAIN).performClick()
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu's back to the menu sends up the way to leave, not the ending's way back`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu), onMenu = { pressed += PLAY_AGAIN }, onLeave = { pressed += MENU }) }
        val expected = listOf(MENU)

        // When
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer shows the player's sheet, its title, the line under it and its words`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Party)) }
        val expected = listOf("Ash", "Human fighter, level 1", "Poisoned")

        // When
        val actual = expected.filter { onAllNodes(hasText(it) and hasClickAction().not()).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the running head stands on one line`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", party = false)) }
        val expected = 1

        // When
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(AMBUSH_ON_THE_OLD_ROAD).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val actual = layouts.single().lineCount

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop at the largest text every button of the menu keeps a fingertip's room and its label on one line`() =
        inADesktopWindow {
            // Given
            setContent { atTextSize(TextSize.Largest) { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu)) } }
            val expected = emptyList<String>()

            // When
            val actual = MENU_BUTTONS.filterNot { keepsItsRoom(it) }

            // Then
            assertEquals(expected, actual)
        }

    @Test
    fun `on a desktop at huge text every button of the menu keeps a fingertip's room and its label on one line`() =
        inADesktopWindow {
            // Given
            setContent { atTextSize(TextSize.Huge) { aPlay(theOldRoadAt("road", open = PlayScreen.Open.Menu)) } }
            val expected = emptyList<String>()

            // When
            val actual = MENU_BUTTONS.filterNot { keepsItsRoom(it) }

            // Then
            assertEquals(expected, actual)
        }

    @Test
    fun `on a desktop the running head starts at the page's edge, as the title under it`() =
        inADesktopWindow {
            // Given
            setContent { aPlay(theOldRoadAt("safe-road")) }
            val expected = onNodeWithText(THE_ROAD_IS_SAFE).getUnclippedBoundsInRoot().left

            // When
            val actual = onNodeWithText(AMBUSH_ON_THE_OLD_ROAD).getUnclippedBoundsInRoot().left

            // Then
            assertEquals(expected, actual)
        }

    @Test
    fun `a run with no party has its party button said to be unavailable`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road", party = false)) }
        val expected = true

        // When
        val actual = SemanticsProperties.Disabled in onNodeWithContentDescription(PARTY).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played says so and leads back to the menu`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Refused(Notice(CANNOT_BE_PLAYED, listOf(NO_ATTIC)))), onMenu = { pressed += BACK_TO_THE_MENU }) }
        val expected = 1 to listOf(BACK_TO_THE_MENU)

        // When
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        val actual = onAllNodesWithText(CANNOT_BE_PLAYED).fetchSemanticsNodes().size to pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing to paint the page shows a plate in the painting's place`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road").copy(picture = null)) }
        val expected = 1 to 0

        // When
        val actual = tagged(PLATE) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the painting is on the left page beside the story`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road")) }
        val expected = true

        // When
        val actual = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot().right <= boundsOf(THE_ROAD_READS).left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the painting is across the top of the page above the story`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("road"), WidthClass.Phone) }
        val expected = true

        // When
        val actual = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot().bottom <= boundsOf(THE_ROAD_READS).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the painting across the top is taller than on a phone`() = inATabletWindow {
        // Given
        setContent { aPlay(theOldRoadAt("road"), WidthClass.Tablet) }
        val expected = true

        // When
        val painting = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = painting.bottom - painting.top > Sizes.banner &&
            painting.bottom <= boundsOf(THE_ROAD_READS).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone every choice of a fight is in view with nothing scrolled`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadAt("fight"), WidthClass.Phone) }
        val expected = true

        // When
        val lastChoice = onNodeWithText(RUN_FOR_IT_LABEL).fetchSemanticsNode()
        val actual = lastChoice.boundsInRoot.height == lastChoice.size.height.toFloat()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone every choice of a fight stays in view with nothing scrolled where the text measures taller, the painting giving way`() = onAPhone {
        // Given
        setContent { atTextSize(TextSize.Larger) { aPlay(theOldRoadAt("fight"), WidthClass.Phone) } }
        val expected = true

        // When
        val lastChoice = onNodeWithText(RUN_FOR_IT_LABEL).fetchSemanticsNode()
        val actual = lastChoice.boundsInRoot.height == lastChoice.size.height.toFloat()

        // Then
        assertEquals(expected, actual)
    }

    /** [content] with its text at [size], as the frame sets it. */
    @Composable
    private fun atTextSize(size: TextSize, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * size.percent / PERCENT)) { content() }
    }

    /** Whether the button labelled [label] is at least a fingertip each way, and its label set on one line. */
    private fun ComposeUiTest.keepsItsRoom(label: String): Boolean {
        val button = onNode(hasText(label) and hasClickAction()).getUnclippedBoundsInRoot()
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return button.width >= Sizes.fingertip && button.height >= Sizes.fingertip && layouts.single().lineCount == 1
    }

    private companion object {
        const val RUN_FOR_IT_LABEL = "Run for it"

        /** The Menu's buttons during a run, as it goes on. */
        val MENU_BUTTONS = listOf(UNDO, RESTART, BACK_TO_THE_MENU, SMALLER, LARGER)

        /** A text size's percent as a share of the book's own. */
        const val PERCENT = 100f

        /** The running head of the old road's pages: its adventure's title. */
        const val AMBUSH_ON_THE_OLD_ROAD = "Ambush on the Old Road"

        /** The title of the old road's ending where the road is safe, under its running head. */
        const val THE_ROAD_IS_SAFE = "The Road Is Safe"
    }
}
