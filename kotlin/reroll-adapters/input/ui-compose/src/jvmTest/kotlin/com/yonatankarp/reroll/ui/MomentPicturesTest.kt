package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_LONG_REST_TAKEN
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_LEVELLED
import com.yonatankarp.reroll.ui.fixtures.THE_SHORT_REST_TAKEN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCampAfter
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCampWithTobinDown
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheFind
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevelPicked
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheShortRest
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theLevelBeingPicked
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * The goblin ambush's moments as the old game recorded them, each begun from the shelf so the game is drawn whole, its
 * leather bar and the player's figures above the page, as pictures at a desktop's 1280 by 800 and a phone's 400 by
 * 860: the treasure cards of the first find and of the spoils, Tam's stall before the dagger is bought and its Sell tab
 * after, a skill and a spell gained at level 2 and the spell's details, the level's Hit Points asked, the short rest, the camp, the camp after a short
 * rest, after one that found a member down and after a long one, the party gone up a level, and an ending with
 * what its run counted. Each is compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class MomentPicturesTest {
    @Test
    fun `the first find on a desktop`() = inADesktopWindow { pictured("moment-treasure-desktop", aWalkAtTheFind()) }

    @Test
    fun `the first find on a phone`() = onAPhone { pictured("moment-treasure-phone", aWalkAtTheFind()) }

    @Test
    fun `the spoils on a desktop`() = inADesktopWindow { pictured("moment-spoils-desktop", aWalkAtTheFind("card-spoils")) }

    @Test
    fun `the spoils on a phone`() = onAPhone { pictured("moment-spoils-phone", aWalkAtTheFind("card-spoils")) }

    @Test
    fun `tam's stall on a desktop`() = inADesktopWindow { pictured("shop-desktop", aWalkAtTamsStall()) }

    @Test
    fun `tam's stall on a phone`() = onAPhone { pictured("shop-phone", aWalkAtTamsStall()) }

    @Test
    fun `what tam would buy once the dagger is bought on a desktop`() = inADesktopWindow {
        pictured("shop-sell-desktop", aWalkAtTamsStall("shop-after-buying")) { press("Sell") }
    }

    @Test
    fun `what tam would buy once the dagger is bought on a phone`() = onAPhone {
        pictured("shop-sell-phone", aWalkAtTamsStall("shop-after-buying")) { press("Sell") }
    }

    @Test
    fun `a skill gained at level 2 on a desktop`() = inADesktopWindow { pictured("level-up-skill-desktop", aWalkAtTheLevel()) }

    @Test
    fun `a skill gained at level 2 on a phone`() = onAPhone { pictured("level-up-skill-phone", aWalkAtTheLevel()) }

    @Test
    fun `a spell gained at level 2 on a desktop`() = inADesktopWindow { pictured("level-up-spell-desktop", aWalkAtTheLevel("level-up-spell")) }

    @Test
    fun `a spell gained at level 2 on a phone`() = onAPhone { pictured("level-up-spell-phone", aWalkAtTheLevel("level-up-spell")) }

    @Test
    fun `a spell's details on a desktop`() = inADesktopWindow {
        pictured("level-up-details-desktop", aWalkAtTheLevel("level-up-spell")) { readTheDetails() }
    }

    @Test
    fun `a spell's details on a phone`() = onAPhone {
        pictured("level-up-details-phone", aWalkAtTheLevel("level-up-spell")) { readTheDetails() }
    }

    @Test
    fun `the short rest on a desktop`() = inADesktopWindow { pictured("short-rest-desktop", aWalkInTheShortRest()) }

    @Test
    fun `the short rest on a phone`() = onAPhone { pictured("short-rest-phone", aWalkInTheShortRest()) }

    @Test
    fun `the camp after a short rest on a desktop`() = inADesktopWindow { pictured("rested-short-desktop", aWalkAtTheCampAfter(THE_SHORT_REST_TAKEN)) }

    @Test
    fun `the camp after a short rest on a phone`() = onAPhone { pictured("rested-short-phone", aWalkAtTheCampAfter(THE_SHORT_REST_TAKEN)) }

    @Test
    fun `the camp after a short rest with a member down on a desktop`() = inADesktopWindow {
        pictured("rested-downed-desktop", aWalkAtTheCampWithTobinDown())
    }

    @Test
    fun `the camp after a short rest with a member down on a phone`() = onAPhone {
        pictured("rested-downed-phone", aWalkAtTheCampWithTobinDown())
    }

    @Test
    fun `the camp after a long rest on a desktop`() = inADesktopWindow { pictured("rested-long-desktop", aWalkAtTheCampAfter(THE_LONG_REST_TAKEN)) }

    @Test
    fun `the camp after a long rest on a phone`() = onAPhone { pictured("rested-long-phone", aWalkAtTheCampAfter(THE_LONG_REST_TAKEN)) }

    @Test
    fun `the party gone up a level on a desktop`() = inADesktopWindow { pictured("level-up-party-desktop", aWalkAtTheCampAfter(THE_PARTY_LEVELLED)) }

    @Test
    fun `the party gone up a level on a phone`() = onAPhone { pictured("level-up-party-phone", aWalkAtTheCampAfter(THE_PARTY_LEVELLED)) }

    @Test
    fun `a level's spell picked with the party gone up on a desktop`() =
        inADesktopWindow { pictured("level-up-pick-desktop", aWalkAtTheLevelPicked(theLevelBeingPicked("a spell"), "level-up-spell")) }

    @Test
    fun `a level's spell picked with the party gone up on a phone`() =
        onAPhone { pictured("level-up-pick-phone", aWalkAtTheLevelPicked(theLevelBeingPicked("a spell"), "level-up-spell")) }

    @Test
    fun `the level's hit points asked with the party gone up on a desktop`() =
        inADesktopWindow { pictured("level-up-hit-points-desktop", aWalkAtTheLevelPicked(theLevelBeingPicked("Hit Points", nth = 3), "level-up-hit-points")) }

    @Test
    fun `the level's hit points asked with the party gone up on a phone`() =
        onAPhone { pictured("level-up-hit-points-phone", aWalkAtTheLevelPicked(theLevelBeingPicked("Hit Points", nth = 3), "level-up-hit-points")) }

    @Test
    fun `the camp on a desktop`() = inADesktopWindow { pictured("camp-desktop", aWalkAtTheCamp()) }

    @Test
    fun `the camp on a phone`() = onAPhone { pictured("camp-phone", aWalkAtTheCamp()) }

    @Test
    fun `an ending with what the run counted on a desktop`() = inADesktopWindow { pictured("ending-tally-desktop", aWalkThatCounted()) }

    @Test
    fun `an ending with what the run counted on a phone`() = onAPhone { pictured("ending-tally-phone", aWalkThatCounted()) }

    /** A walk at the end of the old road whose run counted foes and a level, as D&D counts them. */
    private fun aWalkThatCounted() =
        aWalkOnTheOldRoad(at = "safe-road").copy(tally = listOf("4 foes defeated", "1 level gained"))

    private fun ComposeUiTest.pictured(expected: String, walk: Session, there: ComposeUiTest.() -> Unit = {}) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
        there()
        pointerAway()

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun ComposeUiTest.press(label: String) {
        onNodeWithText(label).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.readTheDetails() {
        onNodeWithContentDescription("Details of Burning Hands").performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("Choose Burning Hands").fetchSemanticsNodes().isNotEmpty() }
    }

    /** Takes the pointer off whatever it last pressed, so no control is drawn as hovered in the picture. */
    private fun ComposeUiTest.pointerAway() {
        onAllNodes(isRoot()).onFirst().performMouseInput { moveTo(Offset.Zero) }
        waitForIdle()
    }
}
