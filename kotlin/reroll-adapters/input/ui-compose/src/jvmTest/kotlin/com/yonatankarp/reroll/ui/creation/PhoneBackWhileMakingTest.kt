package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// A phone's Back button or gesture while a hero is made on the old road, as the goblin ambush recorded its steps, doing
// what the bar's Back does: back to every way in from past them, the last step taken back where it can be, and leaving,
// asked first, only with nothing to take back.
@OptIn(ExperimentalTestApi::class)
class PhoneBackWhileMakingTest {
    private val readyHeroes = "Pick a ready hero"

    private val leaving = "Leave this adventure?"

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private val abilities = "Abilities"

    /** Runs begun at the abilities step, taken there from the old road, which the step can be taken back to. */
    private val atTheAbilitiesFromTheRoad = object : StartRun {
        override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>) =
            Started.Playing(HeroInTheMaking("creation-abilities", walk = aWalkOnTheOldRoad(forgiving = true).walkedTo("road")))
    }

    private fun ComposeUiTest.begun(back: PlatformBack, starts: StartRun, shown: String) {
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD), starts = starts) } }
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(BEGIN) }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(shown) }
    }

    private fun ComposeUiTest.atTheWaysIn(back: PlatformBack) = begun(back, makingAHero("creation-ways-in"), readyHeroes)

    @Test
    fun `back from past the ways in looks at every way in again, asking nothing`() = onAPhone {
        // Given
        val back = PlatformBack()
        atTheWaysIn(back)
        onNodeWithText(readyHeroes).performClick()
        waitForIdle()
        val expected = true to false

        // When
        with(back) { pressBack() }
        val actual = shows(readyHeroes) to shows(leaving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back at the ways in, with nothing to take back, asks before leaving`() = onAPhone {
        // Given
        val back = PlatformBack()
        atTheWaysIn(back)
        val expected = true

        // When
        with(back) { pressBack() }
        val actual = shows(leaving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back at a later step takes it back, leaving nothing`() = onAPhone {
        // Given
        val back = PlatformBack()
        begun(back, atTheAbilitiesFromTheRoad, abilities)
        val expected = true to (false to false)

        // When
        with(back) { pressBack() }
        waitUntil(timeoutMillis = PATIENCE) { shows(THE_ROAD_READS) }
        val actual = shows(THE_ROAD_READS) to (shows(leaving) to shows(CHOOSE_AN_ADVENTURE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `back at a later step with nothing to take back asks before leaving`() = onAPhone {
        // Given
        val back = PlatformBack()
        begun(back, makingAHero("creation-abilities"), abilities)
        val expected = true

        // When
        with(back) { pressBack() }
        val actual = shows(leaving)

        // Then
        assertEquals(expected, actual)
    }
}
