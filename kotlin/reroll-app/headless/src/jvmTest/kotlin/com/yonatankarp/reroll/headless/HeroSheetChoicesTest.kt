package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero sheet of seed u8b once the player chooses otherwise than suggested: the suggestion stays recommended beside
// the choice, and a new pick takes the place of the first one taken.
class HeroSheetChoicesTest {
    private val speciesChosen: Session get() = u8b.sessions[2]
    private val skillsAndSpells: Session get() = u8b.sessions[7]

    private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("Refused: ${answered.reason}")
    }

    private fun Session.labels(group: Int, which: (selected: Boolean, recommended: Boolean) -> Boolean): List<String> =
        creation?.groups.orEmpty()[group].choices.filter { which(it.selected, it.recommended) }.map { it.label }

    @Test
    fun `the species suggested for the class stays recommended once another is chosen`() {
        // Given
        val expected = listOf("Dwarf")

        // When
        val actual = speciesChosen.labels(group = 0) { _, recommended -> recommended }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill not taken answers in place of the first skill taken`() {
        // Given
        val expected = Option.Id("pick:skills=insight|religion")

        // When
        val actual = skillsAndSpells.creation?.groups.orEmpty()[0].choices.first { it.label == "Insight" }.option

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill picked over the suggestion is taken while the suggested one stays recommended`() {
        // Given
        val picked = skillsAndSpells.answering("pick:skills=insight|religion")
        val expected = listOf(listOf("Insight", "Religion"), listOf("Investigation", "Religion"))

        // When
        val actual = listOf(picked.labels(group = 0) { selected, _ -> selected }, picked.labels(group = 0) { _, recommended -> recommended })

        // Then
        assertEquals(expected, actual)
    }
}
