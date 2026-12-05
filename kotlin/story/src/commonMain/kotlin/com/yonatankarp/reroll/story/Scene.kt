package com.yonatankarp.reroll.story

class Scene(val id: SceneId, choices: List<Choice>) {
    val choices: List<Choice> = choices.toList()

    init {
        val ids = this.choices.mapNotNull { it.id }
        require(ids.toSet().size == ids.size) { "Scene $id has two choices with one id" }
    }
}
