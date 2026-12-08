package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlin.test.Test
import kotlin.test.assertEquals

// The answers a step of making a hero draws, and no others, as recorded from the goblin ambush or built by hand where
// no recording holds them.
class AnswersTest {
    private fun ids(vararg ids: String) = ids.map(Option::Id).toSet()

    @Test
    fun `the ways in show the door that answers at once and every ready hero behind the others`() {
        // Given
        val expected = ids(
            "build",
            "srd52:pregen/cleric", "srd52:pregen/fighter", "srd52:pregen/rogue", "srd52:pregen/wizard",
            "ready:srd52:class/barbarian", "ready:srd52:class/bard", "ready:srd52:class/cleric", "ready:srd52:class/druid",
            "ready:srd52:class/fighter", "ready:srd52:class/monk", "ready:srd52:class/paladin", "ready:srd52:class/ranger",
            "ready:srd52:class/rogue", "ready:srd52:class/sorcerer", "ready:srd52:class/warlock", "ready:srd52:class/wizard",
        )

        // When
        val actual = RecordedView.of("creation-ways-in").creation.answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the review shows each step to go back to, each change, and the way on`() {
        // Given
        val expected = ids("at:species", "at:class", "at:background", "at:abilities", "at:skills", "at:name", "at:review", "accept")

        // When
        val actual = RecordedView.of("creation-review").creation.answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background shows each pick of its group beside its steps and the way on`() {
        // Given
        val expected = ids(
            "at:species", "at:class", "at:background", "at:abilities", "at:skills", "at:name", "at:review",
            "background:srd52:background/acolyte", "background:srd52:background/criminal", "background:srd52:background/sage",
            "background:srd52:background/soldier", "next",
        )

        // When
        val actual = RecordedView.of("creation-background").creation.answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stepper shows the ways it can go and not the way it cannot`() {
        // Given
        val raise = Option.Id("scores:str=10")
        val lower = Option.Id("scores:int=14")
        val expected = setOf(raise, lower)
        val strength = Creation.Steppers.Stepper("Strength", "8 (-1)", null, null, raise)
        val intelligence = Creation.Steppers.Stepper("Intelligence", "17 (+3)", null, lower, null)

        // When
        val actual = aStep(steppers = Creation.Steppers("Standard array", "Raising one score swaps it with the next.", listOf(strength, intelligence))).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick of the step's own shows its answer`() {
        // Given
        val arcana = Option.Id("arcana")
        val expected = setOf(arcana)

        // When
        val actual = aStep(choices = listOf(Creation.Choice(arcana, "Arcana", "Intelligence", null, selected = false, recommended = false))).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each thing chosen shows the way back to change it, where it has one`() {
        // Given
        val changeTheName = Option.Id("at:name")
        val expected = setOf(changeTheName)

        // When
        val actual = aStep(review = listOf(Creation.Review("Name", "Edric Quill", changeTheName), Creation.Review("Level", "1", null))).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door's picks and those its question's answers lead to are shown`() {
        // Given
        val dara = Creation.Choice(Option.Id("srd52:pregen/cleric"), "Human Cleric", null, null, selected = false, recommended = false)
        val bruni = Creation.Choice(Option.Id("ready:srd52:class/fighter"), "Bruni Ironhold", null, null, selected = false, recommended = true)
        val readyHeroes = Creation.Door("Pick a ready hero", "One click, and you're playing.", null, listOf(dara), null)
        val upClose = Creation.Question.Answer("Up close", "In the thick of the fight.", listOf(bruni))
        val aQuestion = Creation.Door("Answer a question", "Say how you like to play.", null, emptyList(), Creation.Question("How do you like to play?", listOf(upClose)))
        val expected = setOf(dara.option, bruni.option)

        // When
        val actual = aStep(doors = listOf(readyHeroes, aQuestion)).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door that answers at once shows its answer, though no pick of the step repeats it`() {
        // Given
        val build = Option.Id("build")
        val expected = setOf(build)

        // When
        val actual = aStep(doors = listOf(Creation.Door("Build it myself", "Every choice is yours.", build, emptyList(), null))).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door that answers at once is never opened, so the picks behind it are not shown`() {
        // Given
        val build = Option.Id("build")
        val dara = Creation.Choice(Option.Id("srd52:pregen/cleric"), "Human Cleric", null, null, selected = false, recommended = false)
        val expected = setOf(build)

        // When
        val actual = aStep(doors = listOf(Creation.Door("Build it myself", "Every choice is yours.", build, listOf(dara), null))).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while there are ways in, a pick of the step's own behind no door is not shown`() {
        // Given
        val build = Option.Id("build")
        val arcana = Creation.Choice(Option.Id("arcana"), "Arcana", "Intelligence", null, selected = false, recommended = false)
        val expected = setOf(build)

        // When
        val actual = aStep(
            doors = listOf(Creation.Door("Build it myself", "Every choice is yours.", build, emptyList(), null)),
            choices = listOf(arcana),
        ).answers

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door that asks a question shows the picks its answers lead to, not picks of its own`() {
        // Given
        val dara = Creation.Choice(Option.Id("srd52:pregen/cleric"), "Human Cleric", null, null, selected = false, recommended = false)
        val bruni = Creation.Choice(Option.Id("ready:srd52:class/fighter"), "Bruni Ironhold", null, null, selected = false, recommended = true)
        val upClose = Creation.Question.Answer("Up close", "In the thick of the fight.", listOf(bruni))
        val aQuestion = Creation.Door("Answer a question", "Say how you like to play.", null, listOf(dara), Creation.Question("How do you like to play?", listOf(upClose)))
        val expected = setOf(bruni.option)

        // When
        val actual = aStep(doors = listOf(aQuestion)).answers

        // Then
        assertEquals(expected, actual)
    }

    private fun aStep(
        doors: List<Creation.Door> = emptyList(),
        choices: List<Creation.Choice> = emptyList(),
        steppers: Creation.Steppers? = null,
        review: List<Creation.Review> = emptyList(),
    ) = Creation(emptyList(), "Abilities", null, choices, emptyList<Sheet.Row>(), doors, emptyList(), steppers, null, review, null)
}
