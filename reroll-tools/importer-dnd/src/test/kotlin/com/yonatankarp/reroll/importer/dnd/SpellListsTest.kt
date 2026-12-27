package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A 2014 chapter whose spells name no classes takes each spell's classes from the class lists it prints, whatever shape
// those lists take; a spell that names its own classes keeps them.
class SpellListsTest {
    @Test
    fun `a class's list runs over its own level subheadings`() {
        // Given
        val lists = "<h3>Bard Spells</h3>\n<h4>Cantrips</h4>\n<p>Moth Hum</p>\n<h4>1st Level</h4>\n<p>Brine Lash</p>\n" +
            "<h3>Wizard Spells</h3>\n<h4>1st Level</h4>\n<p>Brine Lash</p>\n"
        val expected = mapOf("Brine Lash" to listOf("Bard", "Wizard"), "Moth Hum" to listOf("Bard"))

        // When
        val actual = classesOn(aChapter(lists))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line led by a bold level label names the spells after it parted by commas`() {
        // Given
        val lists = "<h3>Druid Spells</h3>\n<p><strong>Cantrips (0 Level):</strong> Moth Hum</p>\n" +
            "<p><strong>1st Level</strong>: Brine Lash, Moth Hum (ritual)</p>\n"
        val expected = mapOf("Brine Lash" to listOf("Druid"), "Moth Hum" to listOf("Druid", "Druid"))

        // When
        val actual = classesOn(aChapter(lists))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a note holding a comma parts no names`() {
        // Given
        val lists = "<h3>Cleric Spells</h3>\n<p><strong>1st Level</strong></p>\n<p>Brine Lash (evocation, ritual)</p>\n" +
            "<p>Moth Hum (enchantment, ritual), Brine Lash</p>\n"
        val expected = mapOf("Brine Lash" to listOf("Cleric", "Cleric"), "Moth Hum" to listOf("Cleric"))

        // When
        val actual = classesOn(aChapter(lists))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list's items name its spells`() {
        // Given
        val lists = "<h3>Ranger Spells</h3>\n<p><strong>1st Level</strong></p>\n<ul><li>Brine Lash</li></ul>\n"
        val expected = mapOf("Brine Lash" to listOf("Ranger"), "Moth Hum" to emptyList())

        // When
        val actual = classesOn(aChapter(lists))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under a spell lists heading a class's name alone heads its list`() {
        // Given
        val lists = "<h3>Cleric</h3>\n<p>Moth Hum</p>\n<h3>Fighter</h3>\n<p>Brine Lash</p>\n"
        val expected = mapOf("Brine Lash" to emptyList(), "Moth Hum" to listOf("Cleric"))

        // When
        val actual = classesOn(aChapter(lists))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's name alone heads no list outside a spell lists heading`() {
        // Given
        val page = aChapter("") + "<h2>Orders</h2>\n<h3>Cleric</h3>\n<p>Moth Hum</p>\n"
        val expected = mapOf("Brine Lash" to emptyList<String>(), "Moth Hum" to emptyList())

        // When
        val actual = classesOn(page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that names its own classes keeps them though a list names it too`() {
        // Given
        val page = "<h2>Spells</h2>\n<h3>Kelp Snare</h3>\n<p><em>Level 1 Conjuration (Druid)</em></p>\n" +
            "<div class=\"spell-components\"><p><strong>Casting Time:</strong> Action</p><p><strong>Range:</strong> 30 feet</p>" +
            "<p><strong>Components:</strong> V, S</p><p><strong>Duration:</strong> Instantaneous</p></div>\n" +
            "<p>Invented kelp holds a creature.</p>\n" + aChapter("<h3>Bard Spells</h3>\n<p>Kelp Snare, Moth Hum</p>\n")
        val expected = mapOf("Kelp Snare" to listOf("Druid"), "Brine Lash" to emptyList(), "Moth Hum" to listOf("Bard"))

        // When
        val actual = classesOn(page)

        // Then
        assertEquals(expected, actual)
    }

    // An invented 2014 chapter of two spells that name no classes, its spell lists ([lists]) trailing it.
    private fun aChapter(lists: String): String =
        "<h1>Spells</h1>\n<h2>Spell Descriptions</h2>\n" +
            "<h3>Brine Lash</h3>\n<p><em>1st-level evocation</em></p>\n<p><strong>Casting Time:</strong> 1 action</p>\n" +
            "<p><strong>Range:</strong> 30 feet</p>\n<p><strong>Components:</strong> V, S</p>\n<p><strong>Duration:</strong> Instantaneous</p>\n" +
            "<p>An invented lash of brine.</p>\n" +
            "<h3>Moth Hum</h3>\n<p><em>Enchantment cantrip</em></p>\n<p><strong>Casting Time:</strong> 1 action</p>\n" +
            "<p><strong>Range:</strong> 10 feet</p>\n<p><strong>Components:</strong> V</p>\n<p><strong>Duration:</strong> 1 round</p>\n" +
            "<p>An invented hum of moths.</p>\n" +
            "<h2>Spell Lists</h2>\n$lists"

    // Each spell the page's text gives, by name, with the classes its header names.
    private fun classesOn(page: String): Map<String, List<String>> =
        splitSpells(spellTextFromHtml(page)).associate { it.name to checkNotNull(it.facts) { "${it.name}: ${it.problem}" }.classNames }
}
