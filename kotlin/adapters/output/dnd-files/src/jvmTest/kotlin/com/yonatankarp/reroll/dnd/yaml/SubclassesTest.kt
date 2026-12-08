package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A subclass is read as its class and the features each level of that class grants; what its levels ask is not played.
class SubclassesTest {
    private val file = "subclasses/s.yaml"

    private fun feature(name: String) = requireNotNull(ContentId.parse("srd52:feature/$name"))

    @Test
    fun `a subclass keeps its name and class and the features each level grants in the order written`() {
        // Given
        val expected = Triple(
            "Life Domain",
            ContentId.parse("srd52:class/cleric"),
            mapOf(
                Level.of(3) to listOf(feature("disciple-of-life"), feature("life-domain-spells"), feature("preserve-life")),
                Level.of(6) to listOf(feature("blessed-healer")),
                Level.of(17) to listOf(feature("supreme-healing")),
            ),
        )

        // When
        val life = shipped<SubclassEntry>("srd52:subclass/life-domain")
        val actual = Triple(life.name, life.characterClass, life.grants)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice a subclass level asks is not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("levels.1.choices", "choices"))

        // When
        val actual = shipped<SubclassEntry>("srd52:subclass/champion").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of a subclass at the same level of its class grant their features together`() {
        // Given
        val expected = mapOf(Level.of(3) to listOf(feature("frenzy"), feature("mindless-rage")))

        // When
        val actual = readOf<SubclassEntry>(
            file, "a:subclass/s",
            "{ id: 'a:subclass/s', name: S, class: 'srd52:class/barbarian', levels: [" +
                "{ level: 3, grants: ['srd52:feature/frenzy'] }, { level: 3, grants: ['srd52:feature/mindless-rage'] }] }",
        ).grants

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older editions subclass one only some species take and spellcasting of its own are not played yet`() {
        // Given
        val expected = listOf("edition", "requires", "spellcasting").map { NotPlayedYet(it, it) }

        // When
        val actual = readOf<SubclassEntry>(
            file, "a:subclass/s",
            "{ spellcasting: { ability: int }, requires: ['srd52:species/elf'], edition: '2014', id: 'a:subclass/s', name: S, class: 'srd52:class/barbarian', " +
                "levels: [{ level: 3 }] }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass without its class and levels is told both`() {
        // Given
        val expected = listOf(
            "0.class: Invalid input: expected string, received undefined",
            "0.levels: Invalid input: expected array, received undefined",
        )

        // When
        val actual = toldOf(file, "{ id: 'a:subclass/s', name: S }")

        // Then
        assertEquals(expected, actual)
    }
}
