package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** The slug of a beat, which can't be mistaken for the slug of anything else. */
@JvmInline
value class BeatId(private val slug: Slug)
