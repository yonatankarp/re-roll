package com.yonatankarp.reroll.story

/** What must be true of the story for a choice, a beat or a text to be on offer. */
sealed interface Condition {
    /** A condition that asks one thing. Only these go inside [AllOf] and [AnyOf]. */
    sealed interface Leaf : Condition

    class Clock(val clock: ClockId) : Leaf

    class Resource(val resource: ResourceId) : Leaf

    class Attitude(val npc: NpcId) : Leaf

    class Visited(val scene: SceneId, val atLeast: Int) : Leaf {
        init {
            require(atLeast >= 1) { "Visited at least $atLeast times is always true" }
        }
    }

    class AllOf(leaves: List<Leaf>) : Condition {
        val leaves: List<Leaf> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on all of nothing says nothing" }
        }
    }

    class AnyOf(leaves: List<Leaf>) : Condition {
        val leaves: List<Leaf> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on any of nothing never holds" }
        }
    }
}
