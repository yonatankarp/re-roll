package com.yonatankarp.reroll.story.scene

import kotlin.jvm.JvmInline

/** The slug of a resource, which can't be mistaken for the slug of anything else. */
@JvmInline
value class ResourceId(private val slug: Slug) {
    override fun toString(): String = slug.toString()
}
