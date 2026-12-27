package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.installed.dndCoverage
import com.yonatankarp.reroll.yaml.library.checkCoverage
import com.yonatankarp.reroll.yaml.plugin.Folders
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's library headings and its entities dumped for the text check.
class HeadingsTest {
    @Test
    fun `each heading is dumped with its body verdict and every entity and each entity with its book and library headings`() {
        // Given
        val report = checkCoverage(Folders(anAshfallStorage()), listOf("books"), dndCoverage)
        val expected = ashfallHeadings()

        // When
        val actual = headingsJson(report)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the command line writes the dump where it is told and counts the books and entities`() {
        // Given
        val storage = anAshfallStorage()
        val told = StringBuilder()
        val expected = Triple(0, ashfallHeadings(), "1 books, 2 entities\n")

        // When
        val code = HeadingsCommandLine(storage, listOf("books"), told, StringBuilder()).run(listOf("out.json"))
        val actual = Triple(code, storage.resolve("out.json").readText(), told.toString())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more than one argument is told how it is used and exits 2`() {
        // Given
        val told = StringBuilder()
        val expected = 2 to "Usage: headings [out.json]\n"

        // When
        val code = HeadingsCommandLine(anAshfallStorage(), listOf("books"), StringBuilder(), told).run(listOf("a.json", "b.json"))
        val actual = code to told.toString()

        // Then
        assertEquals(expected, actual)
    }
}
