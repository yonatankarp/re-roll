package com.yonatankarp.reroll.yaml.plugin

import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals

// Every file of a storage, a manifest, a story's file, an art index or a picture, is read through one door, which
// never throws for a name the file system refuses and never reads a file past the most it takes.
class FileTextTest {
    @Test
    fun `a path the file system cannot name is no file`() {
        // Given
        val storage = aStorage { file("p/adventures/tale/adventure.yaml", "title: Tale\n") }
        val expected = FileText.Missing

        // When
        val actual = fileText(Folders(storage.folder), "p/adventures/tale/adventure.yaml\u0000.yaml")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file as large as the most read is read whole`() {
        // Given
        val storage = aStorage { aFileOf(MOST_BYTES_READ.toLong(), "p/adventures/tale/assets/cover.png") }
        val expected = "16777216 bytes read"

        // When
        val actual = fileText(Folders(storage.folder), "p/adventures/tale/assets/cover.png").told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file one byte larger than the most read is refused by its path in the storage`() {
        // Given
        val storage = aStorage { aFileOf(MOST_BYTES_READ + 1L, "p/adventures/tale/assets/cover.png") }
        val expected = "failed: larger than 16777216 bytes: p/adventures/tale/assets/cover.png"

        // When
        val actual = fileText(Folders(storage.folder), "p/adventures/tale/assets/cover.png").told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file of three gibibytes is refused by its path in the storage`() {
        // Given
        val storage = aStorage { aFileOf(3L * 1024 * 1024 * 1024, "p/adventures/tale/assets/cover.png") }
        val expected = "failed: larger than 16777216 bytes: p/adventures/tale/assets/cover.png"

        // When
        val actual = fileText(Folders(storage.folder), "p/adventures/tale/assets/cover.png").told

        // Then
        assertEquals(expected, actual)
    }

    /** A file at [path] of [size] bytes, none of them written, so it takes no room on a disk that leaves holes. */
    private fun Storage.aFileOf(size: Long, path: String) {
        file(path, "")
        RandomAccessFile(folder.resolve(path).toFile(), "rw").use { it.setLength(size) }
    }

    /** What came of a read, in words: how many bytes were read, or why it failed, or that there is no file. */
    private val FileText.told: String
        get() = when (this) {
            FileText.Missing -> "missing"
            is FileText.Failed -> "failed: $reason"
            is FileText.Read -> "${bytes.size} bytes read"
        }
}
