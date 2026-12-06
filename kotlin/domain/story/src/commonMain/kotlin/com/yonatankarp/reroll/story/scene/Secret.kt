package com.yonatankarp.reroll.story.scene

import kotlin.jvm.JvmInline

class Secret(val id: Id, clues: List<Clue>) {
    val clues: List<Clue> = clues.toList()

    init {
        // One clue is a bottleneck: miss it and the secret is lost.
        require(this.clues.size >= 2) { "Secret $id needs at least two clues" }
    }

    /** The clue a party in [scene] finds: the first that lies there, or the secret's first when none does. */
    fun clueIn(scene: Scene.Id?): Clue = clues.find { it.scene == scene } ?: clues.first()

    /** The slug of a secret, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }
}
