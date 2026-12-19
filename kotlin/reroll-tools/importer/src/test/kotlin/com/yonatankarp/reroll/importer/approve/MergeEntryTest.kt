package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.yaml.yamlText
import kotlin.test.Test
import kotlin.test.assertEquals

// A re-imported entry merged with the draft it came from and the entry as the book holds it now.
class MergeEntryTest {
    @Test
    fun `a value the draft left as it was keeps the hand edit`() {
        // Given
        val base = valueOf("name: Hound\nhp: 22\n")
        val draft = valueOf("name: Hound\nhp: 22\n")
        val current = valueOf("name: Hound\nhp: 30\n")
        val expected = "name: Hound\nhp: 30\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value nobody edited takes the draft`() {
        // Given
        val base = valueOf("name: Hound\nhp: 22\n")
        val draft = valueOf("name: Hound\nhp: 26\n")
        val current = valueOf("name: Hound\nhp: 22\n")
        val expected = "name: Hound\nhp: 26\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value both changed keeps the hand edit as a conflict`() {
        // Given
        val base = valueOf("name: Hound\nhp: 22\nac: 13\n")
        val draft = valueOf("name: Hound\nhp: 26\nac: 14\n")
        val current = valueOf("name: Hound\nhp: 30\nac: 13\n")
        val expected = "name: Hound\nhp: 30\nac: 14\n" to listOf(".hp")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value both changed alike is no conflict`() {
        // Given
        val base = valueOf("hp: 22\n")
        val draft = valueOf("hp: 26\n")
        val current = valueOf("hp: 26\n")
        val expected = "hp: 26\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mappings merge name by name with names added and taken away on either side`() {
        // Given
        val base = valueOf("name: Hound\nsize: medium\nspeed:\n  walk: 30\n  fly: 0\nalign: none\n")
        val draft = valueOf("name: Hound\nspeed:\n  walk: 40\n  fly: 0\nalign: none\nsenses: darkvision\n")
        val current = valueOf("name: Hound\nsize: medium\nspeed:\n  walk: 35\n  fly: 0\nnote: mine\n")
        val expected = "name: Hound\nspeed:\n  walk: 35\n  fly: 0\nnote: mine\nsenses: darkvision\n" to listOf(".speed.walk")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole entry both changed is a conflict at its root`() {
        // Given
        val base = valueOf("5\n")
        val draft = valueOf("6\n")
        val current = valueOf("7\n")
        val expected = "7\n" to listOf(".")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no base a mapping merges against nothing and every value both hold apart is a conflict`() {
        // Given
        val base = null
        val draft = valueOf("name: Hound\nhp: 26\nac: 13\n")
        val current = valueOf("name: Hound\nhp: 30\ncr: 1\n")
        val expected = "name: Hound\nhp: 30\ncr: 1\nac: 13\n" to listOf(".hp")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    // Bite takes the draft's damage and keeps its reach; Sting and Roar come in after the draft's items before them;
    // Howl, dropped and untouched, goes; Spit, dropped and edited, stays as a conflict; Pounce, the person's, stays.
    @Test
    fun `named items merge by name the nth with the nth with a dropped item gone unless edited`() {
        // Given
        val base = valueOf("actions:\n  - name: Bite\n    damage: 1d6\n  - name: Claw\n    damage: 1d4\n  - name: Howl\n    range: 30\n  - name: Spit\n    range: 10\n  - name: Claw\n    damage: 1d4\n")
        val draft = valueOf("actions:\n  - name: Bite\n    damage: 1d8\n  - name: Sting\n    damage: 1d4\n  - name: Claw\n    damage: 1d4\n  - name: Claw\n    damage: 2d4\n  - name: Roar\n    range: 60\n")
        val current = valueOf("actions:\n  - name: Bite\n    damage: 1d6\n    reach: 10\n  - name: Claw\n    damage: 1d4\n  - name: Howl\n    range: 30\n  - name: Spit\n    range: 15\n  - name: Claw\n    damage: 1d4\n  - name: Pounce\n    range: 5\n")
        val expected = "actions:\n  - name: Bite\n    damage: 1d8\n    reach: 10\n  - name: Sting\n    damage: 1d4\n  - name: Claw\n    damage: 1d4\n  - name: Roar\n    range: 60\n  - name: Spit\n    range: 15\n  - name: Claw\n    damage: 2d4\n  - name: Pounce\n    range: 5\n" to listOf(".actions[Spit]")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a named item the draft adds first goes at the end`() {
        // Given
        val base = valueOf("actions:\n  - name: Bite\n")
        val draft = valueOf("actions:\n  - name: Rend\n  - name: Bite\n")
        val current = valueOf("actions:\n  - name: Bite\n    x: 1\n")
        val expected = "actions:\n  - name: Bite\n    x: 1\n  - name: Rend\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list of one length merges item by item`() {
        // Given
        val base = valueOf("dice:\n  - 1\n  - 2\n  - 3\n")
        val draft = valueOf("dice:\n  - 1\n  - 5\n  - 3\n")
        val current = valueOf("dice:\n  - 4\n  - 2\n  - 6\n")
        val expected = "dice:\n  - 4\n  - 5\n  - 6\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item both changed in a list of one length is a conflict at its index`() {
        // Given
        val base = valueOf("dice:\n  - 1\n  - 2\n")
        val draft = valueOf("dice:\n  - 1\n  - 5\n")
        val current = valueOf("dice:\n  - 1\n  - 6\n")
        val expected = "dice:\n  - 1\n  - 6\n" to listOf(".dice[1]")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lists of other lengths merge as sets`() {
        // Given
        val base = valueOf("tags:\n  - fire\n  - beast\n  - small\n")
        val draft = valueOf("tags:\n  - fire\n  - ash\n")
        val current = valueOf("tags:\n  - small\n  - beast\n  - fire\n  - mine\n  - ash\n")
        val expected = "tags:\n  - fire\n  - mine\n  - ash\n" to emptyList<String>()

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value changed to another kind on both sides is a conflict`() {
        // Given
        val base = valueOf("a: 1\n")
        val draft = valueOf("a:\n  b: 2\n")
        val current = valueOf("a: text\n")
        val expected = "a: text\n" to listOf(".a")

        // When
        val merged = mergeEntry(base, draft, current)
        val actual = yamlText(checkNotNull(merged.value)) to merged.conflicts

        // Then
        assertEquals(expected, actual)
    }
}
