package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import kotlin.jvm.JvmInline

class Scene<out E : SystemEffect, out P : SystemPredicate>(val id: Id, choices: List<Choice<E, P>>) {
    val choices: List<Choice<E, P>> = choices.toList()

    /** With nothing left to choose, the story is over. A choice that is closed, or goes nowhere, still is one. */
    val isEnding: Boolean get() = choices.isEmpty()

    init {
        val taken = mutableSetOf<Choice.Id>()
        for (choice in this.choices.mapNotNull { it.id }) {
            require(taken.add(choice)) { "Scene $id: duplicate choice id \"$choice\"" }
        }
    }

    /** The slug of a scene, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
