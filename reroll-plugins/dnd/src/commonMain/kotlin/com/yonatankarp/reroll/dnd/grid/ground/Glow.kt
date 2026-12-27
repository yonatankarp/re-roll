package com.yonatankarp.reroll.dnd.grid.ground

/** What a spell's light or darkness gives off round where it sheds from, as far as it [reaches] in feet. */
sealed interface Glow {
    /** The feet round where it sheds from that it falls on. */
    val reaches: Int

    /** Bright Light [bright] feet round it, and Dim Light [dim] feet past that. */
    data class Shining(val bright: Int, val dim: Int) : Glow {
        init {
            require(bright >= 0 && dim >= 0 && bright + dim > 0) { "A light sheds some feet of light" }
        }

        override val reaches: Int get() = bright + dim
    }

    /** Magical Darkness [radius] feet round it, which Darkvision does not see through and no light lights. */
    data class Darkness(val radius: Int) : Glow {
        init {
            require(radius > 0) { "A darkness reaches some feet" }
        }

        override val reaches: Int get() = radius
    }
}
