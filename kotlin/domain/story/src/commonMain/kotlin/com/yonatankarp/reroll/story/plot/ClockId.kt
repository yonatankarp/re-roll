package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** The slug of a clock, which can't be mistaken for the slug of anything else. */
@JvmInline
value class ClockId(private val slug: Slug) {
    override fun toString(): String = slug.toString()
}
