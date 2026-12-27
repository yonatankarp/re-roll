package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.ui.print.Ink
import java.awt.image.BufferedImage

/**
 * A printed page: its [picture], and each line of its words as it lies on the page ([ink]), measured in points from
 * the page's top left corner.
 */
class PrintedPage(val picture: BufferedImage, val ink: List<Ink>)
