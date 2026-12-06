package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A ready-made character the player can choose: what it is called in the choice, as "Human Fighter", its build, and
 * the [equipment] it starts with, in order.
 */
class Pregen(val id: Id, val name: String, val build: CharacterBuild, equipment: List<ContentId>) {
    val equipment: List<ContentId> = equipment.toList()

    init {
        require(name.isNotBlank()) { "Pregen $id needs a name" }
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}
