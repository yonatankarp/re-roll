package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.test.Test
import kotlin.test.assertEquals

// An entry the rules read is also given as its file writes it, for a tool that reads what the file says.
class RulesWrittenTest {
    @Test
    fun `a spell is written as its file writes it, the ritual it leaves out not filled`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = listOf(
            "id", "name", "level", "school", "classes", "castingTime", "range", "components", "duration", "text",
            "automation",
        )

        // When
        val actual = RulesRead.of(shelf, PLUGINS, LORE).read().written(contentId("tome:spell/glow"))?.entries?.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that plays as another is written filled from it, under its own id and name`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore(spells = WHISPER + GLIMMER))
        val expected = listOf("lore:spell/glimmer", "Glimmer", "Action")

        // When
        val written = RulesRead.of(shelf, PLUGINS, LORE).read().written(contentId("lore:spell/glimmer"))
        val actual = listOf("id", "name", "castingTime").map { (written?.get(it) as? Yaml.Text)?.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id another spell replaces is written as the one that replaces it`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore(spells = WHISPER + GLOW_ERRATA))
        val expected = "Glow Errata"

        // When
        val actual = RulesRead.of(shelf, PLUGINS, LORE).read().written(contentId("tome:spell/glow"))?.get("name").let { it as? Yaml.Text }?.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id no plugin read holds is written nowhere`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = null

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().written(contentId("lore:spell/whisper"))

        // Then
        assertEquals(expected, actual)
    }
}

/** Glimmer, the lore's spell that plays as the tome's Glow under a name of its own. */
private const val GLIMMER = "- { id: lore:spell/glimmer, playsAs: tome:spell/glow, name: Glimmer }\n"

/** The lore's errata of the tome's Glow, which replaces it. */
private val GLOW_ERRATA = GLOW.replace("id: tome:spell/glow, name: Glow,", "id: lore:spell/glow-errata, replaces: tome:spell/glow, name: Glow Errata,")
