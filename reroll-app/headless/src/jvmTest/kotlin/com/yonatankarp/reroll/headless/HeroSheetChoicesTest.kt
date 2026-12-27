// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero sheet of seed u8b once the player chooses otherwise than suggested: the suggestion stays recommended beside
// the choice, and a new pick drops the oldest one taken and comes after the rest.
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
    fun `a skill not taken answers with the oldest skill taken dropped and itself added last`() {
        // Given
        val expected = Option.Id("pick:skills=religion|insight")

        // When
        val actual = skillsAndSpells.creation?.groups.orEmpty()[0].choices.first { it.label == "Insight" }.option

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill picked over the suggestion is taken while the suggested one stays recommended`() {
        // Given
        val picked = skillsAndSpells.answering("pick:skills=religion|insight")
        val expected = listOf(listOf("Insight", "Religion"), listOf("Investigation", "Religion"))

        // When
        val actual = listOf(picked.labels(group = 0) { selected, _ -> selected }, picked.labels(group = 0) { _, recommended -> recommended })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second skill picked drops the one taken before the first, so any skill can be given up`() {
        // Given
        val insight = skillsAndSpells.answering("pick:skills=religion|insight")
        val expected = Option.Id("pick:skills=insight|medicine")

        // When
        val actual = insight.creation?.groups.orEmpty()[0].choices.first { it.label == "Medicine" }.option

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after two skills are picked neither of the first two taken is kept`() {
        // Given
        val expected = listOf("Insight", "Medicine")

        // When
        val actual = skillsAndSpells.answering("pick:skills=religion|insight").answering("pick:skills=insight|medicine")
            .labels(group = 0) { selected, _ -> selected }

        // Then
        assertEquals(expected, actual)
    }
}
