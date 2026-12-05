package com.yonatankarp.reroll.story

/** What must be true of the story for a choice, a beat or a text to be on offer. */
sealed interface Condition {
    fun holds(story: StoryState): Boolean

    /** A condition that asks one thing. Only these go inside [AllOf] and [AnyOf]. */
    sealed interface Leaf : Condition

    /** A flag nothing has set is down. */
    class Flag(private val flag: FlagId, private val expected: Boolean) : Leaf {
        override fun holds(story: StoryState): Boolean = story.flag(flag) == expected
    }

    class Clock(val clock: ClockId, private val bounds: Bounds) : Leaf {
        override fun holds(story: StoryState): Boolean = bounds.allows(story.clock(clock))
    }

    class Resource(val resource: ResourceId, private val bounds: Bounds) : Leaf {
        override fun holds(story: StoryState): Boolean = bounds.allows(story.resource(resource))
    }

    class Attitude(val npc: NpcId, private val bounds: Bounds) : Leaf {
        override fun holds(story: StoryState): Boolean = bounds.allows(story.attitude(npc))
    }

    class Visited(val scene: SceneId, private val atLeast: Int) : Leaf {
        init {
            require(atLeast >= 1) { "Visited at least $atLeast times is always true" }
        }

        override fun holds(story: StoryState): Boolean = story.visits(scene) >= atLeast
    }

    class AllOf(leaves: List<Leaf>) : Condition {
        val leaves: List<Leaf> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on all of nothing says nothing" }
        }

        override fun holds(story: StoryState): Boolean = leaves.all { it.holds(story) }
    }

    class AnyOf(leaves: List<Leaf>) : Condition {
        val leaves: List<Leaf> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on any of nothing never holds" }
        }

        override fun holds(story: StoryState): Boolean = leaves.any { it.holds(story) }
    }
}

/** Each of the adventure's things the condition asks about, in order. No condition asks about nothing. */
internal fun namedBy(condition: Condition?): List<Reference> = when (condition) {
    null -> emptyList()
    is Condition.AllOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.AnyOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.Leaf -> listOfNotNull(namedByLeaf(condition))
}

private fun namedByLeaf(leaf: Condition.Leaf): Reference? = when (leaf) {
    // An adventure never declares its flags: one exists by being set or asked about.
    is Condition.Flag -> null
    is Condition.Clock -> Reference.Clock(leaf.clock)
    is Condition.Resource -> Reference.Resource(leaf.resource)
    is Condition.Attitude -> Reference.Npc(leaf.npc)
    is Condition.Visited -> Reference.Scene(leaf.scene)
}
