package com.yonatankarp.reroll.story.plot

class Secret(val id: SecretId, clues: List<Clue>) {
    val clues: List<Clue> = clues.toList()

    init {
        // One clue is a bottleneck: miss it and the secret is lost.
        require(this.clues.size >= 2) { "Secret $id needs at least two clues" }
    }

    /** The clue a party in [scene] finds: the first that lies there, or the secret's first when none does. */
    fun clueIn(scene: SceneId?): Clue = clues.find { it.scene == scene } ?: clues.first()
}
