package com.yonatankarp.reroll.story.scene

import kotlin.jvm.JvmInline

/** An adventure's own name for one of its things: lowercase words with dashes. */
@JvmInline
value class Slug private constructor(private val value: String) {
    override fun toString(): String = value

    companion object {
        private val PATTERN = Regex("[a-z0-9][a-z0-9-]*")

        fun parse(text: String): Slug? = if (PATTERN.matches(text)) Slug(text) else null
    }
}
