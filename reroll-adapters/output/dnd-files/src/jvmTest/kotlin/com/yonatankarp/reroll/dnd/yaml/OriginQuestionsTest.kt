package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a species asks is read where the rules can ask it, and told and not asked where they cannot.
class OriginQuestionsTest {
    private fun asking(vararg choices: String): SpeciesEntry = readOf(
        "species/s.yaml", "a:species/x",
        "{ id: 'a:species/x', name: X, text: T, size: medium, speed: 25, choices: [${choices.joinToString()}] }",
    )

    // What is told of the questions alone, beside the species' size.
    private val SpeciesEntry.questionsNotPlayed: List<NotPlayedYet> get() = notPlayed.filter { it.at.startsWith("choices") }

    @Test
    fun `an option of more than one pick is told and not asked`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("choices.0.count", "count"))

        // When
        val read = asking("{ kind: option, id: o, count: 2, from: ['srd52:feature/elf-traits', 'srd52:feature/dwarf-traits'] }")
        val actual = read.questions to read.questionsNotPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skills with expertise or a bonus are told and not asked`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("choices.0.expertise", "expertise"), NotPlayedYet("choices.1.bonus", "bonus"))

        // When
        val read = asking(
            "{ kind: skills, id: s, count: 1, from: [arcana], expertise: proficient }",
            "{ kind: skills, id: t, count: 1, from: [arcana], bonus: { base: 1 } }",
        )
        val actual = read.questions to read.questionsNotPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat of a category other than origin is told and not asked`() {
        // Given
        val expected = emptyList<Any>() to listOf(NotPlayedYet("choices.0.category", "general"))

        // When
        val read = asking("{ kind: feat, id: f, category: general }")
        val actual = read.questions to read.questionsNotPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of a kind not played is told at its place and those around it are asked`() {
        // Given
        val expected = listOf<Any>("origin feat" to "f", "origin feat" to "g") to listOf(NotPlayedYet("choices.1", "tools"))

        // When
        val read = asking("{ kind: feat, id: f, category: origin }", "{ kind: tools, id: t, count: 1 }", "{ kind: feat, id: g, category: origin }")
        val actual = read.questions.map(::seen) to read.questionsNotPlayed

        // Then
        assertEquals(expected, actual)
    }
}
