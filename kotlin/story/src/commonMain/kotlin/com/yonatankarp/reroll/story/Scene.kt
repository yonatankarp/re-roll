package com.yonatankarp.reroll.story

class Scene(val id: SceneId, choices: List<Choice>) {
    val choices: List<Choice> = choices.toList()

    init {
        val taken = mutableSetOf<ChoiceId>()
        for (choice in this.choices.mapNotNull { it.id }) {
            require(taken.add(choice)) { "Scene $id: duplicate choice id \"$choice\"" }
        }
    }
}
