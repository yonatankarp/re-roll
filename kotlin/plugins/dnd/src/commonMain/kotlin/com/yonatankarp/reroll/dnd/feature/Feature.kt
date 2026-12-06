package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class's, species' or feat's feature, as far as the rules read it: what it does all the time. A character has a
 * feature once, however many times it is granted.
 */
class Feature(val id: Id, passives: List<Passive>) {
    val passives: List<Passive> = passives.toList()

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}
