package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.test.Test
import kotlin.test.assertEquals

// A trick is a map of an id, what it may replace, play as or reprint, the library headings it may describe, and a
// name, and of no other key. What a folder holds is read as its kind, whatever the id says.
class TricksTest {
    @Test
    fun `a trick is told each thing wrong with it at its place and keys a foe has are not a tricks`() {
        // Given
        val storage = anAdventureWith(
            TRICKS,
            "{ id: 'a:trick/t', name: T }",
            "{ id: 'a:trick/t2' }",
            "{ id: 'a:trick/t3', name: T, menace: 1 }",
            "{ id: 'a:trick/t4', name: T, trick: 'a:trick/t' }",
            "3",
            "{ name: 3, zeta: 1, replaces: 2, id: 'a:trick/t5', library: [] }",
        )
        val expected = inAdventure(
            TRICKS,
            "1.name: Invalid input: expected string, received undefined",
            "2: Unrecognized key: \"menace\"",
            "3: Unrecognized key: \"trick\"",
            "4: Invalid input: expected object, received number",
            "5.replaces: Invalid input: expected string, received number",
            "5.name: Invalid input: expected string, received number",
            "5: Unrecognized key: \"zeta\"",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry is read as the kind of the folder it is in`() {
        // Given
        val storage = anAdventure(
            mapOf(FOES to items("{ id: 'a:trick/t', name: T }"), TRICKS to items("{ id: 'a:foe/x', name: X, menace: 2 }")),
        )
        val expected = inAdventure(FOES, "0.menace: Invalid input: expected number, received undefined") +
            inAdventure(TRICKS, "0: Unrecognized key: \"menace\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // Whoever reads d6's content hands over only the folders d6 names, so another folder's item is no entry of d6's.
    @Test
    fun `an item of a folder d6 does not name is none of its entries`() {
        // Given
        val expected = listOf(Flaw("", Problem.NoSuchKind(listOf("tricks", "foes"))))

        // When
        val actual = when (val decoded = D6Files.entry("coins", Yaml.Nothing)) {
            is Decoded.Read -> emptyList()
            is Decoded.Refused -> decoded.flaws
        }

        // Then
        assertEquals(expected, actual)
    }
}
