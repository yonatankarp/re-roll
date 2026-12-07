package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.BoutSave
import com.yonatankarp.reroll.json.fixtures.EVERY_KIND
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.json.fixtures.aSaveText
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// Texts that are not saves of the bout's format, or whose header says what this format cannot take up: each is
// refused for the first flaw found, never half read.
class DamagedHeaderTest {
    @Test
    fun `text that is not json is refused as no save`() {
        // Given
        val texts = listOf("", "{scribbles", EVERY_KIND.dropLast(40), "{\"formatVersion\":1,}")
        val expected = texts.map { SaveFormat.Read.Unreadable(SaveFlaw.Garbled) }

        // When
        val actual = texts.map { boutSaves.read(SavedText(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `json that is not an object or a bare word is refused as malformed at the top of the save`() {
        // Given
        val texts = listOf("[]", "1", "\"save\"", "null", "scribbles")
        val expected = texts.map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save")) }

        // When
        val actual = texts.map { boutSaves.read(SavedText(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of a later version of the format is refused as made by a newer re-roll whatever else it holds`() {
        // Given
        val expected = listOf(2, 99).map { SaveFormat.Read.Unreadable(SaveFlaw.NewerFormat(it)) }

        // When
        val actual = listOf("2", "99").map {
            boutSaves.read(aSaveText(formatVersion = it, system = "7", adventure = null, log = "\"no log\""))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of a version of the format below the first is refused as of an unknown format`() {
        // Given
        val expected = listOf(0, -1).map { SaveFormat.Read.Unreadable(SaveFlaw.UnknownFormat(it)) }

        // When
        val actual = listOf("0", "-1").map { boutSaves.read(aSaveText(formatVersion = it, log = "\"no log\"")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose format version is not a whole number is refused as malformed there`() {
        // Given
        val versions = listOf("1.5", "\"1\"", "true", "null", null)
        val expected = versions.map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.formatVersion")) }

        // When
        val actual = versions.map { boutSaves.read(aSaveText(formatVersion = it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of another rule system is refused as of that system before its log is read`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.AnotherSystem(PluginId.of("d6"), PluginId.of("bout")))

        // When
        val actual = boutSaves.read(aSaveText(system = "\"d6\"", log = "\"no log\""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose system adventure or seed names none is refused as malformed there`() {
        // Given
        val texts = listOf(
            aSaveText(system = "\"Bout\""),
            aSaveText(system = null),
            aSaveText(adventure = "\"The Ring\""),
            aSaveText(adventure = "7"),
            aSaveText(seed = "\"\""),
            aSaveText(seed = null),
            aSaveText(log = "{}"),
        )
        val expected = listOf("system", "system", "adventure", "adventure", "seed", "seed", "log")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.$it")) }

        // When
        val actual = texts.map { boutSaves.read(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the ring with an empty log reads as whose run it is and nothing logged`() {
        // Given
        val nothingLogged: BoutSave = Save(Save.Header(PluginId.of("bout"), THE_RING, Seed(" ")), emptyList())
        val expected = SaveFormat.Read.Saved(nothingLogged)

        // When
        val actual = boutSaves.read(aSaveText(seed = "\" \""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save holding fields this format does not read is read for those it does`() {
        // Given
        val expected = boutSaves.read(aSaveText())

        // When
        val actual = boutSaves.read(SavedText(aSaveText().text.dropLast(1) + ",\"plugins\":[\"d6-base\"]}"))

        // Then
        assertEquals(expected, actual)
    }
}
