package com.yonatankarp.reroll.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed
import com.yonatankarp.reroll.ui.print.PrintedSheet
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads
import java.awt.image.BufferedImage
import kotlin.math.roundToInt

/**
 * [sheet]'s printed pages, each naming [adventure], drawn at [dotsPerInch] in shades of grey, the page's ink being
 * black and its paper white; as many as the sheet fills.
 */
@OptIn(ExperimentalResourceApi::class)
fun printedPages(sheet: Sheet, adventure: String, dotsPerInch: Int = PRINTER_DOTS): List<BufferedImage> {
    val density = Density(dotsPerInch / POINTS_AN_INCH)
    val wide = (Printed.PAGE_WIDTH.value * density.density).roundToInt()
    val tall = (Printed.PAGE_HEIGHT.value * density.density).roundToInt()
    var pages = 1
    val drawn = mutableListOf<BufferedImage>()
    while (drawn.size < pages) {
        val page = drawn.size
        val scene = ImageComposeScene(wide, tall, density) { PrintedSheet(sheet, adventure, page) { pages = it } }
        try {
            // The book's faces are read as the page is first drawn; it is drawn again once they are.
            scene.render()
            runBlocking { awaitPendingResourceStateLoads() }
            scene.render()
            drawn += greyOf(scene.render().toComposeImageBitmap().toAwtImage())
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
