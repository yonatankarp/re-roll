package com.yonatankarp.reroll.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.look.Printed
import com.yonatankarp.reroll.ui.print.Ink
import com.yonatankarp.reroll.ui.print.PrintedSheet
import com.yonatankarp.reroll.ui.print.Printout
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads
import java.awt.image.BufferedImage
import kotlin.math.roundToInt

/**
 * [printout]'s printed pages, each naming the [place] it was printed from, drawn at [dotsPerInch] in shades of grey,
 * the page's ink being black and its paper white, each with its lines of words where they lie, in points; as many as
 * the printout fills.
 */
@OptIn(ExperimentalResourceApi::class)
fun printedPages(printout: Printout, place: String, dotsPerInch: Int = PRINTER_DOTS): List<PrintedPage> {
    val density = Density(dotsPerInch / POINTS_AN_INCH)
    val wide = (Printed.PAGE_WIDTH.value * density.density).roundToInt()
    val tall = (Printed.PAGE_HEIGHT.value * density.density).roundToInt()
    // The book's faces are read as a page is first drawn: a first page drawn and put away has them read for the rest.
    ImageComposeScene(wide, tall, density) { PrintedSheet(printout, place, 0) }.let { warming ->
        try {
            warming.render()
            runBlocking { awaitPendingResourceStateLoads() }
        } finally {
            warming.close()
        }
    }
    var pages = 1
    val drawn = mutableListOf<PrintedPage>()
    while (drawn.size < pages) {
        val page = drawn.size
        // A line is told again whenever the page is laid out anew; it is kept once.
        val ink = LinkedHashSet<Ink>()
        val scene = ImageComposeScene(wide, tall, density) {
            PrintedSheet(printout, place, page, onPages = { pages = it }, onInk = { ink += it })
        }
        try {
            scene.render()
            val picture = greyOf(scene.render().toComposeImageBitmap().toAwtImage())
            val scale = density.density
            drawn += PrintedPage(picture, ink.map { Ink(it.text, it.left / scale, it.top / scale, it.width / scale, it.height / scale) })
        } finally {
            scene.close()
        }
    }
    return drawn
}

// A page in shades of grey, a byte to a dot, as black ink on white paper needs no more.
private fun greyOf(page: BufferedImage): BufferedImage {
    val grey = BufferedImage(page.width, page.height, BufferedImage.TYPE_BYTE_GRAY)
    val pen = grey.createGraphics()
    try {
        pen.drawImage(page, 0, 0, null)
    } finally {
        pen.dispose()
    }
    return grey
}

/** The dots an inch a printer lays down for print that reads as sharp as type. */
private const val PRINTER_DOTS = 300

/** The points an inch, a printed page's dp. */
private const val POINTS_AN_INCH = 72f
