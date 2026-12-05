package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** The slug of a scene, which can't be mistaken for the slug of anything else. */
@JvmInline
value class SceneId(private val slug: Slug) {
    override fun toString(): String = slug.toString()
}
