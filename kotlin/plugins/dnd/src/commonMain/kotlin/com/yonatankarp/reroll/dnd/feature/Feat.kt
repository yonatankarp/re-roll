package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A feat a character takes, named by its [id], the feature it grants, if any, and the [choices] it asks when taken as
 * a character is made, as Skilled's three skills.
 */
class Feat(val id: Id, val grant: Feature?, choices: List<OriginChoice> = emptyList()) {
    val choices: List<OriginChoice> = choices.toList()

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}
