package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

private const val BOOK = "plugins/assets/tome"
private const val FIGHTER = "a:class/fighter"
private const val TWIN_FIGHTER = "b:class/fighter"
private const val DWARF = "a:species/dwarf"
private const val ELF = "a:species/elf"

// The picture a hero with none of their own is shown by, from the art indexes: one showing both their class and their
// species, the class's own (primary) among several, else the first; else the class's own; else the first of the class
// alone, as its icon; else none. A picture may name
// a class or species by two ids, each finding it; a species alone finds nothing; with no such pictures nothing changes.
class ClassPicturesTest {
    private fun shownBy(book: String?, characterClass: String, species: String?): String? {
        val files = mapOf("foes/a.yaml" to "- { id: a:foe/ghost, name: Ghost, menace: 1 }\n")
        val content = when (val read = anAdventure(files) { book?.let { file("$BOOK/index.json", it) } }.read()) {
            is Content.Read -> read
            is Content.Refused -> error("Refused: ${read.issues}")
        }
        return content.classPictures.of(id(characterClass), species?.let(::id))?.path?.value
    }

    private fun id(text: String) = requireNotNull(ContentId.parse(text))

    private val book = """[
        {"file": "fighters.webp", "classes": ["$FIGHTER", "$TWIN_FIGHTER"], "primary": true},
        {"file": "elf-fighter.webp", "classes": ["$FIGHTER"], "species": ["$ELF"]},
        {"file": "dwarf-fighter.webp", "classes": ["$FIGHTER", "$TWIN_FIGHTER"], "species": ["$DWARF", "b:species/dwarf"]},
        {"file": "dwarf-hero.webp", "classes": ["$FIGHTER"], "species": ["$DWARF"], "primary": true},
        {"file": "dwarves.webp", "species": ["$DWARF"]}
    ]"""

    @Test
    fun `a picture of the hero's class and species is shown over the class's own, the primary among several`() {
        // Given
        val expected = "$BOOK/dwarf-hero.webp"

        // When
        val actual = shownBy(book, FIGHTER, DWARF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of several pictures of the class and species with no primary, the first written is shown`() {
        // Given
        val two = """[{"file": "fighters.webp", "classes": ["$FIGHTER"], "primary": true},
            {"file": "first.webp", "classes": ["$FIGHTER"], "species": ["$ELF"]},
            {"file": "second.webp", "classes": ["$FIGHTER"], "species": ["$ELF"]}]"""
        val expected = "$BOOK/first.webp"

        // When
        val actual = shownBy(two, FIGHTER, ELF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no picture of the hero's species, or no species asked, the class's own is shown`() {
        // Given
        val expected = listOf("$BOOK/fighters.webp", "$BOOK/fighters.webp")

        // When
        val actual = listOf(shownBy(book, FIGHTER, "a:species/orc"), shownBy(book, FIGHTER, null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class named by two ids is found by either`() {
        // Given
        val expected = listOf("$BOOK/fighters.webp", "$BOOK/dwarf-fighter.webp")

        // When
        val actual = listOf(shownBy(book, TWIN_FIGHTER, null), shownBy(book, TWIN_FIGHTER, "b:species/dwarf"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species alone, a class with no primary picture of its own, or no art at all shows nothing`() {
        // Given
        val noPrimary = """[{"file": "elf-wizard.webp", "classes": ["a:class/wizard"], "species": ["$ELF"]}]"""
        val expected = listOf<String?>(null, null, null)

        // When
        val actual = listOf(shownBy(book, "a:class/rogue", DWARF), shownBy(noPrimary, "a:class/wizard", DWARF), shownBy(null, FIGHTER, DWARF))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no picture of the class's own, the first of the class alone is shown, never one of another species`() {
        // Given
        val icons = """[{"file": "elf-fighter.webp", "classes": ["$FIGHTER"], "species": ["$ELF"]},
            {"file": "icon.webp", "classes": ["$FIGHTER"]},
            {"file": "later-icon.webp", "classes": ["$FIGHTER"]}]"""
        val expected = listOf("$BOOK/icon.webp", "$BOOK/icon.webp")

        // When
        val actual = listOf(shownBy(icons, FIGHTER, DWARF), shownBy(icons, FIGHTER, null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the class's own is shown over a picture of the class alone written before it`() {
        // Given
        val icons = """[{"file": "icon.webp", "classes": ["$FIGHTER"]},
            {"file": "fighters.webp", "classes": ["$FIGHTER"], "primary": true}]"""
        val expected = "$BOOK/fighters.webp"

        // When
        val actual = shownBy(icons, FIGHTER, DWARF)

        // Then
        assertEquals(expected, actual)
    }
}
