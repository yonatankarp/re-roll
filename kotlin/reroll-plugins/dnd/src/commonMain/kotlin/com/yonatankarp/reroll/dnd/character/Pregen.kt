package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A ready-made character the player can choose: what it is called in the choice, as "Human Fighter", its build, and
 * the [equipment] it starts with, in order. Its [id] names it: the rulebook holds one pregen for each id, so two with
 * the same id are the same pregen.
 */
class Pregen(val id: Id, val name: String, val build: CharacterBuild, equipment: List<ContentId>) {
    val equipment: List<ContentId> = equipment.toList()

    init {
        require(name.isNotBlank()) { "Pregen $id needs a name" }
    }

    override fun equals(other: Any?): Boolean = other is Pregen && other.id == id

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "Pregen($id)"

    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        override fun toString(): String = id.toString()
    }
}
