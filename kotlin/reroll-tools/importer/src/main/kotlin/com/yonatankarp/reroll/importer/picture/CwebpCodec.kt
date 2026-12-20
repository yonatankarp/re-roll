package com.yonatankarp.reroll.importer.picture

import java.awt.image.BufferedImage
import java.io.File
import java.io.RandomAccessFile
import javax.imageio.ImageIO

/**
 * WebP written by libwebp's own `cwebp` and read by its `dwebp`, both found on the PATH, and PNG and JPEG read by the
 * JDK. A WebP file's size is read from its header.
 */
class CwebpCodec : PictureCodec {
    override fun size(file: File): Size =
        if (file.extension.equals("webp", ignoreCase = true)) webpSize(file) else read(file).let { Size(it.width, it.height) }

    override fun read(file: File): BufferedImage {
        if (!file.extension.equals("webp", ignoreCase = true)) return checkNotNull(ImageIO.read(file)) { "Not a picture: $file" }
        val png = File.createTempFile("picture", ".png")
        try {
            run("dwebp", "-quiet", file.path, "-o", png.path)
            return checkNotNull(ImageIO.read(png)) { "dwebp wrote no picture for $file" }
        } finally {
            png.delete()
        }
    }

    override fun write(image: BufferedImage, highQuality: Boolean, target: File) {
        val png = File.createTempFile("picture", ".png")
        try {
            ImageIO.write(image, "png", png)
            val quality = if (highQuality) listOf("-q", "95", "-sharp_yuv") else listOf("-q", "85")
            run("cwebp", "-quiet", *quality.toTypedArray(), png.path, "-o", target.path)
        } finally {
            png.delete()
        }
    }

    private fun run(vararg command: String) {
        val process = try {
            ProcessBuilder(*command).redirectErrorStream(true).start()
        } catch (missing: java.io.IOException) {
            throw IllegalStateException("${command[0]} is not on the PATH: install libwebp (brew install webp, apt install webp)", missing)
        }
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "${command[0]} failed: $output" }
    }
}

// A WebP file's size from its header: a lossy (VP8), lossless (VP8L) or extended (VP8X) stream.
private fun webpSize(file: File): Size = RandomAccessFile(file, "r").use { input ->
    val header = ByteArray(30).also { input.readFully(it) }
    fun byte(at: Int) = header[at].toInt() and 0xFF
    fun little(at: Int, count: Int) = (0 until count).sumOf { byte(at + it) shl (8 * it) }
    check(String(header, 0, 4) == "RIFF" && String(header, 8, 4) == "WEBP") { "Not a WebP file: $file" }
    when (String(header, 12, 4)) {
        "VP8 " -> Size(little(26, 2) and 0x3FFF, little(28, 2) and 0x3FFF)
        "VP8L" -> little(21, 4).let { bits -> Size((bits and 0x3FFF) + 1, ((bits shr 14) and 0x3FFF) + 1) }
        "VP8X" -> Size(little(24, 3) + 1, little(27, 3) + 1)
        else -> throw IllegalStateException("A WebP stream not read here: $file")
    }
}
