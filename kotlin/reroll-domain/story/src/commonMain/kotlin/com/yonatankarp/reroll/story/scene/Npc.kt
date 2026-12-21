package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * [attitude] is where the NPC's attitude to the party starts. [statsId] names the rule system's content that says
 * what the NPC can do, for one that has any. No rule reads [name], [pronouns] or [motive]: they are for what the
 * player is shown and told.
 */
class Npc(
    val id: Id,
    val attitude: Int,
    knows: List<Secret.Id>,
    val statsId: ContentId?,
    val name: String,
    val pronouns: String,
    val motive: String,
) {
    val knows: List<Secret.Id> = knows.toList()

    /** The slug of an NPC, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
