package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.check.Check as SystemCheck
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import kotlin.jvm.JvmInline

/** Something the player may do in a scene, on offer while its [condition] holds. */
sealed interface Choice<out E : SystemEffect, out P : SystemPredicate, out C : SystemCheck> {
    val id: Id?

    /** What the player reads it as. */
    val label: String
    val condition: Condition<P>?

    /** Each thing that may come of choosing it: the one of a direct choice, or one for each result of a check. */
    val branches: List<Effects<E>>

    /** Whether it is on offer where [story] stands. A choice with no condition always is. */
    fun isOpen(story: Story, rules: Rules<*, P, *, *, *>): Boolean = condition?.holds(story, rules) ?: true

    /** Choosing it makes its effects happen. */
    class Direct<out E : SystemEffect, out P : SystemPredicate>(
        override val id: Id?,
        override val label: String,
        override val condition: Condition<P>?,
        internal val effects: Effects<E>,
    ) : Choice<E, P, Nothing> {
        override val branches: List<Effects<E>> = listOf(effects)

        init {
            require(label.isNotBlank()) { "A choice needs a label" }
        }
    }

    /**
     * Choosing it has the system resolve [check], its own class of one, and what happens is the result named for
     * how that came out.
     */
    class Check<out E : SystemEffect, out P : SystemPredicate, out C : SystemCheck>(
        override val id: Id?,
        override val label: String,
        override val condition: Condition<P>?,
        internal val check: C,
        results: Map<Outcomes.Name, Effects<E>>,
    ) : Choice<E, P, C> {
        private val results: Map<Outcomes.Name, Effects<E>> = results.toMap()
        override val branches: List<Effects<E>> = this.results.values.toList()

        /** What the results are called, in the order written. */
        internal val resultNames: Set<Outcomes.Name> get() = results.keys

        /**
         * What happens when the check comes out as [outcome]: the result named for it, or for a group of the
         * system's [outcomes] it is in. In a built adventure exactly one result is.
         */
        internal fun result(outcome: Outcomes.Key, outcomes: Outcomes): Effects<E> = checkNotNull(
            results.entries.find { (name, _) -> outcome in outcomes.named(name).orEmpty() },
        ) { "No result covers the outcome \"$outcome\"" }.value

        init {
            require(label.isNotBlank()) { "A choice needs a label" }
        }
    }

    /** A choice's own id, so a save waiting inside the choice still finds it after choices are added or moved. */
    @JvmInline
    value class Id private constructor(private val slug: Slug) {
        override fun toString(): String = slug.toString()

        companion object {
            // A choice without an id is known by its place, so a number would read as one.
            fun parse(text: String): Id? =
                if (text.all { it in '0'..'9' }) null else Slug.parse(text)?.let(::Id)
        }
    }
}
