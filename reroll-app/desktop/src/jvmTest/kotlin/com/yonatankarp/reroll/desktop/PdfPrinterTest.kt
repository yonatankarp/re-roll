package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.print.Ink
import com.yonatankarp.reroll.ui.print.Printout
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.image.BufferedImage
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// The player prints a sheet of the party on the desktop, and it is shown in the system's viewer as a PDF.
class PdfPrinterTest {
    private val scratch: Path = createTempDirectory("printed-")
    private val twoPages = { _: Printout, _: String ->
        List(2) { PrintedPage(BufferedImage(PAGE_DOTS_WIDE, PAGE_DOTS_TALL, BufferedImage.TYPE_BYTE_GRAY), emptyList()) }
    }

    @Test
    fun `each printed page is an A4 page of the PDF shown`() {
        // Given
        val viewer = Watched()
        val expected = listOf(PDRectangle.A4.width to PDRectangle.A4.height, PDRectangle.A4.width to PDRectangle.A4.height)

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road")
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { pdf -> pdf.pages.map { it.mediaBox.width to it.mediaBox.height } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the PDF is named for the sheet`() {
        // Given
        val viewer = Watched()
        val expected = "Ash sheet.pdf"

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road")
        val actual = viewer.shown.single().name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero named for a device windows keeps is printed under a name windows takes`() {
        // Given
        val viewer = Watched()
        val expected = "Con sheet.pdf"

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch, twoPages).print(ashsSheet(name = "Con"), "Ambush on the Old Road")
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
        val expected = 2

        // When
        repeat(2) { PdfPrinter(viewer, ::dndPrintout, scratch, twoPages).print(ashsSheet(), "Ambush on the Old Road") }
        val actual = viewer.shown.distinct().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the printed pdf carries the sheet's words to find copy and read aloud`() {
        // Given
        val viewer = Watched()
        val where = "Ambush on the Old Road · Camp in the Pines"
        val expected = listOf("Ash", "Fighter 2", "Armor Class", "Strength", "Scimitar", "1d6+2 slashing", "Athletics", where, "page 1 of 1")

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch).print(ashsSheet(), where)
        val words = Loader.loadPDF(viewer.shown.single().toFile()).use { PDFTextStripper().getText(it) }
        val actual = expected.filter { it in words }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the words are laid over the page unseen, on the line they are drawn on`() {
        // Given
        val viewer = Watched()
        val line = Ink("Armor Class", 100f, 200f, 80f, 12f)
        val onePage = { _: Printout, _: String ->
            listOf(PrintedPage(BufferedImage(PAGE_DOTS_WIDE, PAGE_DOTS_TALL, BufferedImage.TYPE_BYTE_GRAY), listOf(line)))
        }
        // Drawn neither filled nor stroked, its left edge where the line starts and its baseline four fifths down it.
        val expected = Laid(RenderingMode.NEITHER, 100f, 209.6f)

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch, onePage).print(ashsSheet(), "Ambush on the Old Road")
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use(::laidOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a minus the pdf's face has no sign for is written as a hyphen`() {
        // Given
        val viewer = Watched()
        val onePage = { _: Printout, _: String ->
            listOf(PrintedPage(BufferedImage(PAGE_DOTS_WIDE, PAGE_DOTS_TALL, BufferedImage.TYPE_BYTE_GRAY), listOf(Ink("−1 Athletics", 100f, 200f, 80f, 12f))))
        }
        val expected = "-1 Athletics"

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch, onePage).print(ashsSheet(), "Ambush on the Old Road")
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { PDFTextStripper().getText(it) }.trim()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each page's foot says which page of how many it is`() {
        // Given
        val viewer = Watched()
        val expected = listOf(true, true)

        // When
        PdfPrinter(viewer, ::dndPrintout, scratch).print(aLongSheet(), "Ambush on the Old Road")
        val actual = Loader.loadPDF(viewer.shown.single().toFile()).use { pdf ->
            (1..2).map { page ->
                val words = PDFTextStripper().apply {
                    startPage = page
                    endPage = page
                }.getText(pdf)
                "page $page of 2" in words
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet whose lists run past a page is printed on as many pages as it fills`() {
        // Given
        val expected = 2

        // When
        val actual = printedPages(dndPrintout(aLongSheet()), "Ambush on the Old Road", dotsPerInch = 72).size

        // Then
        assertEquals(expected, actual)
    }
}

// An A4 page at 72 dots an inch.
private const val PAGE_DOTS_WIDE = 595
private const val PAGE_DOTS_TALL = 842
