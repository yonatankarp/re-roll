package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.OfficialSheet
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField
import java.nio.file.Files
import java.nio.file.Path

/**
 * The application's [OfficialSheet] on a desktop: the form at [form] in the player's content folder, none where the
 * game has no folder; filled with the [fields] a sheet gives it, by name, a field the form lacks passed over, written
 * beside the sheets the game prints under [scratch], and shown in the system's [viewer]. The player's copy is never
 * changed.
 */
class OfficialForm(
    private val form: Path?,
    private val viewer: Viewer,
    private val fields: (Sheet) -> FormFields,
    private val scratch: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : OfficialSheet {
    override fun found(): Boolean = form != null && Files.isRegularFile(form)

    override fun fill(sheet: Sheet) {
        val kept = form ?: error("The game has no content folder to keep the official sheet in.")
        val filled = fields(sheet)
        val file = paperFor(scratch, "${sheet.title} official sheet")
        Loader.loadPDF(kept.toFile()).use { pdf ->
            val acro = pdf.documentCatalog.acroForm ?: error("The official sheet in the content folder is not a form to fill.")
            filled.text.forEach { (name, words) -> (acro.getField(name) as? PDTextField)?.value = words }
            filled.ticked.forEach { name -> (acro.getField(name) as? PDCheckBox)?.check() }
            pdf.save(file.toFile())
        }
        viewer.show(file)
    }
}
