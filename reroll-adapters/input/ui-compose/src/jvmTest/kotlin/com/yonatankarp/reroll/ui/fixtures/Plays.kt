package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.Bars
import com.yonatankarp.reroll.ui.frame.MenuItems
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.Play
import com.yonatankarp.reroll.ui.table.PlayScreen
import com.yonatankarp.reroll.ui.table.bar

/**
 * The game screen of a run of the old road standing at [stop], painted with [picture], with a choice being asked
 * about ([asking]) or else whatever else is [open], the last answer's [refusal], and the party unless [party] is false.
 */
fun theOldRoadAt(
    stop: String,
    asking: ChoiceGroup.Choice? = null,
    refusal: String? = null,
    party: Boolean = true,
    picture: ImageBitmap? = OLD_ROAD_PAINTING,
    open: PlayScreen.Open? = null,
): PlayScreen = theOldRoadOn(
    Page.of(aWalkOnTheOldRoad(at = stop, party = if (party) aWalkOnTheOldRoad().party else emptyList())),
    picture, asking?.let(PlayScreen.Open::EndingEarly) ?: open, refusal,
)

/** The game screen of a run of the old road showing [page], painted with [picture], with [open] over it. */
fun theOldRoadOn(page: Page, picture: ImageBitmap? = OLD_ROAD_PAINTING, open: PlayScreen.Open? = null, refusal: String? = null) =
    PlayScreen(cardOf(THE_OLD_ROAD), PlayScreen.Run.Playing(page), picture, refusal, open)

/**
 * The game screen drawing [screen] at [width] in the book's look, under the bar the frame gives it, with the Menu or
 * More over it as [screen] has them open and on a phone the bar at its foot, each of the player's acts sent where given,
 * and what a sheet offers of paper drawn by [paper].
 */
@Composable
fun aPlay(
    screen: PlayScreen,
    width: WidthClass = WidthClass.Desktop,
    onChoose: (ChoiceGroup.Choice) -> Unit = {},
    onEndHere: () -> Unit = {},
    onClose: () -> Unit = {},
    onPlayAgain: () -> Unit = {},
    onMenu: () -> Unit = {},
    onLeave: () -> Unit = {},
    onParty: () -> Unit = {},
    onSave: () -> Unit = {},
    onRestart: () -> Unit = {},
    onStartAgain: () -> Unit = {},
    onJournal: () -> Unit = {},
    onTab: (PlayScreen.JournalTab) -> Unit = {},
    onSheet: (ActorId) -> Unit = {},
    onAnswer: (Sheet.Answer) -> Unit = {},
    onPick: (Option.Id) -> Unit = {},
    onCamp: () -> Unit = {},
    onRest: (ChoiceGroup.Choice) -> Unit = {},
    onToggleMenu: () -> Unit = {},
    onMore: () -> Unit = {},
    onUndo: () -> Unit = {},
    onWalk: (Combat.Board.Spot) -> Unit = {},
    onPickFighter: (ActorId?) -> Unit = {},
    onPutAwayTheDice: () -> Unit = {},
    onPutAwayTheCues: () -> Unit = {},
    onPutAwayTheSight: () -> Unit = {},
    onBeginCue: (Int) -> Unit = {},
    onMap: () -> Unit = {},
    onPin: (Scene.Id) -> Unit = {},
    still: Boolean = false,
    paper: @Composable (Sheet) -> Unit = {},
) = BookTheme(still = still) {
    val intents = SentUp(
        onChoose = onChoose, onEndHere = onEndHere, onPlayAgain = onPlayAgain, onParty = onParty, onClose = onClose,
        onSave = onSave, onRestart = onRestart, onStartAgain = onStartAgain, onJournal = onJournal, onTab = onTab,
        onSheet = onSheet, onAnswer = onAnswer, onPick = onPick, onCamp = onCamp, onRest = onRest, onMenu = onToggleMenu,
        onMore = onMore, onUndo = onUndo, onWalk = onWalk, onPickFighter = onPickFighter,
        onPutAwayTheDice = onPutAwayTheDice, onPutAwayTheCues = onPutAwayTheCues, onPutAwayTheSight = onPutAwayTheSight,
        onBeginCue = onBeginCue, onMap = onMap, onPin = onPin,
    )
    val bar = screen.bar(intents, onLeave = onLeave)
    Bars(Modifier.paper(), width, bar, menuOpen = false, onMenu = {}, keys = { false }, menu = { MenuItems(bar, TextSize.Regular, {}, SoundSettings(), {}) }) {
        Play(screen, width, intents, onMenu, onLeave, paper)
    }
}

/**
 * The game screen drawing [screen] at [width] in the book's look with no bar above it, so the page has all the window,
 * whose presses go nowhere.
 */
@Composable
fun thePageAlone(screen: PlayScreen, width: WidthClass = WidthClass.Desktop) = BookTheme {
    Play(screen, width, SentUp(onChoose = {}, onEndHere = {}, onPlayAgain = {}, onParty = {}, onClose = {}), onMenu = {})
}

/** How many nodes carry [tag], looked for inside what merges them. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.tagged(tag: String): Int = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

/** Where the text holding [text] is drawn, whether or not it is in view. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.boundsOf(text: String): DpRect = onNodeWithText(text, substring = true).getUnclippedBoundsInRoot()
