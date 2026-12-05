package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.SystemPredicate

/**
 * What must be true for a choice, a beat or a text to be on offer. [P] is the rule system's own class of
 * predicate, so a story only ever asks its system what that system can answer. A story that asks it nothing has
 * `Nothing`.
 */
sealed interface Condition<out P : SystemPredicate> {
    fun holds(story: StoryState, rules: Rules<*, P>): Boolean

    /** A condition that asks one thing. Only these go inside [AllOf] and [AnyOf]. */
    sealed interface Leaf<out P : SystemPredicate> : Condition<P>

    /** A flag nothing has set is down. */
    class Flag(private val flag: FlagId, private val expected: Boolean) : Leaf<Nothing> {
        override fun holds(story: StoryState, rules: Rules<*, Nothing>): Boolean = story.flag(flag) == expected
    }

    class Clock(val clock: ClockId, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: StoryState, rules: Rules<*, Nothing>): Boolean = bounds.allows(story.clock(clock))
    }

    class Resource(val resource: ResourceId, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: StoryState, rules: Rules<*, Nothing>): Boolean =
            bounds.allows(story.resource(resource))
    }

    class Attitude(val npc: NpcId, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: StoryState, rules: Rules<*, Nothing>): Boolean = bounds.allows(story.attitude(npc))
    }

    class Visited(val scene: SceneId, private val atLeast: Int) : Leaf<Nothing> {
        init {
            require(atLeast >= 1) { "Visited at least $atLeast times is always true" }
        }

        override fun holds(story: StoryState, rules: Rules<*, Nothing>): Boolean = story.visits(scene) >= atLeast
    }

    /** Something only the rule system can tell. */
    class System<P : SystemPredicate>(private val predicate: P) : Leaf<P> {
        override fun holds(story: StoryState, rules: Rules<*, P>): Boolean = rules.holds(predicate)
    }

    class AllOf<out P : SystemPredicate>(leaves: List<Leaf<P>>) : Condition<P> {
        val leaves: List<Leaf<P>> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on all of nothing says nothing" }
        }

        override fun holds(story: StoryState, rules: Rules<*, P>): Boolean = leaves.all { it.holds(story, rules) }
    }

    class AnyOf<out P : SystemPredicate>(leaves: List<Leaf<P>>) : Condition<P> {
        val leaves: List<Leaf<P>> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on any of nothing never holds" }
        }

        override fun holds(story: StoryState, rules: Rules<*, P>): Boolean = leaves.any { it.holds(story, rules) }
    }
}

/** Each of the adventure's things the condition asks about, in order. No condition asks about nothing. */
internal fun namedBy(condition: Condition<*>?): List<Reference> = when (condition) {
    null -> emptyList()
    is Condition.AllOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.AnyOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.Leaf -> listOfNotNull(namedByLeaf(condition))
}

private fun namedByLeaf(leaf: Condition.Leaf<*>): Reference? = when (leaf) {
    // An adventure never declares its flags: one exists by being set or asked about.
    is Condition.Flag -> null
    is Condition.Clock -> Reference.Clock(leaf.clock)
    is Condition.Resource -> Reference.Resource(leaf.resource)
    is Condition.Attitude -> Reference.Npc(leaf.npc)
    is Condition.Visited -> Reference.Scene(leaf.scene)
    // What a system's predicate asks about is the system's, not the adventure's.
    is Condition.System -> null
}
