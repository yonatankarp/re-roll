package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.picture.PictureCodec
import com.yonatankarp.reroll.importer.picture.Size
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The webp command: the books' pictures converted, and what came of it told.
class WebpCommandTest {
    private val webp = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/webp")

    // Each WebP written as a PNG under its WebP name, so no encoder is needed.
    private val pngs = object : PictureCodec {
        override fun size(file: File) = read(file).let { Size(it.width, it.height) }

        override fun read(file: File): BufferedImage = checkNotNull(ImageIO.read(file))

        override fun write(image: BufferedImage, highQuality: Boolean, target: File) {
            ImageIO.write(image, "png", target)
        }
    }

    @Test
    fun `the command tells what it converted cropped shrank skipped and found missing`() {
        // Given
        val books = createTempDirectory("books").toFile().also { webp.resolve("before").copyRecursively(it) }
        val out = StringBuilder()
        val expected = 0 to
            "\nConverted 5 pictures, cropped 1 battle maps.\n" +
            "Pictures: 0.00 GB before, 0.00 GB after.\n" +
            "cropped: adventures/ashfall/assets/fight.webp\n" +
            "uncropped (a scene shows it whole): adventures/ashfall/assets/shown.webp\n" +
            "shrunk: assets/bestiary/wide.webp\n" +
            "skipped: adventures/ashfall/assets/huge.png: 16400×10 is over WebP's limit\n" +
            "skipped: assets/bestiary/both: both .jpg and .png\n" +
            "missing (not in the books in any format): adventures/ashfall/scenes.yaml names assets/ghost.png, which isn't there\n"

        // When
        val code = ImportCommandLine(out, StringBuilder(), pngs).run(listOf("webp", "--books", books.path))
        // The pictures' own lines come first, one each; the report follows the blank line after them.
        val actual = code to out.substring(out.indexOf("\nConverted"))

        // Then
        assertEquals(expected, actual)
    }
}
