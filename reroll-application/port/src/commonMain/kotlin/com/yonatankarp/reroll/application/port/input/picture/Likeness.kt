package com.yonatankarp.reroll.application.port.input.picture

/**
 * What someone is shown by, on a token as a disc: a picture, by its [path], and the [face] in it to show, none where the
 * content names none, so the middle of the picture stands for them. Two people in one picture have each their own face.
 */
data class Likeness(val path: PicturePath, val face: Face? = null) {
    /**
     * Where a face is in a picture: the square round it, by its middle, [x] of the picture's width across and [y] of its
     * height down, each from 0 to 1, and its side, [size] of the picture's width, over 0 and no more than 1. The square
     * may reach past the picture's edge; whoever draws it moves it inside.
     */
    @ConsistentCopyVisibility
    data class Face private constructor(val x: Double, val y: Double, val size: Double) {
        companion object {
            fun parse(x: Double, y: Double, size: Double): Face? =
                Face(x, y, size).takeIf { x in 0.0..1.0 && y in 0.0..1.0 && size > 0 && size <= 1 }

            fun of(x: Double, y: Double, size: Double): Face =
                requireNotNull(parse(x, y, size)) { "Not a face in a picture: $size of its width at ($x, $y)" }
        }
    }
}
