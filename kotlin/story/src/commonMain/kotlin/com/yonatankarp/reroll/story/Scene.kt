package com.yonatankarp.reroll.story

class Scene(val id: SceneId, choices: List<Choice>) {
    val choices: List<Choice> = choices.toList()

    /** With nothing left to choose, the story is over. A choice that is closed, or goes nowhere, still is one. */
    val isEnding: Boolean get() = choices.isEmpty()

    init {
        val taken = mutableSetOf<ChoiceId>()
        for (choice in this.choices.mapNotNull { it.id }) {
            require(taken.add(choice)) { "Scene $id: duplicate choice id \"$choice\"" }
        }
    }
}
