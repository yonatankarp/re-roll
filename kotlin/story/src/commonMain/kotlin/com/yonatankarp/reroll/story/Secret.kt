package com.yonatankarp.reroll.story

/** [clueScenes] holds the scene of each clue, so a scene with two clues is there twice. */
class Secret(val id: SecretId, clueScenes: List<SceneId>) {
    val clueScenes: List<SceneId> = clueScenes.toList()

    init {
        // One clue is a bottleneck: miss it and the secret is lost.
        require(this.clueScenes.size >= 2) { "Secret $id needs at least two clues" }
    }
}
