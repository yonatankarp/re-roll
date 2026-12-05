package com.yonatankarp.reroll.story

import kotlin.jvm.JvmInline

/** The slug of a variant, which can't be mistaken for the slug of anything else. */
@JvmInline
value class VariantId(private val slug: Slug)
