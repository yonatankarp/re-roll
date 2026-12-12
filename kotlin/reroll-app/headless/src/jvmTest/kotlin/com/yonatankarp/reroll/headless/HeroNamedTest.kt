// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.turn.Step
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin ambush played under D&D with the hero named on the sheet: the name is typed as the sheet's answer, and the
// hero is greeted and shown under it; typed text the sheet cannot take is refused before it reaches the rules.
class HeroNamedTest {
    private fun started(): Session =
        when (val run = StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), NumberedSeeds("p1"), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
            is Started.Playing -> run.session
            is Started.Refused -> error("Refused: ${run.issues}")
        }

    private fun answered(session: Session, vararg options: String): Session = options.fold(session) { now, option ->
        when (val answered = now.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason}")
        }
    }

    @Test
    fun `a ready wizard named ash on the sheet is greeted and shown as ash`() {
        // Given
        val expected = "You are playing Ash, a Human Wizard." to "Ash"

        // When
        val named = answered(started(), "ready:srd52:class/wizard", "name:Ash", "accept")
        val actual = named.lines.first().text to named.party.first().title

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name typed on the sheet titles the hero card and is the review's name`() {
        // Given
        val expected = "Ash" to listOf("Ash")

        // When
        val review = answered(started(), "ready:srd52:class/wizard", "name:Ash").creation
        val actual = review?.hero?.title to review?.review.orEmpty().filter { it.label == NAME }.map { it.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name part of the sheet holds the name typed`() {
        // Given
        val expected = "Ash"

        // When
        val actual = answered(started(), "ready:srd52:class/wizard", "name:Ash", "at:name").creation?.name?.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `typed text with a tab in it is refused as no answer on offer`() {
        // Given
        val typed = Option.Id("name:A\tb")
        val expected = Step.Refused.NotOffered(typed)

        // When
        val sheet = answered(started(), "ready:srd52:class/wizard")
        val actual = when (val answered = sheet.answer(typed)) {
            is Answered.Refused -> answered.reason
            is Answered.Next -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val NAME = "Name"
    }
}
