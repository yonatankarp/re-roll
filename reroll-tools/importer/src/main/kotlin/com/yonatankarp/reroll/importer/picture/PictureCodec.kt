package com.yonatankarp.reroll.importer.picture

import java.awt.image.BufferedImage
import java.io.File

/** A picture's size in pixels. */
data class Size(val width: Int, val height: Int)

/** How pictures are read and written as WebP: their size, their pixels, and a picture written as a WebP file. */
interface PictureCodec {
    /** The size of the picture in [file]. */
    fun size(file: File): Size

    /** The pixels of the picture in [file]. */
    fun read(file: File): BufferedImage

    /**
     * Writes [image] to [target] as WebP: at quality 95 with sharp colour subsampling where it is [highQuality] (maps
     * and tokens, which keep crisp lines), else at quality 85.
     */
    fun write(image: BufferedImage, highQuality: Boolean, target: File)
}
