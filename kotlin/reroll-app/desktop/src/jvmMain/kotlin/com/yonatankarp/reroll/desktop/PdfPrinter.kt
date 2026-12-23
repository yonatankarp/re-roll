package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Printer
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path

/**
 * The application's [Printer] on a desktop: a sheet's printed pages ([pages]) made an A4 PDF, a page to a page, written
 * in a folder of its own under [scratch], named for the sheet, and shown in the system's [viewer], from which the
 * player prints it or keeps it where they like.
 */
class PdfPrinter(
    private val viewer: Viewer,
    private val scratch: Path = Path.of(System.getProperty("java.io.tmpdir")),
    private val pages: (Sheet, String) -> List<BufferedImage> = { sheet, adventure -> printedPages(sheet, adventure) },
) : Printer {
    override fun print(sheet: Sheet, adventure: String) {
        val file = paperFor(scratch, sheet.title)
        PDDocument().use { pdf ->
            pages(sheet, adventure).forEach { picture ->
                val page = PDPage(PDRectangle.A4)
                pdf.addPage(page)
                val image = LosslessFactory.createFromImage(pdf, picture)
                PDPageContentStream(pdf, page).use { it.drawImage(image, 0f, 0f, page.mediaBox.width, page.mediaBox.height) }
            }
            pdf.documentInformation.title = sheet.title
            pdf.save(file.toFile())
        }
        viewer.show(file)
    }
}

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
