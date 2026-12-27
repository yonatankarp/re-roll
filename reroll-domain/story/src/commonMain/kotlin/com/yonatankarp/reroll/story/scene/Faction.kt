package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemEffect
import kotlin.jvm.JvmInline

/** A side in the story, what it is called, what it is after, and the clocks that count its plans down. */
class Faction<out E : SystemEffect>(val id: Id, clocks: List<Clock<E>>, val name: String, val goal: String) {
    val clocks: List<Clock<E>> = clocks.toList()

    /** The slug of a faction, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
