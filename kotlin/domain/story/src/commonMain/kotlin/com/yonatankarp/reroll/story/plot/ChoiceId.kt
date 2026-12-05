package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** A choice's own id, so a save waiting inside the choice still finds it after choices are added or moved. */
@JvmInline
value class ChoiceId private constructor(private val slug: Slug) {
    override fun toString(): String = slug.toString()

    companion object {
        // A choice without an id is known by its place, so a number would read as one.
        fun parse(text: String): ChoiceId? =
            if (text.all { it in '0'..'9' }) null else Slug.parse(text)?.let(::ChoiceId)
    }
}
