package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A step of making a hero holds lists at every level: its own, its doors', its question's and each answer's, its
// groups', its steppers' and its hero's. Each is handed over as a list the caller goes on changing.
class CreationTest {
    private val elf = Creation.Choice(Option.Id("species:elf"), "Elf", "Keen senses", null, selected = false, recommended = false)
    private val dwarf = Creation.Choice(Option.Id("species:dwarf"), "Dwarf", "Tough", null, selected = true, recommended = true)
    private val strength = Sheet.Row("STR", "17 (+3)")

    /** Every list a step of making a hero holds, each one the caller may change after handing it over. */
    private class Lists(choice: Creation.Choice, row: Sheet.Row) {
        val steps = mutableListOf(Creation.Step("Species", Creation.Step.Status.Current, Option.Id("at:species")))
        val choices = mutableListOf(choice)
        val summary = mutableListOf(row)
        val doorChoices = mutableListOf(choice)
        val answerChoices = mutableListOf(choice)
        val answers = mutableListOf<Creation.Question.Answer>()
        val doors = mutableListOf<Creation.Door>()
        val groupChoices = mutableListOf(choice)
        val groups = mutableListOf<Creation.Group>()
        val stepperRows = mutableListOf(Creation.Steppers.Stepper("Strength", "8 (-1)", null, null, Option.Id("scores:str=10")))
        val numbers = mutableListOf(row)
        val abilities = mutableListOf(row)
        val strengths = mutableListOf("Tough")
        val review = mutableListOf(Creation.Review("Species", "Dwarf", Option.Id("at:species")))

        fun creation(): Creation {
            answers += Creation.Question.Answer("Up close", "In the thick of it", answerChoices)
            doors += Creation.Door("Answer a question", "Let it pick", null, doorChoices, Creation.Question("How do you play?", answers))
            groups += Creation.Group("Choose your species", null, Creation.Group.Layout.Cards, groupChoices, folded = false)
            return Creation(
                steps, "Species", null, choices, summary, doors, groups,
                Creation.Steppers("Standard array", "Raising one swaps it", stepperRows),
                Creation.Hero("Bruni Ironhold", "Level 1 Dwarf Fighter", numbers, abilities, strengths),
                review, Creation.Next("Next: Class", Option.Id("next")),
            )
        }

        fun changeEach(choice: Creation.Choice, row: Sheet.Row) {
            steps += Creation.Step("Class", Creation.Step.Status.Todo, null)
            choices += choice
            summary += row
            doorChoices += choice
            answerChoices += choice
            answers += Creation.Question.Answer("From afar", "Out of reach", emptyList())
            doors += Creation.Door("Build it myself", "Every pick yours", Option.Id("build"), emptyList(), null)
            groupChoices += choice
            groups += Creation.Group("Folded", null, Creation.Group.Layout.Chips, emptyList(), folded = true)
            stepperRows += Creation.Steppers.Stepper("Wisdom", "12 (+1)", null, null, null)
            numbers += row
            abilities += row
            strengths += "Armored"
            review += Creation.Review("Class", "Fighter", null)
        }
    }

    @Test
    fun `a step of making a hero keeps every list it holds as it was whatever becomes of the lists given`() {
        // Given
        val expected = Lists(dwarf, strength).creation()
        val handedOver = Lists(dwarf, strength)
        val creation = handedOver.creation()

        // When
        handedOver.changeEach(elf, Sheet.Row("DEX", "15 (+2)"))
        val actual = creation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tile the rule system names no picture for has none`() {
        // Given
        val expected = listOf(null, null, null)

        // When
        val actual = listOf(
            dwarf.icon,
            Creation.Door("Build it myself", "Every pick yours", Option.Id("build"), emptyList(), null).icon,
            Creation.Question.Answer("Up close", "In the thick of it", emptyList()).icon,
        )

        // Then
        assertEquals(expected, actual)
    }
}
