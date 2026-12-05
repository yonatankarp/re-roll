package com.yonatankarp.reroll.story.plot

import kotlin.jvm.JvmInline

/** The slug of an NPC, which can't be mistaken for the slug of anything else. */
@JvmInline
value class NpcId(private val slug: Slug)
