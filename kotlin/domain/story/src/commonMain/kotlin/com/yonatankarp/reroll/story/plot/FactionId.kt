package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** The slug of a faction, which can't be mistaken for the slug of anything else. */
@JvmInline
value class FactionId(private val slug: Slug)
