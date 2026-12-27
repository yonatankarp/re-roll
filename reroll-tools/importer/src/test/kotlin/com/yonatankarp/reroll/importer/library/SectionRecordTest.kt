package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.SectionIds
import com.yonatankarp.reroll.yaml.library.headingsOf
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
        val record = sectionIds(before, null, after).ids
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
        val actual = sectionIds(before, null, after).ids.aliases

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
        val actual = sectionIds(before, null, after).ids.aliases

        // Then
        assertEquals(expected, actual)
    }

    // The heading before it would be a guess: a link to a gone heading is refused, never sent to a neighbour.
    // The id itself comes first when read, so the save can only tell it.
    @Test
    fun `an id a moved heading leaves to another of its name is told as reused`() {
        // Given
        val before = headings("0001-wolf" to "## Wolf\ngrey\n", "0002-wolf" to "## Wolf\nwhite\n")
        val after = headings("0001-tome" to "# Tome\n", "0002-wolf" to "## Wolf\ngrey\n", "0003-wolf" to "## Wolf\nwhite\n")
        val expected = mapOf("0001-wolf" to "0002-wolf") to listOf("0002-wolf")

        // When
        val record = sectionIds(before, null, after)
        val actual = record.ids.aliases to record.reused

        // Then
        assertEquals(expected, actual)
    }

    // By number alone the second copy would go to the nearer Aftermath, whose text is another.
    @Test
    fun `a second copy a save dropped goes to the copy kept with its text, not the nearest of its name`() {
        // Given
        val before = headings(
            "0001-aftermath" to "## Aftermath\nash\n", "0002-inn" to "## Inn\n", "0003-aftermath" to "## Aftermath\nsoot\n",
            "0004-gap" to "## Gap\n", "0005-aftermath" to "## Aftermath\nash\n", "0006-inn" to "## Inn\n", "0007-aftermath" to "## Aftermath\nsoot\n",
        )
        val after = headings("0001-aftermath" to "## Aftermath\nash\n", "0002-inn" to "## Inn\n", "0003-aftermath" to "## Aftermath\nsoot\n", "0004-gap" to "## Gap\n")
        val expected = mapOf("0005-aftermath" to "0001-aftermath", "0006-inn" to "0002-inn", "0007-aftermath" to "0003-aftermath")

        // When
        val actual = sectionIds(before, null, after).ids.aliases

        // Then
        assertEquals(expected, actual)
    }

    // By number alone it ties with the Wolf the grey one kept.
    @Test
    fun `a heading of a name whose text changed goes to the one of its name no other heading kept`() {
        // Given
        val before = headings("0001-wolf" to "## Wolf\ngrey\n", "0002-gap" to "## Gap\n", "0003-wolf" to "## Wolf\nwhite\n")
        val after = headings("0001-tome" to "# Tome\n", "0002-wolf" to "## Wolf\ngrey\n", "0003-gap" to "## Gap\n", "0004-wolf" to "## Wolf\npale\n")
        val expected = mapOf("0001-wolf" to "0002-wolf", "0002-gap" to "0003-gap", "0003-wolf" to "0004-wolf")

        // When
        val actual = sectionIds(before, null, after).ids.aliases

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a renamed heading goes to the one sharing most words with it, and one gone is told and gets no alias`() {
        // Given
        val before = headings("0001-moss" to "## Moss\n", "0002-old-moss-cellar" to "## Old Moss Cellar\ndamp\n", "0003-lost" to "## Lost\nnone\n")
        val after = headings("0001-moss" to "## Moss\n", "0002-gate" to "## Gate\n", "0003-moss-cellar" to "## Moss Cellar\nwet\n")
        val expected = Triple(mapOf("0002-old-moss-cellar" to "0003-moss-cellar"), listOf("0003-lost"), null)

        // When
        val record = sectionIds(before, null, after)
        val actual = Triple(record.ids.aliases, record.unmatched, record.ids.resolve("0003-lost"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id an earlier save moved to a heading now gone is told with it, and neither gets an alias`() {
        // Given
        val first = headings("0001-lost" to "## Lost\nnone\n", "0002-moss" to "## Moss\n")
        val second = headings("0001-tome" to "# Tome\n", "0002-lost" to "## Lost\nnone\n", "0003-moss" to "## Moss\n")
        val third = headings("0001-tome" to "# Tome\n", "0002-moss" to "## Moss\n")
        val expected = Triple(mapOf("0003-moss" to "0002-moss"), listOf("0001-lost", "0002-lost"), null)

        // When
        val record = sectionIds(second, sectionIds(first, null, second).ids, third)
        val actual = Triple(record.ids.aliases, record.unmatched, record.ids.resolve("0001-lost"))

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
        val earlier = sectionIds(first, null, second).ids
        val record = sectionIds(second, earlier, third).ids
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

    // A save over a damaged record would write a fresh one without the aliases it held, so it stops before touching the folder.
    @Test
    fun `a damaged record stops the save and leaves the library as it was`() {
        // Given
        val folder = createTempDirectory("library").toFile()
        writeLibrary(folder, "tome", Library("Tome", mapOf("0001-moss.md" to "## Moss\n"), emptyList()))
        folder.resolve(SectionIds.FILE).writeText("{ \"ids\": 3 }\n")
        val expected = listOf("0001-moss.md", SectionIds.FILE, "index.json") to "{ \"ids\": 3 }\n"

        // When
        assertFailsWith<IllegalStateException> { writeLibrary(folder, "tome", Library("Tome", mapOf("0002-moss.md" to "## Moss\n"), emptyList())) }
        val actual = folder.list().orEmpty().sorted() to folder.resolve(SectionIds.FILE).readText()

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
