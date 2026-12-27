package com.yonatankarp.reroll.importer.picture

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// A books folder's pictures converted to WebP, battle maps cropped to their fights.
class ConvertBooksTest {
    private val webp = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/webp")

    private fun booksBefore(): File = createTempDirectory("books").toFile().also { webp.resolve("before").copyRecursively(it) }

    private fun filesOf(folder: File): List<String> = folder.walkTopDown().filter { it.isFile }.map { it.relativeTo(folder).invariantSeparatorsPath }.sorted().toList()

    private fun textsOf(folder: File): Map<String, String> = folder.walkTopDown()
        .filter { it.isFile && it.extension in listOf("yaml", "json", "md") }
        .associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() }.toSortedMap()

    // A map only fights use cropped to them, one a scene shows kept whole; a picture past 4096 shrunk and its index
    // told; a picture in two old formats and a map past WebP's limit skipped; a reference to no picture told.
    @Test
    fun `the books' pictures are converted and what came of it reported`() {
        // Given
        val books = booksBefore()
        val expected = Report(
            converted = 5,
            cropped = listOf("adventures/ashfall/assets/fight.webp"),
            uncropped = listOf("adventures/ashfall/assets/shown.webp"),
            shrunk = listOf("assets/bestiary/wide.webp"),
            skipped = listOf("adventures/ashfall/assets/huge.png: 16400×10 is over WebP's limit", "assets/bestiary/both: both .jpg and .png"),
            bytesBefore = 8538,
            bytesAfter = 0,
            missing = listOf("adventures/ashfall/scenes.yaml names assets/ghost.png, which isn't there"),
        )

        // When
        val actual = convertBooks(books, PngCodec()).copy(bytesAfter = 0)

        // Then
        assertEquals(expected, actual)
    }

    // References point at the WebP files, a cropped map's fights are measured from its new corner, and the index
    // gives the shrunk picture's new size; the old files are gone.
    @Test
    fun `the books' texts name the pictures written and only those files are left`() {
        // Given
        val books = booksBefore()
        val expected = textsOf(webp.resolve("after")) to webp.resolve("files.txt").readLines().filter { it.isNotBlank() }

        // When
        convertBooks(books, PngCodec())
        val actual = textsOf(books) to filesOf(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each picture is written at its size and maps and faces at high quality`() {
        // Given
        val books = booksBefore()
        val codec = PngCodec()
        val expected = webp.resolve("sizes.txt").readLines().filter { it.isNotBlank() } to listOf("face.webp", "fight.webp", "shown.webp")

        // When
        convertBooks(books, codec)
        val sizes = filesOf(books).filter { it.endsWith(".webp") }.map { path -> codec.size(books.resolve(path)).let { "$path ${it.width} ${it.height}" } }
        val actual = sizes to codec.highQuality.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second run does nothing`() {
        // Given
        val books = booksBefore()
        convertBooks(books, PngCodec())
        val expected = 0 to textsOf(books)

        // When
        val actual = convertBooks(books, PngCodec()).converted to textsOf(books)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `crops are framed by their union and measured from its corner`() {
        // Given
        val first = Crop(100, 50, 200, 100)
        val second = Crop(150, 20, 300, 60)
        val expected = Triple(Crop(100, 20, 350, 130), Crop(0, 30, 200, 100), Crop(50, 0, 300, 60))

        // When
        val union = Crop.union(listOf(first, second))
        val actual = Triple(union, first.rebased(union), second.rebased(union))

        // Then
        assertEquals(expected, actual)
    }
}
