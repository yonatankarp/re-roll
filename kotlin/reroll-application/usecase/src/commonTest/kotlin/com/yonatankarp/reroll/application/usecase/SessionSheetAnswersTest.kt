package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Outfitter
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.fixtures.theHerosGear
import com.yonatankarp.reroll.application.fixtures.theHoundsTricks
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4 through the outfitter, whose rows carry answers whether or not they are offered: the
// hero's luck spent and time taken, which the goblin's cost offers the hero, and a lantern and a rope, which nothing
// offers; the hound's bite and fetch, the same two answers on another's sheet.
class SessionSheetAnswersTest {
    private val outfitter = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = Outfitter)))

    private fun atTheCost() = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = outfitter).answering("0")

    @Test
    fun `at the goblins cost the heros sheet draws both costs offered the lantern not offered and the rope with none`() {
        // Given
        val expected = theHerosGear(
            luck = Sheet.Answer(Cost.SpendLuck.option, "Spend", null, offered = true),
            time = Sheet.Answer(Cost.TakeTime.option, "Take", "Between fights", offered = true),
            lantern = Sheet.Answer(Option.Id("light"), "Light", "In the dark", offered = false),
            rope = null,
        )

        // When
        val actual = atTheCost().party.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the goblins cost the hounds sheet answers nothing for the hero and draws the hinted answer not offered`() {
        // Given
        val expected = theHoundsTricks(bite = null, fetch = Sheet.Answer(Cost.TakeTime.option, "Fetch", "When called", offered = false))

        // When
        val actual = atTheCost().party.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the road whose choices are the storys the heros costs are drawn only where hinted and never offered`() {
        // Given
        val expected = theHerosGear(
            luck = null,
            time = Sheet.Answer(Cost.TakeTime.option, "Take", "Between fights", offered = false),
            lantern = Sheet.Answer(Option.Id("light"), "Light", "In the dark", offered = false),
            rope = null,
        )

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = outfitter).party.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended no answer is offered and only the hinted are drawn`() {
        // Given
        val expected = theHerosGear(
            luck = null,
            time = Sheet.Answer(Cost.TakeTime.option, "Take", "Between fights", offered = false),
            lantern = Sheet.Answer(Option.Id("light"), "Light", "In the dark", offered = false),
            rope = null,
        )

        // When
        val actual = atTheCost().answering("takeTime", "spendLuck", "0").party.first()

        // Then
        assertEquals(expected, actual)
    }
}
