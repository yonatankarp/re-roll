package com.yonatankarp.reroll.story.scene

import kotlin.jvm.JvmInline

/** [attitude] is where the NPC's attitude to the party starts. */
class Npc(val id: Id, val attitude: Int, knows: List<Secret.Id>) {
    val knows: List<Secret.Id> = knows.toList()

    /** The slug of an NPC, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
