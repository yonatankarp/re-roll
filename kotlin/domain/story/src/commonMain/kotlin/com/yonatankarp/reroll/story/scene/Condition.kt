package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.scene.Clock.Id as ClockId

/**
 * What must be true for a choice, a beat or a text to be on offer. [P] is the rule system's own class of
 * predicate, so a story only ever asks its system what that system can answer. A story that asks it nothing has
 * `Nothing`.
 */
sealed interface Condition<out P : SystemPredicate> {
    fun holds(story: Story, rules: Rules<*, P, *, *, *>): Boolean

    /** A condition that asks one thing. Only these go inside [AllOf] and [AnyOf]. */
    sealed interface Leaf<out P : SystemPredicate> : Condition<P>

    /** A flag nothing has set is down. */
    class Flag(private val flag: FlagId, private val expected: Boolean) : Leaf<Nothing> {
        override fun holds(story: Story, rules: Rules<*, Nothing, *, *, *>): Boolean = story.flag(flag) == expected
    }

    class Clock(val clock: ClockId, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: Story, rules: Rules<*, Nothing, *, *, *>): Boolean = bounds.allows(story.clock(clock))
    }

    class Resource(val resource: ResourceId, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: Story, rules: Rules<*, Nothing, *, *, *>): Boolean =
            bounds.allows(story.resource(resource))
    }

    class Attitude(val npc: Npc.Id, private val bounds: Bounds) : Leaf<Nothing> {
        override fun holds(story: Story, rules: Rules<*, Nothing, *, *, *>): Boolean = bounds.allows(story.attitude(npc))
    }

    class Visited(val scene: Scene.Id, private val atLeast: Int) : Leaf<Nothing> {
        init {
            require(atLeast >= 1) { "Visited at least $atLeast times is always true" }
        }

        override fun holds(story: Story, rules: Rules<*, Nothing, *, *, *>): Boolean = story.visits(scene) >= atLeast
    }

    /** Something only the rule system can tell. */
    class System<P : SystemPredicate>(private val predicate: P) : Leaf<P> {
        override fun holds(story: Story, rules: Rules<*, P, *, *, *>): Boolean = rules.holds(predicate)
    }

    class AllOf<out P : SystemPredicate>(leaves: List<Leaf<P>>) : Condition<P> {
        val leaves: List<Leaf<P>> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on all of nothing says nothing" }
        }

        override fun holds(story: Story, rules: Rules<*, P, *, *, *>): Boolean = leaves.all { it.holds(story, rules) }
    }

    class AnyOf<out P : SystemPredicate>(leaves: List<Leaf<P>>) : Condition<P> {
        val leaves: List<Leaf<P>> = leaves.toList()

        init {
            require(this.leaves.isNotEmpty()) { "A condition on any of nothing never holds" }
        }

        override fun holds(story: Story, rules: Rules<*, P, *, *, *>): Boolean = leaves.any { it.holds(story, rules) }
    }
}
