package com.yonatankarp.reroll.story.scene

import kotlin.jvm.JvmInline

/**
 * [truth] is what the secret is, as its author wrote it, and [spoilerTerms] are the words that would give it away,
 * in the order written. No rule reads either: they are for what the player is shown and told.
 */
class Secret(val id: Id, clues: List<Clue>, val truth: String, spoilerTerms: List<String> = emptyList()) {
    val clues: List<Clue> = clues.toList()
    val spoilerTerms: List<String> = spoilerTerms.toList()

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
