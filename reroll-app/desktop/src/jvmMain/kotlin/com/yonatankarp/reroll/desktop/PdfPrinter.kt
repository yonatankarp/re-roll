package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Printer
import com.yonatankarp.reroll.ui.print.Ink
import com.yonatankarp.reroll.ui.print.Printout
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode
import java.nio.file.Files
import java.nio.file.Path

/**
 * The application's [Printer] on a desktop: a sheet laid out for paper by its rule system's [layout], its printed pages
 * ([pages]) made an A4 PDF, a page to a page, each page's picture with its words laid invisibly over it where they
 * are drawn, so the PDF can be searched, copied from and read aloud; written in a folder of its own under [scratch],
 * named for the sheet, and shown in the system's [viewer], from which the player prints it or keeps it where they like.
 */
class PdfPrinter(
    private val viewer: Viewer,
    private val layout: (Sheet) -> Printout,
    private val scratch: Path = Path.of(System.getProperty("java.io.tmpdir")),
    private val pages: (Printout, String) -> List<PrintedPage> = { printout, place -> printedPages(printout, place) },
) : Printer {
    override fun print(sheet: Sheet, place: String) {
        // "Ash sheet.pdf": never a bare name Windows keeps for a device, as a hero named Con or Nul would be.
        val file = paperFor(scratch, "${sheet.title} sheet")
        PDDocument().use { pdf ->
            val face = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            pages(layout(sheet), place).forEach { printed ->
                val page = PDPage(PDRectangle.A4)
                pdf.addPage(page)
                val image = LosslessFactory.createFromImage(pdf, printed.picture)
                PDPageContentStream(pdf, page).use { pen ->
                    pen.drawImage(image, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                    printed.ink.forEach { line -> pen.hidden(line, face, page.mediaBox.height) }
                }
            }
            pdf.documentInformation.title = sheet.title
            pdf.save(file.toFile())
        }
        viewer.show(file)
    }
}

// The [line]'s words written over where they are drawn, neither filled nor stroked, so they are found but never seen;
// set on the line's baseline and stretched to its width, so a selection covers the words drawn.
private fun PDPageContentStream.hidden(line: Ink, face: PDType1Font, pageHeight: Float) {
    val words = writable(line.text, face).trim()
    if (words.isEmpty() || line.width <= 0f || line.height <= 0f) return
    val size = line.height * TEXT_TO_LINE
    val natural = face.getStringWidth(words) / GLYPH_UNITS * size
    beginText()
    setRenderingMode(RenderingMode.NEITHER)
    setFont(face, size)
    if (natural > 0f) setHorizontalScaling(line.width / natural * PERCENT)
    newLineAtOffset(line.left, pageHeight - line.top - line.height * BASELINE)
    showText(words)
    endText()
}

// [text] as [face] can write it: a sign it has no glyph for written as the nearest it has, or left out.
private fun writable(text: String, face: PDType1Font): String = text.map { sign ->
    val near = NEAREST[sign] ?: sign
    near.takeIf { runCatching { face.encode(it.toString()) }.isSuccess } ?: ' '
}.joinToString("")

// The nearest sign a PDF's standard faces write for one the sheet prints: a minus, and a slot used or not yet.
private val NEAREST = mapOf('−' to '-', '●' to '•', '○' to 'o')

// A line's type is about four fifths of its height, its baseline about four fifths down.
private const val TEXT_TO_LINE = 0.8f
private const val BASELINE = 0.8f
private const val GLYPH_UNITS = 1000f
private const val PERCENT = 100f

/**
 * Where a sheet titled [title] is written as a PDF: in a new folder under [scratch], so two never share a file, named
 * for the sheet with only what every system takes in a file's name, anything else a space, or "sheet" where nothing of
 * it is left.
 */
internal fun paperFor(scratch: Path, title: String): Path {
    val kept = title.map { if (it.isLetterOrDigit() || it == '-') it else ' ' }.joinToString("")
    val name = kept.split(' ').filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { "sheet" }
    return Files.createTempDirectory(scratch, "re-roll-").resolve("$name.pdf")
}
