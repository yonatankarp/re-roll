package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.json.fixtures.aSaveText
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.json.fixtures.theRunStart
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// The plugins a run of the ring was played with, as its save records them.
class PluginsSavedTest {
    private val theBout = PluginStamp(PluginId.of("bout"), Version.of("1.2.0"), "a1b2")
    private val theRing = PluginStamp(THE_RING, Version.of("0.3.1"), "c3d4")

    private fun recorded(read: SaveFormat.Read<*, *, *, *, *>): Any = when (read) {
        is SaveFormat.Read.Saved -> read.plugins
        is SaveFormat.Read.Unreadable -> read.flaw
    }

    @Test
    fun `a save written with its plugins reads back as the save with those plugins in order`() {
        // Given
        val expected = SaveFormat.Read.Saved(theRunStart, listOf(theRing, theBout))

        // When
        val actual = boutSaves.read(boutSaves.write(theRunStart, listOf(theRing, theBout)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each plugin is recorded by its id version and fingerprint`() {
        // Given
        val text = aSaveText(plugins = """[{"id":"the-ring","version":"0.3.1","fingerprint":"c3d4"}]""")
        val expected = listOf(theRing)

        // When
        val actual = recorded(boutSaves.read(text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that records no plugins reads as played with none`() {
        // Given
        val expected = emptyList<PluginStamp>()

        // When
        val actual = recorded(boutSaves.read(aSaveText()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin recorded with what is no version is refused as malformed there`() {
        // Given
        val text = aSaveText(plugins = """[{"id":"the-ring","version":"0.3.1","fingerprint":"c3d4"},{"id":"bout","version":"one","fingerprint":"a1b2"}]""")
        val expected = SaveFlaw.Malformed("save.plugins.1.version")

        // When
        val actual = recorded(boutSaves.read(text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin recorded with a blank fingerprint is refused as malformed there`() {
        // Given
        val text = aSaveText(plugins = """[{"id":"the-ring","version":"0.3.1","fingerprint":" "}]""")
        val expected = SaveFlaw.Malformed("save.plugins.0.fingerprint")

        // When
        val actual = recorded(boutSaves.read(text))

        // Then
        assertEquals(expected, actual)
    }
}
