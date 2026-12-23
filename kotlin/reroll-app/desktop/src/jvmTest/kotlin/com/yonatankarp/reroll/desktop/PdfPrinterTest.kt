package com.yonatankarp.reroll.desktop

import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.common.PDRectangle
import java.awt.image.BufferedImage
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// The player prints a sheet of the party on the desktop, and it is shown in the system's viewer as a PDF.
class PdfPrinterTest {
    private val scratch: Path = createTempDirectory("printed-")
    private val twoPages = { _: com.yonatankarp.reroll.application.port.input.shown.Sheet, _: String ->
        List(2) { BufferedImage(PAGE_DOTS_WIDE, PAGE_DOTS_TALL, BufferedImage.TYPE_BYTE_GRAY) }
    }

    @Test
    fun `each printed page is an A4 page of the PDF shown`() {
        // Given
        val viewer = Watched()
        val expected = listOf(PDRectangle.A4.width to PDRectangle.A4.height, PDRectangle.A4.width to PDRectangle.A4.height)

        // When
        PdfPrinter(viewer, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road")
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { pdf -> pdf.pages.map { it.mediaBox.width to it.mediaBox.height } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the PDF is named for the sheet`() {
        // Given
        val viewer = Watched()
        val expected = "Ash.pdf"

        // When
        PdfPrinter(viewer, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road")
        val actual = viewer.shown.single().name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title with what a file's name cannot hold is named without it`() {
        // Given
        val expected = "Corin Vale the Wise.pdf"

        // When
        val actual = paperFor(scratch, "Corin: Vale/the \"Wise\"?").name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title with nothing a file's name can hold is named sheet`() {
        // Given
        val expected = "sheet.pdf"

        // When
        val actual = paperFor(scratch, "?*/").name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two sheets of the same name are kept apart`() {
        // Given
        val viewer = Watched()

        // When
        repeat(2) { PdfPrinter(viewer, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road") }
        val actual = viewer.shown.distinct().size

        // Then
        assertEquals(2, actual)
    }

    @Test
    fun `a sheet whose lists run past a page is printed on as many pages as it fills`() {
        // Given
        val expected = 2

        // When
        val actual = printedPages(aLongSheet(), "Ambush on the Old Road", dotsPerInch = 72).size

        // Then
        assertEquals(expected, actual)
    }
}

// An A4 page at 72 dots an inch.
private const val PAGE_DOTS_WIDE = 595
private const val PAGE_DOTS_TALL = 842
