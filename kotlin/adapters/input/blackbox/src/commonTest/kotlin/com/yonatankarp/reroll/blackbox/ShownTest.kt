package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.blackbox.fixtures.HOLLIS
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.WREN
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.aStart
import com.yonatankarp.reroll.blackbox.fixtures.named
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.said
import com.yonatankarp.reroll.blackbox.fixtures.scene
import com.yonatankarp.reroll.blackbox.fixtures.theDuel
import com.yonatankarp.reroll.blackbox.fixtures.theWatch
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rule system draws around the story, shown at the watch: the log of every line told, the choices' small
// print, the party's sheets, and whether the hero is dead.
class ShownTest {
    private val watch = theWatch()

    private val Played.screen: Screen
        get() = when (this) {
            is Played.Shown -> screen
            is Played.Stopped -> error("Stopped: $said")
            is Played.Owed -> error("Owed: $command")
        }

    private fun playedAtTheWatch(vararg commands: Command): Screen =
        aBlackBox(Opening(watch)).playedAfterAStart(*commands).last().screen

    @Test
    fun `a start logs the scene it starts in`() {
        // Given
        val expected = listOf(scene("A wolf circles the watchfire."))

        // When
        val actual = playedAtTheWatch().log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fighting logs the systems words and the scene in the order told`() {
        // Given
        val expected = listOf(said("The wolf lunges."), said("The wolf falls."), scene("The field is still."))

        // When
        val actual = playedAtTheWatch(named("fight")).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the systems words are not told among the scenes`() {
        // Given
        val expected = listOf("The field is still.")

        // When
        val actual = playedAtTheWatch(named("fight")).told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an act logs what each of its answers told in turn`() {
        // Given
        val expected = listOf(
            said("The wolf lunges."), said("The wolf falls."), scene("The field is still."),
            said("You bleed out."), scene("The grass closes over you."),
        )

        // When
        val actual = playedAtTheWatch(Command.Act(listOf("fight", "on"))).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an act refused half way logs what the answers before it told`() {
        // Given
        val expected = listOf(said("The wolf lunges."), said("The wolf falls."), scene("The field is still."))

        // When
        val actual = playedAtTheWatch(Command.Act(listOf("fight", "run"))).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused choice logs nothing`() {
        // Given
        val expected = emptyList<Line>()

        // When
        val actual = playedAtTheWatch(named("fight"), named("dance")).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save logs nothing`() {
        // Given
        val expected = emptyList<Line>()

        // When
        val actual = playedAtTheWatch(named("fight"), Command.Save("by the fire")).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the choices with small print show it`() {
        // Given
        val expected = mapOf(Option.Id("fight") to "Risky")

        // When
        val actual = playedAtTheWatch().details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the small print of a choice under a later heading is shown`() {
        // Given
        val expected = mapOf(Option.Id("dodge") to "Until your next turn")

        // When
        val actual = aBlackBox(Opening(theDuel())).playedAfterAStart().last().screen.details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party is shown in the order the session gives it`() {
        // Given
        val expected = listOf(HOLLIS, WREN)

        // When
        val actual = playedAtTheWatch().party

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero is alive while the watch goes on`() {
        // Given
        val expected = false

        // When
        val actual = playedAtTheWatch(named("fight")).playerDied

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero is shown dead in the grave`() {
        // Given
        val expected = true

        // When
        val actual = playedAtTheWatch(named("fight"), named("on")).playerDied

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start from another seed logs its own start again`() {
        // Given
        val expected = listOf(scene("A wolf circles the watchfire."))

        // When
        val actual = aBlackBox(Opening(watch)).playedAfterAStart(named("fight"), aStart("watch-2")).last().screen.log

        // Then
        assertEquals(expected, actual)
    }
}
