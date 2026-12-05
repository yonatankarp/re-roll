package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate

class Scene<out E : SystemEffect, out P : SystemPredicate>(val id: SceneId, choices: List<Choice<E, P>>) {
    val choices: List<Choice<E, P>> = choices.toList()

    /** With nothing left to choose, the story is over. A choice that is closed, or goes nowhere, still is one. */
    val isEnding: Boolean get() = choices.isEmpty()

    init {
        val taken = mutableSetOf<ChoiceId>()
        for (choice in this.choices.mapNotNull { it.id }) {
            require(taken.add(choice)) { "Scene $id: duplicate choice id \"$choice\"" }
        }
    }
}
