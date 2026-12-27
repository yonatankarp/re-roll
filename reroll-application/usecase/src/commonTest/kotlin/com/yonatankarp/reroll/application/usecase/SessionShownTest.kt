package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HOUND
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.SplitCost
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4, shown through the chronicle: the hero starts with no luck, takes time over the
// goblin's cost, spends luck there is none of, and gains it back driving the goblins off. The hound follows the hero.
class SessionShownTest {
    private fun hero(luck: String, vararg tags: String) =
        Sheet(ActorId.PLAYER, "The hero", null, listOf(Sheet.Row("Luck", luck)), tags.toList())

    private fun choice(id: String, label: String, detail: String? = null) = ChoiceGroup.Choice(Option.Id(id), label, detail)

    @Test
    fun `the roads choices are shown as the plain list the story offers`() {
        // Given
        val expected = listOf(ChoiceGroup(null, listOf(choice("0", "Check the treeline"), choice("1", "Turn back and warn the village"))))

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins cost is shown under its heading and its note with the luck there is to spend`() {
        // Given
        val expected = listOf(
            ChoiceGroup(
                "Cost",
                listOf(choice("spendLuck", "Spend your luck", "You have 0 luck"), choice("takeTime", "Take your time")),
                "Once a scene",
            ),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0").choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins cost drawn under two headings is shown in the order the view draws them`() {
        // Given
        val splitCost = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = SplitCost)))
        val expected = listOf(
            ChoiceGroup("Luck", listOf(choice("spendLuck", "Spend your luck"))),
            ChoiceGroup("Time", listOf(choice("takeTime", "Take your time"))),
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = splitCost).answering("0").choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is offered once the story has ended`() {
        // Given
        val expected = emptyList<ChoiceGroup>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros sheet shows the luck it starts with`() {
        // Given
        val expected = hero("0")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").party.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the heros sheet shows the luck spent and marks it unlucky`() {
        // Given
        val expected = hero("-1", "Unlucky")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck").party.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party shows the heros sheet first and the hounds after it`() {
        // Given
        val expected = listOf(hero("0"), HOUND)

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").party

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero is alive at the start`() {
        // Given
        val expected = false

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").playerDied

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero dies of spending luck there was none of`() {
        // Given
        val expected = true

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck").playerDied

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero lives again once luck is gained back`() {
        // Given
        val expected = false

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").playerDied

        // Then
        assertEquals(expected, actual)
    }
}
