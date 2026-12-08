package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.Rulebook
import kotlin.test.Test
import kotlin.test.assertEquals

// What a hero is made of is offered once by each name, as the content of the highest precedence prints it.
class OfferedTest {
    @Test
    fun `a class the adventure prints under a name the srd prints is offered in the srd's place`() {
        // Given
        val srd = listOf("barbarian", "bard", "cleric", "druid", "monk", "paladin", "ranger", "rogue", "sorcerer", "warlock", "wizard")
        val expected = listOf("a:class/c") + srd.map { "srd52:class/$it" }

        // When
        val files = mapOf("classes/c.yaml" to fileOf(aClass("[{ level: 1 }]", name = "Fighter")))
        val actual = rulebookWith(files).classes.map { it.id.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no pregen and nothing to make a hero from does not play`() {
        // Given
        val alone = "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n"
        val expected = listOf(Assembled.Finding.OfTheRules(Rulebook.Finding.NoPregen))

        // When
        val actual = findingsWith(mapOf("plugin.yaml" to alone))

        // Then
        assertEquals(expected, actual)
    }
}
