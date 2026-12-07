package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.CompositionLocalProvider
import com.yonatankarp.reroll.application.port.input.shown.Line
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.A_GOBLIN_STRIKES
import com.yonatankarp.reroll.ui.fixtures.BACK_TO_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.CANNOT_BE_PLAYED
import com.yonatankarp.reroll.ui.fixtures.END_HERE
import com.yonatankarp.reroll.ui.fixtures.HELD_FAST
import com.yonatankarp.reroll.ui.fixtures.KEEP_PLAYING
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_PAINTING
import com.yonatankarp.reroll.ui.fixtures.PARTY
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.SHORTBOW_DETAIL
import com.yonatankarp.reroll.ui.fixtures.STAND_FIRM
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TO_THE_FIGHT
import com.yonatankarp.reroll.ui.fixtures.TO_THE_SIDE
import com.yonatankarp.reroll.ui.fixtures.TURNING_HOME
import com.yonatankarp.reroll.ui.fixtures.TURN_HOME
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PlayTest {

    private fun at(stop: String, asking: ChoiceGroup.Choice? = null, refusal: String? = null, party: Boolean = true) =
        PlayScreen(
            cardOf(THE_OLD_ROAD),
            PlayScreen.Run.Playing(Page.of(aWalkOnTheOldRoad(at = stop, party = if (party) aWalkOnTheOldRoad().party else emptyList()))),
            OLD_ROAD_PAINTING,
            refusal,
            asking,
        )

    private val turningHome = ChoiceGroup.Choice(TURN_HOME, TURNING_HOME, null)

    @Test
    fun `the page reads the scene and then what happened on the way`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("fight")) }
        val expected = listOf(THE_AMBUSH_READS, A_GOBLIN_STRIKES)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choices are numbered across their groups under each group's heading`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("fight")) }
        val expected = listOf(TO_THE_FIGHT, "1", "2", TO_THE_SIDE, "3", "4", "5")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice shows its small print`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("fight")) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(SHORTBOW_DETAIL, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the choice that ends the adventure early says so`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road")) }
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
        setContent { aPlay(at("road"), onChoose = { chosen += it.option }) }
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
        setContent { aPlay(at("fight"), onChoose = { chosen += it.option }) }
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
        setContent { aPlay(at("road"), onChoose = { chosen += it.option }) }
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
        setContent { aPlay(at("road", asking = turningHome), onChoose = { chosen += it.option }) }
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no number key picks a choice while the party's drawer is open`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(at("road"), onChoose = { chosen += it.option }) }
        onNodeWithText(PARTY).performClick()
        val expected = emptyList<Option.Id>()

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen

        // Then
        assertEquals(expected, actual)
    }

    // The question's dialog holds the keyboard, so the number key that raised it is let go unseen by the page.
    @Test
    fun `a number key that raised a question picks again once the question is put away`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        var screen by mutableStateOf(at("road"))
        setContent {
            aPlay(screen, onChoose = { chosen += it.option; screen = at("road", asking = it) }, onKeepPlaying = { screen = at("road") })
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
        setContent { aPlay(at("road", asking = turningHome)) }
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
            aPlay(at("road", asking = turningHome), onEndHere = { pressed += END_HERE }, onKeepPlaying = { pressed += KEEP_PLAYING })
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
        setContent { aPlay(at("fight", refusal = HELD_FAST)) }
        val expected = true

        // When
        val actual = boundsOf(HELD_FAST).bottom <= boundsOf(TO_THE_FIGHT).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending is headed by its title in place of the choices`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("safe-road")) }
        val expected = listOf("The Road Is Safe", PLAY_AGAIN, BACK_TO_THE_MENU) to emptyList<String>()

        // When
        val shown = expected.first.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }
        val actual = shown to listOf("1").filter { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's death is told as such`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("fallen")) }
        val expected = listOf("You have died", "Your story ends here, whatever became of your companions.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat the hero lives through is the party's fall`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("overrun")) }
        val expected = listOf("Your party has fallen", "Nobody is left standing to carry on.")

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end is told as one`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("hollow")) }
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
        setContent { aPlay(at("home"), onPlayAgain = { pressed += PLAY_AGAIN }, onMenu = { pressed += BACK_TO_THE_MENU }) }
        val expected = listOf(PLAY_AGAIN, BACK_TO_THE_MENU)

        // When
        onNodeWithText(PLAY_AGAIN).performClick()
        onNodeWithText(BACK_TO_THE_MENU).performClick()
        val actual = pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer shows each sheet's figures and words`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road")) }
        val expected = listOf("Ash", "Human fighter, level 1", "9 of 12", "Armour class", "Poisoned", "Wren", "7 of 7")

        // When
        onNodeWithText(PARTY).performClick()
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with no party has no party button`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road", party = false)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(PARTY).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be played says so and leads back to the menu`() = inADesktopWindow {
        // Given
        val pressed = mutableListOf<String>()
        setContent { aPlay(PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Refused), onMenu = { pressed += BACK_TO_THE_MENU }) }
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
        setContent { aPlay(at("road").copy(picture = null)) }
        val expected = 1 to 0

        // When
        val actual = tagged(PLATE) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the painting is on the left page beside the story`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road")) }
        val expected = true

        // When
        val actual = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot().right <= boundsOf(THE_ROAD_READS).left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the painting is across the top of the page above the story`() = onAPhone {
        // Given
        setContent { aPlay(at("road"), WidthClass.Phone) }
        val expected = true

        // When
        val actual = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot().bottom <= boundsOf(THE_ROAD_READS).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the painting across the top is taller than on a phone`() = inATabletWindow {
        // Given
        setContent { aPlay(at("road"), WidthClass.Tablet) }
        val expected = true

        // When
        val painting = onNodeWithTag(PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val actual = painting.bottom - painting.top > Sizes.banner &&
            painting.bottom <= boundsOf(THE_ROAD_READS).top

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a painting filling the left page would enlarge past sharp is shown whole above the scene's title`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road").copy(picture = ROAD_PAINTING)) }
        val expected = listOf(1, 0, 1)

        // When
        val whole = onNodeWithTag(WHOLE_PAINTING, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val captioned = if (whole.bottom <= boundsOf(THE_ROAD_TITLE).top) 1 else 0
        val actual = listOf(tagged(WHOLE_PAINTING), tagged(PAINTING), captioned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover that fills the left page at one pixel to a dp is shown whole on a screen of two`() = runDesktopComposeUiTest(DENSE_WIDTH, DENSE_HEIGHT) {
        // Given
        setContent { CompositionLocalProvider(LocalDensity provides Density(2f)) { aPlay(at("fight")) } }
        val expected = 1 to 0

        // When
        val actual = tagged(WHOLE_PAINTING) to tagged(PAINTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene opened by its drop cap reads out whole`() = inADesktopWindow {
        // Given
        setContent { aPlay(at("road")) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(THE_ROAD_READS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone every choice of a fight is in view with nothing scrolled`() = onAPhone {
        // Given
        setContent { aPlay(at("fight"), WidthClass.Phone) }
        val expected = true

        // When
        val lastChoice = onNodeWithText(RUN_FOR_IT_LABEL).fetchSemanticsNode()
        val actual = lastChoice.boundsInRoot.height == lastChoice.size.height.toFloat()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene longer than two lines runs on under its drop cap past one that fits beside it`() = inADesktopWindow {
        // Given
        setContent {
            BookTheme {
                Column(Modifier.width(PAGE_WIDTH)) {
                    StoryLines(listOf(Line(Line.Kind.Scene, THE_ROAD_READS)))
                    StoryLines(listOf(Line(Line.Kind.Scene, THE_AMBUSH_READS)))
                }
            }
        }
        val expected = true

        // When
        val actual = heightOf(THE_ROAD_READS) > heightOf(THE_AMBUSH_READS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of two lines stands beside its drop cap no taller than a scene of one`() = inADesktopWindow {
        // Given
        setContent {
            BookTheme {
                Column(Modifier.width(PAGE_WIDTH)) {
                    StoryLines(listOf(Line(Line.Kind.Scene, TWO_LINES_READ)))
                    StoryLines(listOf(Line(Line.Kind.Scene, THE_AMBUSH_READS)))
                }
            }
        }
        val expected = heightOf(THE_AMBUSH_READS)

        // When
        val actual = heightOf(TWO_LINES_READ)

        // Then
        assertEquals(expected, actual)
    }

    private fun ComposeUiTest.heightOf(text: String): Dp = boundsOf(text).let { it.bottom - it.top }

    private fun ComposeUiTest.tagged(tag: String): Int = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun ComposeUiTest.boundsOf(text: String): DpRect = onNodeWithText(text, substring = true).getUnclippedBoundsInRoot()

    @Composable
    private fun aPlay(
        screen: PlayScreen,
        width: WidthClass = WidthClass.Desktop,
        onChoose: (ChoiceGroup.Choice) -> Unit = {},
        onEndHere: () -> Unit = {},
        onKeepPlaying: () -> Unit = {},
        onPlayAgain: () -> Unit = {},
        onMenu: () -> Unit = {},
    ) = BookTheme { Play(screen, width, onChoose, onEndHere, onKeepPlaying, onPlayAgain, onMenu) }

    private companion object {
        /** A desktop window of 1280 by 800 dp on a screen of two pixels to a dp. */
        const val DENSE_WIDTH = 2560
        const val DENSE_HEIGHT = 1600

        const val RUN_FOR_IT_LABEL = "Run for it"

        /** A scene that reads in two lines beside the drop cap on a page [PAGE_WIDTH] wide. */
        const val TWO_LINES_READ = "The old road climbs east between the pines. Somewhere ahead a crow calls twice."

        /** About as wide as a desktop's right page. */
        val PAGE_WIDTH = 500.dp
    }
}
