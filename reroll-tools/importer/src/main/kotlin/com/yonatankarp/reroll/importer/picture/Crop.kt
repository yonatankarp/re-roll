package com.yonatankarp.reroll.importer.picture

/** A rectangle of a picture, in its pixels: the corner at [x], [y] and its [width] and [height]. */
data class Crop(val x: Int, val y: Int, val width: Int, val height: Int) {
    /** This crop measured from [union]'s corner instead of the picture's, so squares land on the same pixels. */
    fun rebased(union: Crop): Crop = copy(x = x - union.x, y = y - union.y)

    companion object {
        /** The smallest rectangle holding every one of [crops]. */
        fun union(crops: List<Crop>): Crop {
            val x = crops.minOf { it.x }
            val y = crops.minOf { it.y }
            return Crop(x, y, crops.maxOf { it.x + it.width } - x, crops.maxOf { it.y + it.height } - y)
        }
    }
}
