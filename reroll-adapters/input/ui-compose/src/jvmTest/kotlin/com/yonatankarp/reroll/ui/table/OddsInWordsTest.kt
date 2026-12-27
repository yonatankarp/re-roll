package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Band
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.LocalOddsInWords
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The odds a row tells in words, as the mock's fight rows write them: a thrown dagger, its reach and effect, then even
// odds; a hide, a plain row, a long shot under its label; and a stabilize, likely. With the player's Odds in words
// turned off, no row writes them.

private val THE_DAGGER = ChoiceGroup.Choice(
    Option.Id("throw:dagger|chief"), "Throw Dagger: Goblin Chief (unhurt)", null,
    Figures("Throw Dagger", "thrown, 20 ft", Odds.Bonus(4), "1d4+2"), Band.EvenOdds,
)
private val HIDING = ChoiceGroup.Choice(Option.Id("tactic:hide"), "Hide (Stealth)", "A Stealth check.", band = Band.LongShot)
private val STABILIZING = ChoiceGroup.Choice(Option.Id("tactic:help|bram"), "Stabilize Bram (Medicine)", null, band = Band.Likely)
private val THE_ROWS = listOf(ChoiceGroup(null, listOf(THE_DAGGER, HIDING, STABILIZING)))

@OptIn(ExperimentalTestApi::class)
class OddsInWordsTest {
    @Test
    fun `a fight row writes its odds in words after its reach and effect`() = inADesktopWindow {
        // Given
        setContent { BookTheme { ChoiceList(THE_ROWS, emptySet(), {}) } }
        val expected = 1

        // When
        val actual = onAllNodesWithText(DAGGER_FIGURES).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plain rows write their odds in words under their labels`() = inADesktopWindow {
        // Given
        setContent { BookTheme { ChoiceList(THE_ROWS, emptySet(), {}) } }
        val expected = listOf(1, 1)

        // When
        val actual = listOf(A_LONG_SHOT, LIKELY).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a screen reader hears a fight row's odds in words after its numbers`() = inADesktopWindow {
        // Given
        setContent { BookTheme { ChoiceList(THE_ROWS, emptySet(), {}) } }
        val expected = listOf(DAGGER_SPOKEN)

        // When
        val actual = onAllNodesWithTag(CHOICE_ROW).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with odds in words turned off no row writes them`() = inADesktopWindow {
        // Given
        setContent { BookTheme { CompositionLocalProvider(LocalOddsInWords provides false) { ChoiceList(THE_ROWS, emptySet(), {}) } } }
        val expected = listOf(0, 0, 0, 1)

        // When
        val actual = listOf(EVEN_ODDS, A_LONG_SHOT, LIKELY, DAGGER_FIGURES_ALONE).map {
            onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val DAGGER_FIGURES = "thrown, 20 ft · 1d4+2 · even odds"
        const val DAGGER_FIGURES_ALONE = "thrown, 20 ft · 1d4+2"
        const val DAGGER_SPOKEN = "Throw Dagger: Goblin Chief (unhurt), thrown, 20 ft, 1d4+2, +4, even odds"
        const val EVEN_ODDS = "even odds"
        const val A_LONG_SHOT = "a long shot"
        const val LIKELY = "likely"
    }
}
