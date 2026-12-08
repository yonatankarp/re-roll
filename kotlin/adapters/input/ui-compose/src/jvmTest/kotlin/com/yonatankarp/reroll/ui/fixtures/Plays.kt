package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.Play
import com.yonatankarp.reroll.ui.table.PlayScreen

/**
 * The game screen of a run of the old road standing at [stop], painted with [picture], with a choice being asked
 * about ([asking]), the last answer's [refusal], and the party unless [party] is false.
 */
fun theOldRoadAt(
    stop: String,
    asking: ChoiceGroup.Choice? = null,
    refusal: String? = null,
    party: Boolean = true,
    picture: ImageBitmap? = OLD_ROAD_PAINTING,
): PlayScreen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(at = stop, party = if (party) aWalkOnTheOldRoad().party else emptyList())), picture, asking, refusal)

/** The game screen of a run of the old road showing [page], painted with [picture]. */
fun theOldRoadOn(page: Page, picture: ImageBitmap? = OLD_ROAD_PAINTING, asking: ChoiceGroup.Choice? = null, refusal: String? = null) =
    PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Playing(page), picture, refusal, asking)

/** The game screen drawing [screen] at [width] in the book's look, each of its presses sent where given. */
@Composable
fun aPlay(
    screen: PlayScreen,
    width: WidthClass = WidthClass.Desktop,
    onChoose: (ChoiceGroup.Choice) -> Unit = {},
    onEndHere: () -> Unit = {},
    onKeepPlaying: () -> Unit = {},
    onPlayAgain: () -> Unit = {},
    onMenu: () -> Unit = {},
) = BookTheme { Play(screen, width, onChoose, onEndHere, onKeepPlaying, onPlayAgain, onMenu) }

/** How many nodes carry [tag], looked for inside what merges them. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.tagged(tag: String): Int = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

/** Where the text holding [text] is drawn, whether or not it is in view. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.boundsOf(text: String): DpRect = onNodeWithText(text, substring = true).getUnclippedBoundsInRoot()
