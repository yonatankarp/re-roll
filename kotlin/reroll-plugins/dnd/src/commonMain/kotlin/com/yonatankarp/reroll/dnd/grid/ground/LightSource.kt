package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.Square

/**
 * A light fixed on a map, as a brazier or a lamp: on [at], shedding Bright Light [bright] feet round it and Dim Light
 * [dim] feet past that.
 */
data class LightSource(val at: Square, val bright: Int, val dim: Int) {
    init {
        require(bright >= 0 && dim >= 0) { "A light sheds no feet of light or more" }
    }
}
