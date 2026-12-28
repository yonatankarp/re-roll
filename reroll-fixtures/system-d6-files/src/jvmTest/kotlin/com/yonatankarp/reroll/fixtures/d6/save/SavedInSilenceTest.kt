// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.fixtures.d6.save

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.fixtures.adventure.quietHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.view.D6View
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the quiet house, saved as JSON where the scene it stands in reads as nothing: at the porch it starts in, in
// the cellar once waited in, and in the garden it ends in.
class SavedInSilenceTest {
    private val table = BoundTable(
        PluginId.of("quiet-house"), Game(D6System, quietHouse), JsonSaveFormat(D6Records), D6View, Presentation(emptyMap(), emptyMap()),
    )
    private val silences = listOf(emptyList(), listOf("1", "0"), listOf("1", "0", "1")).map { answers ->
        answers.fold(table.start(Seed("e1"), emptyMap())) { session, answer -> session.answered(answer) }
    }

    private fun Session.answered(option: String): Session = when (val answered = answer(Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("The answer $option was refused: ${answered.reason.said}")
    }

    private fun Session.loaded(): Session = when (val loaded = table.load(saved())) {
        is Loaded.Playing -> loaded.session
        is Loaded.Refused -> error("Not taken up: ${loaded.findings}")
    }

    // What the player sees of a session, which a load does not change: the scene, what is waited on and how it ended.
    private fun Session.seen() = listOf(scene, standsIn, pending, ended, story)

    @Test
    fun `a run saved where the scene reads as nothing is taken up as it stood`() {
        // Given
        val expected = silences.map { it.seen() }

        // When
        val actual = silences.map { it.loaded().seen() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up where the scene reads as nothing is saved again as it was`() {
        // Given
        val expected = silences.map { it.saved() }

        // When
        val actual = silences.map { it.loaded().saved() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up where the scene reads as nothing is the same run played again`() {
        // Given
        val expected = silences.map { true }

        // When
        val actual = silences.map { session -> (session.loaded().replayed() as? Replayed.Again)?.same }

        // Then
        assertEquals(expected, actual)
    }
}
