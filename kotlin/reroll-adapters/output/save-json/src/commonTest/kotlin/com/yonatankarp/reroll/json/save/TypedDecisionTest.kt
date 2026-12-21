package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.aRunStart
import com.yonatankarp.reroll.json.fixtures.aRunStartWith
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.json.fixtures.theBell
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A decision that takes typed text is saved with what may be typed, so a run taken up again still takes it; any other
// decision is written as it always was.
class TypedDecisionTest {
    private val theBellCalledOut =
        Decision(theBell.id, theBell.actor, theBell.prompt, theBell.options, theBell.resume, text = TextAnswer("Call", 12))

    private fun aRunWaitingOn(bell: Decision<*, *>) = when (bell) {
        theBell -> aRunStart(events = listOf(Happened.OfRun(RunEvent.FramePushed(Stacked.Waiting(theBell)))))
        else -> aRunStart(events = listOf(Happened.OfRun(RunEvent.FramePushed(Stacked.Waiting(theBellCalledOut)))))
    }

    private fun theBellWritten(text: String) = """{"kind":"framePushed","frame":{"kind":"waiting","decision":""" +
        """{"id":"bout:bell:ring","actor":"second","prompt":"The bell rings.","options":[""" +
        """{"id":"fight","label":"Trade blows"},{"id":"flee","label":"Duck under the ropes"},""" +
        """{"id":"yield","label":"Throw in the towel"}],"resume":{"kind":"bout:bell","encounter":"ring"}$text}}}"""

    @Test
    fun `a decision that takes typed text is written with its label and its length`() {
        // Given
        val expected = aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""","text":{"label":"Call","maxLength":12}"""))).text

        // When
        val actual = boutSaves.write(aRunWaitingOn(theBellCalledOut)).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision saved as taking typed text reads back as one`() {
        // Given
        val saved = aRunWaitingOn(theBellCalledOut)
        val expected = SaveFormat.Read.Saved(saved)

        // When
        val actual = boutSaves.read(boutSaves.write(saved))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision saved saying nothing of typing reads back as one that takes none`() {
        // Given
        val expected = SaveFormat.Read.Saved(aRunWaitingOn(theBell))

        // When
        val actual = boutSaves.read(aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision taking typed text of no length is no save`() {
        // Given
        val text = aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""","text":{"label":"Call","maxLength":0}""")))
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.text"))

        // When
        val actual = boutSaves.read(text)

        // Then
        assertEquals(expected, actual)
    }
}
