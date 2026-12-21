package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The split command: a book's spell text cut into its spells, told in counts and names.
class SplitCommandTest {
    private val texts = readYamlValue(
        File(System.getProperty("reroll.repository"), "kotlin/testing/importer/spells/entries.json").readText(),
    ) as Value.Mapping

    private fun text(name: String) = (texts[name] as Value.Text).text

    private fun run(vararg args: String, out: StringBuilder = StringBuilder(), err: StringBuilder = StringBuilder()): Int =
        ImportCommandLine(out, err).run(listOf("split") + args)

    @Test
    fun `the spells found are counted with those that cannot be read and a repeated name is left out`() {
        // Given
        val input = createTempDirectory("spells").toFile().resolve("spells.txt")
        input.writeText(text("several spells in a row") + "\n" + text("a missing field"))
        val out = StringBuilder()
        val expected = 0 to "Found 3 entries.\nUnreadable: 1. Duplicates: 1.\nFirst Glow, Second Glow, Lost Range\n"

        // When
        val actual = run("--kind", "spells", "--input", input.path, out = out) to out.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell whose slug was met before is a duplicate even when it cannot be read`() {
        // Given
        val input = createTempDirectory("spells").toFile().resolve("spells.txt")
        input.writeText(
            "Fire Bolt\nEvocation Cantrip (Wizard)\nCasting Time: Action\nRange: 60 feet\nComponents: V, S\n" +
                "Duration: Instantaneous\nA bolt of fire.\n" +
                "Fire-Bolt\nEvocation Cantrip (Sorcerer)\nCasting Time: Action\nComponents: V, S\n" +
                "Duration: Instantaneous\nAnother bolt of fire.\n",
        )
        val out = StringBuilder()
        val expected = 0 to "Found 1 entries.\nUnreadable: 0. Duplicates: 1.\nFire Bolt\n"

        // When
        val actual = run("--kind", "spells", "--input", input.path, out = out) to out.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder whose entries are not cut from text is refused with exit 2`() {
        // Given
        val err = StringBuilder()
        val expected = 2 to "System dnd5.5e can't import \"monsters\" yet\n"

        // When
        val actual = run("--kind", "monsters", "--input", "spells.txt", err = err) to err.toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no folder kind another system or no text is told how it is used and a text that cannot be read exits 1`() {
        // Given
        val err = StringBuilder()
        val missing = createTempDirectory("spells").toFile().resolve("absent.txt").path
        val expected = listOf(2, 2, 2, 1) to "Can't read $missing\n"

        // When
        val codes = listOf(
            run("--input", missing),
            run("--kind", "spells", "--system", "d6", "--input", missing),
            run("--kind", "spells"),
            run("--kind", "spells", "--input", missing, err = err),
        )
        val actual = codes to err.toString()

        // Then
        assertEquals(expected, actual)
    }
}
