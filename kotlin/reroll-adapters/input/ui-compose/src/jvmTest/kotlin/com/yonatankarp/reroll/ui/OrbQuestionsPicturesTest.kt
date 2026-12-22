package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.FIGHT_PAINTED
import com.yonatankarp.reroll.ui.fixtures.JOURNAL
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.Stop
import com.yonatankarp.reroll.ui.fixtures.THE_FIGHT_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.Walk
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test

/**
 * Chromatic Orb's two questions in the fight on the road, with the words dnd-view gives them, as pictures at a desktop's
 * 1280 by 800 and a phone's 400 by 860: the orb's type, and where it leaps among the foes still standing. Each is compared
 * with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class OrbQuestionsPicturesTest {
    private val types = listOf("Acid", "Cold", "Fire", "Lightning", "Poison", "Thunder").map { ChoiceGroup.Choice(Option.Id(it), it, null) }
    private val leaps = listOf("rearguard:chief-1" to "Leap to Goblin Chief (21 HP)", "rearguard:goblin-warrior-1" to "Leap to Goblin Warrior (10 HP)")
        .map { (id, label) -> ChoiceGroup.Choice(Option.Id(id), label, null) }

    @Test fun `the orb's type asked on a desktop`() = inADesktopWindow { shown("choose-orb-type-desktop", asked("combat-first-turn", "Which type of orb?", types)) }

    @Test fun `the orb's type asked on a phone`() = onAPhone { shown("choose-orb-type-phone", asked("combat-first-turn", "Which type of orb?", types)) }

    @Test fun `the orb's leap asked on a desktop`() = inADesktopWindow { shown("choose-leap-desktop", asked("combat-begun", "Where does the orb leap?", leaps)) }

    @Test fun `the orb's leap asked on a phone`() = onAPhone { shown("choose-leap-phone", asked("combat-begun", "Where does the orb leap?", leaps)) }

    /** The question asked over the fight recorded as [view], so the foes it offers stand on the board. */
    private fun asked(view: String, prompt: String, choices: List<ChoiceGroup.Choice>): Walk {
        val recorded = RecordedView.of(view).combat
        val fight = Combat(recorded.title, recorded.fighters, recorded.board)
        val here = Stop(THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)), listOf(ChoiceGroup(null, choices)), picture = FIGHT_PAINTED, prompt = prompt)
        return Walk(mapOf("orb" to here), Seed("1"), "orb", RecordedView.of("sheet-in-a-fight").party, fight = fight)
    }

    private fun DesktopComposeUiTest.shown(expected: String, walk: Walk) {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
