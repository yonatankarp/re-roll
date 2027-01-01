package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import java.io.ByteArrayOutputStream
import java.nio.file.FileSystem
import java.nio.file.FileSystems
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readBytes
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeBytes
import kotlin.test.Test
import kotlin.test.assertEquals

// Where each heading an entry names is now in the books under the roots: through its book's record of section ids,
// aliases included, so a section a re-save moved still opens; and nowhere where no record leads it.
class BookSectionsTest {
    @Test
    fun `a heading leads to itself, to its alias, and through its file's alias with its anchor`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0002-gloom#night-words", "hb/0001-gloom", "hb/0001-gloom#night-words")
        val expected = listOf("hb/0002-gloom#night-words", "hb/0002-gloom", "hb/0002-gloom#night-words")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading no record leads to a heading of leads nowhere`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0009-gone", "hb/0001-gloom#attic", "xb/0002-gloom", "hb", "0002-gloom")
        val expected = listOf<String?>(null, null, null, null, null)

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose record cannot be read has no section, and the other books' still lead`() {
        // Given
        val sections = aStorage {
            aHandbookSavedAgain()
            file("books/library/ob/0001-murk.md", "## Murk\n")
            file("books/library/ob/ids.json", "{ not json")
        }.sections()
        val asked = listOf("ob/0001-murk", "hb/0001-gloom")
        val expected = listOf(null, "hb/0002-gloom")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book whose record the storage will not let be read has no section, never an error, and the other books' still lead`() {
        // Given
        val storage = aStorage {
            aHandbookSavedAgain()
            file("books/library/ob/0001-murk.md", "## Murk\n")
            file("books/library/ob/ids.json", """{"ids": ["0001-murk"], "aliases": {}}""")
        }
        val zipped = storage.booksZippedWithDamaged("library/ob/ids.json")
        val sections = BookSections.under(Folders(storage.folder, mapOf("books" to zipped.getPath("/"))), listOf("plugins", "books"))
        val asked = listOf("ob/0001-murk", "hb/0001-gloom")
        val expected = listOf(null, "hb/0002-gloom")

        // When
        val actual = zipped.use { asked.map(sections::resolve) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book with no record has no section`() {
        // Given
        val sections = aStorage { file("books/library/ob/0001-murk.md", "## Murk\n") }.sections()
        val expected = null

        // When
        val actual = sections.resolve("ob/0001-murk")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record is read from the root that holds its book`() {
        // Given
        val sections = aStorage {
            file("plugins/library/sb/0002-dawn.md", "## Dawn\n")
            file("plugins/library/sb/ids.json", """{"ids": ["0002-dawn"], "aliases": {"0001-dawn": "0002-dawn"}}""")
            aHandbookSavedAgain()
        }.sections()
        val asked = listOf("sb/0001-dawn", "hb/0001-gloom")
        val expected = listOf("sb/0002-dawn", "hb/0002-gloom")

        // When
        val actual = asked.map(sections::resolve)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book under two roots is led by the later root's record`() {
        // Given
        val sections = aStorage {
            file("plugins/library/hb/0001-gloom.md", "## Gloom\n")
            file("plugins/library/hb/ids.json", """{"ids": ["0001-gloom"], "aliases": {}}""")
            aHandbookSavedAgain()
        }.sections()
        val expected = "hb/0002-gloom"

        // When
        val actual = sections.resolve("hb/0001-gloom")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section's heading is the one its file prints for its id, read from the library whose record leads it`() {
        // Given
        val sections = aStorage {
            file("plugins/library/hb/0002-gloom.md", "## Daylight\n### Noon\n")
            file("plugins/library/hb/ids.json", """{"ids": ["0002-gloom", "0002-gloom#noon"], "aliases": {}}""")
            aHandbookSavedAgain()
        }.sections()
        val asked = listOf("hb/0002-gloom", "hb/0002-gloom#night-words", "hb/0002-gloom#attic", "hb/0003-none", "ob/0001-murk")
        val expected = listOf("Gloom", "Night Words", null, null, null)

        // When
        val actual = asked.map(sections::heading)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box or notes fragment at a links end is kept where the heading leads, and its heading is the one before the fragment`() {
        // Given
        val sections = aStorage { aHandbookSavedAgain() }.sections()
        val asked = listOf("hb/0001-gloom#night-words#box=2", "hb/0001-gloom#box=1-3", "hb/0001-gloom#night-words#notes", "hb/0001-gloom#notes")
        val expected = listOf(
            listOf("hb/0002-gloom#night-words#box=2", "Night Words"),
            listOf("hb/0002-gloom#box=1-3", "Gloom"),
            listOf("hb/0002-gloom#night-words#notes", "Night Words"),
            listOf("hb/0002-gloom#notes", "Gloom"),
        )

        // When
        val actual = asked.map { link -> sections.resolve(link).let { listOf(it, it?.let(sections::heading)) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part linked whole takes its notes out, before it or after it, and the rest keep their order`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#hall#notes", "kb/0003-yard", "kb/0002-keep#hall", "kb/0002-keep#gate#notes")
        val expected = listOf("kb/0003-yard", "kb/0002-keep#hall", "kb/0002-keep#gate#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file linked whole takes out the notes of every part of it, whatever its level, and of the file`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep", "kb/0002-keep#notes", "kb/0002-keep#hall#notes", "kb/0002-keep#gate#notes", "kb/0003-yard#notes")
        val expected = listOf("kb/0002-keep", "kb/0003-yard#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part linked whole takes out the notes of a part under it, never of one beside it`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#hall", "kb/0002-keep#stair#notes", "kb/0002-keep#well#notes", "kb/0002-keep#loft#notes")
        val expected = listOf("kb/0002-keep#hall", "kb/0002-keep#well#notes", "kb/0002-keep#loft#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file's notes take out those of a part printed at a higher level than the file's heading`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#notes", "kb/0002-keep#gate#notes")
        val expected = listOf("kb/0002-keep#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part linked whole leaves in the notes of the file that holds it`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#hall", "kb/0002-keep#notes")
        val expected = listOf("kb/0002-keep#hall", "kb/0002-keep#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part's notes take out those of a part under it`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#stair#notes", "kb/0002-keep#hall#notes")
        val expected = listOf("kb/0002-keep#hall#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `notes linked through a moved heading's old id are left out where the part is linked where it is now`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#hall", "kb/0001-keep#hall#notes")
        val expected = listOf("kb/0002-keep#hall")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part linked whole through a moved heading's old id takes its notes out`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0001-keep#hall", "kb/0002-keep#hall#notes")
        val expected = listOf("kb/0002-keep#hall")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part's boxes and its notes are both kept, for together they are the part`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#hall#box=1", "kb/0002-keep#hall#notes", "kb/0002-keep#box=1-2")
        val expected = listOf("kb/0002-keep#hall#box=1", "kb/0002-keep#hall#notes", "kb/0002-keep#box=1-2")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no link that reads boxes is left out, whatever else reads them`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep", "kb/0002-keep#hall", "kb/0002-keep#hall#box=1", "kb/0002-keep#stair")
        val expected = listOf("kb/0002-keep", "kb/0002-keep#hall", "kb/0002-keep#hall#box=1", "kb/0002-keep#stair")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part its file no longer prints takes no notes out`() {
        // Given
        val sections = aStorage { aKeep() }.sections()
        val links = listOf("kb/0002-keep#cellar", "kb/0002-keep#hall#notes")
        val expected = listOf("kb/0002-keep#cellar", "kb/0002-keep#hall#notes")

        // When
        val actual = sections.resolveAll(links)

        // Then
        assertEquals(expected, actual)
    }

    private fun Storage.sections(): BookSections = BookSections.under(Folders(folder), listOf("plugins", "books"))

    // A handbook whose Gloom section moved from file 0001 to 0002, with its record of section ids saying so.
    private fun Storage.aHandbookSavedAgain() {
        file("books/library/hb/0002-gloom.md", "## Gloom\n### Night Words\n")
        file("books/library/hb/ids.json", """{"ids": ["0002-gloom", "0002-gloom#night-words"], "aliases": {"0001-gloom": "0002-gloom"}}""")
    }

    // A keep whose file moved from 0001 to 0002: a hall with a stair under it, a well beside the hall, and a gate printed at
    // a higher level than the file's own, with a loft under it; a yard in a file of its own; and a cellar its record lists that its file no longer prints.
    private fun Storage.aKeep() {
        file("books/library/kb/0002-keep.md", "## Keep\n### Hall\n#### Stair\n### Well\n# Gate\n#### Loft\n")
        file("books/library/kb/0003-yard.md", "## Yard\n")
        file(
            "books/library/kb/ids.json",
            """{"ids": ["0002-keep", "0002-keep#hall", "0002-keep#stair", "0002-keep#well", "0002-keep#gate", "0002-keep#loft", "0002-keep#cellar", "0003-yard"], """ +
                """"aliases": {"0001-keep": "0002-keep"}}""",
        )
    }

    // The storage's books root as a zip, opened as a file system, its entry [damaged] there as a file whose data cannot be
    // inflated: a record no reading of it gets past, on every system and whoever reads it, as a permission cannot promise.
    @OptIn(ExperimentalPathApi::class)
    private fun Storage.booksZippedWithDamaged(damaged: String): FileSystem {
        val books = folder.resolve("books")
        val bytes = ByteArrayOutputStream()
        var damagedAt = -1
        ZipOutputStream(bytes).use { zip ->
            for (file in books.walk().filter { it.isRegularFile() }.sorted()) {
                val name = file.relativeTo(books).invariantSeparatorsPathString
                zip.putNextEntry(ZipEntry(name))
                // The local header is written through at once, so the entry's deflated data starts here.
                if (name == damaged) damagedAt = bytes.size()
                zip.write(file.readBytes())
                zip.closeEntry()
            }
        }
        val written = bytes.toByteArray()
        // A first deflate block of the reserved type, which no inflater reads.
        written[damagedAt] = DEFLATE_RESERVED_BLOCK
        val zipFile = folder.resolve("books.zip").also { it.writeBytes(written) }
        return FileSystems.newFileSystem(zipFile)
    }

    private companion object {
        const val DEFLATE_RESERVED_BLOCK: Byte = 0x07
    }
}
