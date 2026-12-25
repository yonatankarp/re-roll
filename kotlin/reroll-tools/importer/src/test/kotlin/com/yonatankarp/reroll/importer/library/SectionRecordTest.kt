package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.SectionIds
import com.yonatankarp.reroll.yaml.library.headingsOf
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The record of a library's section ids a save writes: an alias for each id that moved, to the heading it became.
class SectionRecordTest {
    @Test
    fun `a section put in front moves every file by one, each told by its file's alias alone`() {
        // Given
        val before = headings("0001-moss" to "## Moss\n### Cellar\ndamp\n", "0002-gate" to "## Gate\n### Arch\nstone\n")
        val after = headings("0001-tome" to "# Tome\n", "0002-moss" to "## Moss\n### Cellar\ndamp\n", "0003-gate" to "## Gate\n### Arch\nstone\n")
        val expected = mapOf("0001-moss" to "0002-moss", "0002-gate" to "0003-gate") to
            listOf("0002-moss", "0002-moss#cellar", "0003-gate", "0003-gate#arch")

        // When
        val record = sectionIds(before, null, after)
        val actual = record.aliases to listOf("0001-moss", "0001-moss#cellar", "0002-gate", "0002-gate#arch").map(record::resolve)

        // Then
        assertEquals(expected, actual)
    }

    // By name alone the nearest Actions would be the wrong one: the text tells them apart.
    @Test
    fun `sections that swap places keep their own text under a name they share`() {
        // Given
        val before = headings("0001-wolf" to "## Wolf\n", "0002-actions" to "### Actions\nbite\n", "0003-bear" to "## Bear\n", "0004-actions" to "### Actions\nclaw\n")
        val after = headings(
            "0001-tome" to "# Tome\n", "0002-bear" to "## Bear\n", "0003-actions" to "### Actions\nclaw\n",
            "0004-wolf" to "## Wolf\n", "0005-actions" to "### Actions\nbite\n",
        )
        val expected = mapOf("0001-wolf" to "0004-wolf", "0002-actions" to "0005-actions", "0003-bear" to "0002-bear", "0004-actions" to "0003-actions")

        // When
        val actual = sectionIds(before, null, after).aliases

        // Then
        assertEquals(expected, actual)
    }

    // In name order the first Actions would be the second one now.
    @Test
    fun `two sections of one name that swap behind a new section keep their own text`() {
        // Given
        val before = headings("0001-actions" to "## Actions\nbite\n", "0002-actions" to "## Actions\nclaw\n")
        val after = headings("0001-tome" to "# Tome\n", "0002-actions" to "## Actions\nclaw\n", "0003-actions" to "## Actions\nbite\n")
        val expected = mapOf("0001-actions" to "0003-actions")

        // When
        val actual = sectionIds(before, null, after).aliases

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a renamed heading goes to the one sharing most words with it, and one gone to the heading before it`() {
        // Given
        val before = headings("0001-moss" to "## Moss\n", "0002-old-moss-cellar" to "## Old Moss Cellar\ndamp\n", "0003-lost" to "## Lost\nnone\n")
        val after = headings("0001-moss" to "## Moss\n", "0002-gate" to "## Gate\n", "0003-moss-cellar" to "## Moss Cellar\nwet\n")
        val expected = mapOf("0002-old-moss-cellar" to "0003-moss-cellar", "0003-lost" to "0003-moss-cellar")

        // When
        val actual = sectionIds(before, null, after).aliases

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id an earlier save moved is led on to where its heading is now, the anchors its file's alias gave among them`() {
        // Given
        val first = headings("0001-moss" to "## Moss\n### Cellar\ndamp\n### Well\ndeep\n")
        val second = headings("0001-tome" to "# Tome\n", "0002-moss" to "## Moss\n### Cellar\ndamp\n### Well\ndeep\n")
        val third = headings(
            "0001-tome" to "# Tome\n", "0002-preface" to "## Preface\n", "0003-moss" to "## Moss\n### Well\ndeep\n",
            "0004-cellars" to "## Cellars\n### Cellar\ndamp\n",
        )
        val expected = listOf("0003-moss", "0004-cellars#cellar", "0003-moss#well", "0003-moss", "0004-cellars#cellar", "0003-moss#well")

        // When
        val earlier = sectionIds(first, null, second)
        val record = sectionIds(second, earlier, third)
        val actual = listOf("0001-moss", "0001-moss#cellar", "0001-moss#well", "0002-moss", "0002-moss#cellar", "0002-moss#well").map(record::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a library written again from the same page keeps its record byte for byte, its earlier aliases with it`() {
        // Given
        val folder = createTempDirectory("library").toFile()
        val first = Library("Tome", mapOf("0001-moss.md" to "## Moss\n### Cellar\ndamp\n"), emptyList())
        val second = Library("Tome", mapOf("0001-tome.md" to "# Tome\n", "0002-moss.md" to "## Moss\n### Cellar\ndamp\n"), emptyList())
        writeLibrary(folder, "tome", first)
        writeLibrary(folder, "tome", second)
        val written = folder.resolve(SectionIds.FILE).readText()
        val expected = written to mapOf("0001-moss" to "0002-moss")

        // When
        writeLibrary(folder, "tome", second)
        val again = folder.resolve(SectionIds.FILE).readText()
        val actual = again to SectionIds.of(again)?.aliases

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the record of an older copy is written beside the library it became and nothing else changes`() {
        // Given
        val older = createTempDirectory("older").toFile().apply { resolve("0001-moss.md").writeText("## Moss\n") }
        val folder = createTempDirectory("library").toFile().apply { resolve("0002-moss.md").writeText("## Moss\n") }
        val expected = listOf("0002-moss.md", SectionIds.FILE) to mapOf("0001-moss" to "0002-moss")

        // When
        recordLibrary(folder, "tome", older)
        val actual = folder.list().orEmpty().sorted() to SectionIds.of(folder.resolve(SectionIds.FILE).readText())?.aliases

        // Then
        assertEquals(expected, actual)
    }

    private fun headings(vararg files: Pair<String, String>): List<Heading> = files.flatMap { (stem, text) -> headingsOf("tome", "$stem.md", text) }
}
