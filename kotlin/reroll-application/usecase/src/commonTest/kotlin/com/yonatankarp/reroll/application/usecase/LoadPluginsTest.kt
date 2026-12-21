package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.D6Saves
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.SaveChest
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theLighthouse
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Save
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the lighthouse saved on the stairs with the plugins it was played with, and taken up with those it is played
// with now.
class LoadPluginsTest {
    private val saves = D6Saves()
    private val d6 = PluginId.of("d6")
    private val lanterns = PluginId.of("lanterns")
    private val theBase = PluginStamp(d6, Version.of("1.0.0"), "base")
    private val theStory = PluginStamp(LIGHTHOUSE, Version.of("1.0.0"), "story")
    private val theStoryRewritten = PluginStamp(LIGHTHOUSE, Version.of("1.0.0"), "story rewritten")
    private val theStoryRenumbered = PluginStamp(LIGHTHOUSE, Version.of("1.1.0"), "story")
    private val theLanterns = PluginStamp(lanterns, Version.of("1.0.0"), "lanterns")

    private fun savedOnTheStairs(vararg plugins: PluginStamp): SavedText =
        aRunOf(LIGHTHOUSE, "bot-0", shelf = Shelf(LIGHTHOUSE to Opened.Ready(theLighthouse(saves, plugins.toList()))))
            .answering("0")
            .saved()

    private fun loadedWith(text: SavedText, vararg plugins: PluginStamp): Loaded = theLighthouse(saves, plugins.toList()).load(text)

    // The save kept under [text], kept again with its run's start lost and the plugins it recorded.
    private fun withoutItsStart(text: SavedText): SavedText = when (val read = saves.read(text)) {
        is SaveFormat.Read.Saved -> saves.write(Save(read.save.header, read.save.log.drop(1)), read.plugins)
        is SaveFormat.Read.Unreadable -> error("The save was not kept")
    }

    private val Loaded.changed: List<Loaded.Changed>?
        get() = when (this) {
            is Loaded.Playing -> changed
            is Loaded.Refused -> null
        }

    private val Loaded.findings: List<Loaded.Finding>
        get() = when (this) {
            is Loaded.Playing -> emptyList()
            is Loaded.Refused -> findings
        }

    @Test
    fun `a save played with the plugins played now is taken up with nothing changed`() {
        // Given
        val text = savedOnTheStairs(theBase, theStory)
        val expected = emptyList<Loaded.Changed>()

        // When
        val actual = loadedWith(text, theBase, theStory).changed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose plugin has changed since is taken up telling that plugin`() {
        // Given
        val text = savedOnTheStairs(theBase, theStory)
        val expected = listOf(Loaded.Changed(LIGHTHOUSE))

        // When
        val actual = loadedWith(text, theBase, theStoryRewritten).changed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin whose version alone has changed is no change`() {
        // Given
        val text = savedOnTheStairs(theBase, theStory)
        val expected = emptyList<Loaded.Changed>()

        // When
        val actual = loadedWith(text, theBase, theStoryRenumbered).changed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin played now that the save does not record is no change`() {
        // Given
        val text = savedOnTheStairs(theBase, theStory)
        val expected = emptyList<Loaded.Changed>()

        // When
        val actual = loadedWith(text, theBase, theStory, theLanterns).changed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that records no plugins is taken up with nothing changed`() {
        // Given
        val text = savedOnTheStairs()
        val expected = emptyList<Loaded.Changed>()

        // When
        val actual = loadedWith(text, theBase, theStoryRewritten).changed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save played with a plugin not played now is refused naming it`() {
        // Given
        val text = savedOnTheStairs(theBase, theLanterns, theStory)
        val expected = listOf(Loaded.Finding.MissingPlugin(lanterns))

        // When
        val actual = loadedWith(text, theBase, theStory).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save played with two plugins not played now is refused naming the first it records`() {
        // Given
        val text = savedOnTheStairs(theLanterns, theBase, theStory)
        val expected = listOf(Loaded.Finding.MissingPlugin(lanterns))

        // When
        val actual = loadedWith(text, theStory).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save played with a plugin not played now is refused for the plugin alone`() {
        // Given
        val text = withoutItsStart(savedOnTheStairs(theBase, theLanterns, theStory))
        val expected = listOf(Loaded.Finding.MissingPlugin(lanterns))

        // When
        val actual = loadedWith(text, theBase, theStory).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save whose plugin has changed is refused for the damage alone`() {
        // Given
        val text = withoutItsStart(savedOnTheStairs(theBase, theStory))
        val expected = listOf(Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart))

        // When
        val actual = loadedWith(text, theBase, theStoryRewritten).findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save taken up by its name tells the plugins changed since`() {
        // Given
        val kept = SaveName(LIGHTHOUSE, "kept")
        val chest = SaveChest().also { it.write(kept, savedOnTheStairs(theBase, theStory), aPlayersCard()) }
        val shelf = Shelf(LIGHTHOUSE to Opened.Ready(theLighthouse(saves, listOf(theBase, theStoryRewritten))))
        val expected = listOf(Loaded.Changed(LIGHTHOUSE))

        // When
        val actual = when (val restored = LoadRunService(shelf, chest)(kept)) {
            is Restored.Playing -> restored.changed
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> null
        }

        // Then
        assertEquals(expected, actual)
    }
}
