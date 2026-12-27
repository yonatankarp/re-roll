package com.yonatankarp.reroll.desktop

import org.apache.pdfbox.contentstream.operator.Operator
import org.apache.pdfbox.cos.COSNumber
import org.apache.pdfbox.pdfparser.PDFStreamParser
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import kotlin.math.roundToInt

/**
 * How a PDF's first page lays its first line of words: the [mode] its text is drawn in, and where its first letter
 * stands, [left] from the page's left edge and its baseline [baseline] down from the top, in points to a tenth.
 */
data class Laid(val mode: RenderingMode?, val left: Float, val baseline: Float)

/** How [pdf]'s first page lays its first line of words. */
fun laidOf(pdf: PDDocument): Laid {
    val page = pdf.getPage(0)
    val tokens = PDFStreamParser(page).parse()
    // The rendering mode is the number set just before the page's first "Tr".
    val mode = tokens.indices.firstOrNull { (tokens[it] as? Operator)?.name == "Tr" }
        ?.let { (tokens[it - 1] as? COSNumber)?.intValue() }?.let(RenderingMode::fromInt)
    val first = mutableListOf<TextPosition>()
    object : PDFTextStripper() {
        override fun writeString(text: String, textPositions: List<TextPosition>) {
            if (first.isEmpty()) first += textPositions
        }
    }.getText(pdf)
    val letter = first.first()
    return Laid(mode, tenths(letter.xDirAdj), tenths(letter.yDirAdj))
}

private fun tenths(points: Float): Float = (points * 10).roundToInt() / 10f
