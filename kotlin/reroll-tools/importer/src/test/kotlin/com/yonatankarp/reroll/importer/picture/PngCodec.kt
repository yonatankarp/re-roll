package com.yonatankarp.reroll.importer.picture

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * A codec made up for the tests: every picture read by the JDK, and each WebP written as a PNG under its WebP name, so
 * no encoder is needed; it remembers which were written at high quality.
 */
class PngCodec : PictureCodec {
    val highQuality = mutableListOf<String>()

    override fun size(file: File): Size = read(file).let { Size(it.width, it.height) }

    override fun read(file: File): BufferedImage = checkNotNull(ImageIO.read(file)) { "Not a picture: $file" }

    override fun write(image: BufferedImage, highQuality: Boolean, target: File) {
        if (highQuality) this.highQuality += target.name.removeSuffix(".part")
        ImageIO.write(image, "png", target)
    }
}
