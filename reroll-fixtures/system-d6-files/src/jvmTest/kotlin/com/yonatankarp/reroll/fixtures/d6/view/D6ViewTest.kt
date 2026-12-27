// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.fixtures.d6.view

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.fixtures.d6.yaml.shippedTable
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as it ships, from bot-4, shown as d6 shows it: checking the treeline asks the goblin's cost, and
// spending luck there is none of fells the goblin and the chief before the story cuts to the arrows.
class D6ViewTest {
    private fun anAmbush(vararg answers: String): Session =
        answers.fold(shippedTable("goblin-ambush").start(Seed("bot-4"), emptyMap())) { session, answer ->
            when (val answered = session.answer(Option.Id(answer))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("The answer $answer was refused: ${answered.reason.said}")
            }
        }

    private fun plain(id: String, label: String) = ChoiceGroup.Choice(Option.Id(id), label, null)

    @Test
    fun `the roads choices are listed plainly in the order the story offers them`() {
        // Given
        val expected = listOf(ChoiceGroup(null, listOf(plain("0", "Check the treeline"), plain("1", "Turn back and warn the village"))))

        // When
        val actual = anAmbush().choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins cost is listed plainly in the order d6 offers it`() {
        // Given
        val expected = listOf(ChoiceGroup(null, listOf(plain("spendLuck", "Spend your luck"), plain("takeTime", "Take your time"))))

        // When
        val actual = anAmbush("0").choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `d6 has no words for luck spent or a foe falling`() {
        // Given
        val expected = listOf(Line(Line.Kind.Scene, "Arrows hiss out of the pines as the goblins rush the road."))

        // When
        val actual = anAmbush("0", "takeTime", "spendLuck").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `d6 has no words for a fight beginning`() {
        // Given
        val expected = emptyList<Line>()

        // When
        val actual = anAmbush("0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `d6 shows no sheet once luck is spent`() {
        // Given
        val expected = emptyList<Sheet>()

        // When
        val actual = anAmbush("0", "takeTime", "spendLuck").party

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no hero dies under d6 of spending luck there was none of`() {
        // Given
        val expected = false

        // When
        val actual = anAmbush("0", "takeTime", "spendLuck").playerDied

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `d6 counts nothing for an ending though the goblin and the chief fell`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = anAmbush("0", "takeTime", "spendLuck").tally

        // Then
        assertEquals(expected, actual)
    }
}
