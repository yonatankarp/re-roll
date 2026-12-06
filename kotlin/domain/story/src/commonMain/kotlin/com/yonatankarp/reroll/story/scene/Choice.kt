package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.Outcomes
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import kotlin.jvm.JvmInline

/** Something the player may do in a scene, on offer while its [condition] holds. */
sealed interface Choice<out E : SystemEffect, out P : SystemPredicate> {
    val id: Id?

    /** What the player reads it as. */
    val label: String
    val condition: Condition<P>?

    /** Each thing that may come of choosing it: the one of a direct choice, or one for each result of a check. */
    val branches: List<Effects<E>>

    /** Choosing it makes its effects happen. */
    class Direct<out E : SystemEffect, out P : SystemPredicate>(
        override val id: Id?,
        override val label: String,
        override val condition: Condition<P>?,
        internal val effects: Effects<E>,
    ) : Choice<E, P> {
        override val branches: List<Effects<E>> = listOf(effects)

        init {
            require(label.isNotBlank()) { "A choice needs a label" }
        }
    }

    /** Choosing it has the system resolve a check, and what happens is the result named for how that came out. */
    class Check<out E : SystemEffect, out P : SystemPredicate>(
        override val id: Id?,
        override val label: String,
        override val condition: Condition<P>?,
        results: Map<Outcomes.Name, Effects<E>>,
    ) : Choice<E, P> {
        private val results: Map<Outcomes.Name, Effects<E>> = results.toMap()
        override val branches: List<Effects<E>> = this.results.values.toList()

        /** What the results are called, in the order written. */
        internal val resultNames: Set<Outcomes.Name> get() = results.keys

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
