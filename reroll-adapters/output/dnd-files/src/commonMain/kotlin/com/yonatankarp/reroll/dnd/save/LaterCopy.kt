package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.save.record.Fields

/**
 * The copy of a charged item a record names, counted from 0: written only past the first, so none written is the
 * first and one written as the first, or fewer, is refused.
 */
internal fun Fields.laterCopy(): Int = wholeOrNull("copy")?.also { require(it >= 1) { "A copy is written only past the first, not $it" } } ?: 0
