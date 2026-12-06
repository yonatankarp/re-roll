package com.yonatankarp.reroll.dnd.action

/** Something a creature knows how to do, and how it is named among the creature's actions. */
class KnownAction internal constructor(val id: Id, val attack: Attack) {
    /** Which of a creature's actions it is. */
    sealed interface Id {
        /** The stat block's own action, by its place among the printed ones, the first being 0. */
        data class Printed(val index: Int) : Id {
            init {
                require(index >= 0) { "A printed action's place is 0 or more, not $index" }
            }
        }
    }
}
