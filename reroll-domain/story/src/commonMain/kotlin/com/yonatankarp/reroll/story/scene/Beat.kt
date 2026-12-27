package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemPredicate
import kotlin.jvm.JvmInline

/** A scene the story may cut to on its own while [condition] holds. */
class Beat<out P : SystemPredicate>(val id: Id, val scene: Scene.Id, val condition: Condition<P>?, val weight: Int) {
    init {
        require(weight >= 1) { "A beat needs a weight of 1 or more, not $weight" }
    }

    /** The slug of a beat, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
