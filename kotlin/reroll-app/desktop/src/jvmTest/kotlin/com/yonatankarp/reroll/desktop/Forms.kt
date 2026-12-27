package com.yonatankarp.reroll.desktop

import org.apache.pdfbox.cos.COSDictionary
import org.apache.pdfbox.cos.COSName
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDResources
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAppearanceEntry
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField
import java.nio.file.Path

/**
 * A form-fillable sheet written to [file], standing in for the player's copy of the official one: a text field for
 * each of [texts] and a check box for each of [boxes], by name, one under the other.
 */
fun aFormAt(file: Path, texts: List<String>, boxes: List<String>): Path {
    PDDocument().use { pdf ->
        val page = PDPage(PDRectangle.A4)
        pdf.addPage(page)
        val acro = PDAcroForm(pdf)
        pdf.documentCatalog.acroForm = acro
        val resources = PDResources()
        resources.put(COSName.getPDFName("Helv"), PDType1Font(Standard14Fonts.FontName.HELVETICA))
        acro.defaultResources = resources
        acro.defaultAppearance = "/Helv 0 Tf 0 g"
        texts.forEachIndexed { index, name ->
            val field = PDTextField(acro)
            field.partialName = name
            field.defaultAppearance = "/Helv 10 Tf 0 g"
            val widget = field.widgets.first()
            widget.rectangle = PDRectangle(50f, 800f - index * 20f, 200f, 16f)
            widget.page = page
            page.annotations.add(widget)
            acro.fields.add(field)
        }
        boxes.forEachIndexed { index, name ->
            val box = PDCheckBox(acro)
            box.partialName = name
            val widget = box.widgets.first()
            widget.rectangle = PDRectangle(300f, 800f - index * 20f, 12f, 12f)
            widget.page = page
            val states = COSDictionary()
            states.setItem(COSName.getPDFName("Yes"), PDAppearanceStream(pdf).cosObject)
            states.setItem(COSName.Off, PDAppearanceStream(pdf).cosObject)
            val looks = PDAppearanceDictionary()
            looks.setNormalAppearance(PDAppearanceEntry(states))
            widget.appearance = looks
            widget.appearanceState = COSName.Off
            page.annotations.add(widget)
            acro.fields.add(box)
        }
        pdf.save(file.toFile())
    }
    return file
}
