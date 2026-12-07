package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/** A feat a character takes, named by its [id], and the feature it grants, if any. */
class Feat(val id: Id, val grant: Feature?) {
    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}
