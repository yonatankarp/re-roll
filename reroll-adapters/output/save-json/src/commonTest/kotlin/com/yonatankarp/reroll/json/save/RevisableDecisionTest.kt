package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.aRunStart
import com.yonatankarp.reroll.json.fixtures.aRunStartWith
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.json.fixtures.theBell
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// A decision that can be gone back over is saved so, so a run taken up again in the middle of such steps can still
// take one back; any other decision is written as it always was.
class RevisableDecisionTest {
    private val theBellToGoBackOver = Decision(theBell.id, theBell.actor, theBell.prompt, theBell.options, theBell.resume, revisable = true)

    private fun aRunWaitingOn(bell: Decision<*, *>) = when (bell) {
        theBell -> aRunStart(events = listOf(Happened.OfRun(RunEvent.FramePushed(Stacked.Waiting(theBell)))))
        else -> aRunStart(events = listOf(Happened.OfRun(RunEvent.FramePushed(Stacked.Waiting(theBellToGoBackOver)))))
    }

    private fun theBellWritten(revisable: String) = """{"kind":"framePushed","frame":{"kind":"waiting","decision":""" +
        """{"id":"bout:bell:ring","actor":"second","prompt":"The bell rings.","options":[""" +
        """{"id":"fight","label":"Trade blows"},{"id":"flee","label":"Duck under the ropes"},""" +
        """{"id":"yield","label":"Throw in the towel"}],"resume":{"kind":"bout:bell","encounter":"ring"}$revisable}}}"""

    @Test
    fun `a decision that can be gone back over is written as one`() {
        // Given
        val expected = aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""","revisable":true"""))).text

        // When
        val actual = boutSaves.write(aRunWaitingOn(theBellToGoBackOver)).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision answered once and for all is written without saying so`() {
        // Given
        val expected = aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""))).text

        // When
        val actual = boutSaves.write(aRunWaitingOn(theBell)).text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision saved as one that can be gone back over reads back as one`() {
        // Given
        val saved = aRunWaitingOn(theBellToGoBackOver)
        val expected = SaveFormat.Read.Saved(saved)

        // When
        val actual = boutSaves.read(boutSaves.write(saved))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision saved saying nothing of going back reads back as one answered once and for all`() {
        // Given
        val expected = SaveFormat.Read.Saved(aRunWaitingOn(theBell))

        // When
        val actual = boutSaves.read(aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""))))

        // Then
        assertEquals(expected, actual)
    }

    // A flag written false is the same as one not written: only a decision written true can be gone back over.
    @Test
    fun `a decision saved as not one to go back over reads back as one answered once and for all`() {
        // Given
        val expected = SaveFormat.Read.Saved(aRunWaitingOn(theBell))

        // When
        val actual = boutSaves.read(aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""","revisable":false"""))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision saying whether it can be gone back over in words is no save`() {
        // Given
        val text = aSaveTextWith(listOf(aRunStartWith(), theBellWritten(""","revisable":"yes"""")))
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.revisable"))

        // When
        val actual = boutSaves.read(text)

        // Then
        assertEquals(expected, actual)
    }
}
