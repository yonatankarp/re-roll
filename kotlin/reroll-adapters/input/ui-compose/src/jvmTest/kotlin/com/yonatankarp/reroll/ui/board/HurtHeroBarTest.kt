package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkUpToTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road as the old game recorded it from seed bot-6, Lys down and the wizard Corin Vale hurt on his
// turn: the bar tells his hit points as the turn order does; and walked up to the fight from the road, the bar names
// the hero whose turn the turn order shows.
@OptIn(ExperimentalTestApi::class)
class HurtHeroBarTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight("combat-dying")))

    private val theirTurn = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, THEIR_TURN)

    /** The hit points read out for the hero, each written "now/most": by the bar and by any row of the party. */
    private fun ComposeUiTest.readForTheHero(): List<String> =
        onAllNodes(hasContentDescription("Corin Vale, HP ", substring = true)).fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            .mapNotNull { Regex("Corin Vale, HP (\\d+/\\d+)").find(it)?.groupValues?.get(1) }

    /** The hit points the turn order tells of the hero, whose turn it is, written "now/most". */
    private fun ComposeUiTest.toldByTheTurnOrder(): String {
        val config = onNode(theirTurn).fetchSemanticsNode().config
        val words = config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty() + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        val (now, most) = words.firstNotNullOf { Regex("HP (\\d+) of (\\d+)").find(it) }.destructured
        return "$now/$most"
    }

    @Test
    fun `on a desktop the bar tells the hurt hero's hit points as the turn order does`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight) }
        val expected = toldByTheTurnOrder()

        // When
        val actual = readForTheHero()

        // Then
        assertEquals(listOf(expected), actual.distinct())
    }

    @Test
    fun `on a phone the bar tells the hurt hero's hit points as the turn order does`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = toldByTheTurnOrder()

        // When
        val actual = readForTheHero()

        // Then
        assertEquals(listOf(expected), actual.distinct())
    }

    @Test
    fun `walked up to the fight the bar names the hero the turn order shows, with the same hit points`() = inADesktopWindow {
        // Given
        val walk = (aWalkUpToTheFight().answer(UP_THE_HILL) as Answered.Next).session
        setContent { aPlay(theOldRoadOn(Page.of(walk))) }
        val config = onNode(theirTurn).fetchSemanticsNode().config
        val expected = config[SemanticsProperties.Text].map { it.text }.let { (name, hp) -> "$name, ${hp.replace(" of ", "/")}" }

        // When
        val actual = onAllNodes(hasContentDescription("HP ", substring = true)).fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            .filter { Regex(", HP \\d+/\\d+").containsMatchIn(it) }
            .map { it.substringBefore(", AC") }

        // Then
        assertEquals(listOf(expected), actual)
    }
}
