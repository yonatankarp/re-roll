package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Options of the decision waited on, gathered under a [title], none for a plain list such as a story's choices, in
 * the order they are drawn. The [choices] are kept as they are now whatever becomes of the list given.
 */
@ConsistentCopyVisibility
data class ChoiceGroup private constructor(val title: String?, val choices: List<Choice>) {
    /** The option [option] as the player reads it: its [label], and its small print, such as a price, when it has some. */
    data class Choice(val option: Option.Id, val label: String, val detail: String?)

    companion object {
        operator fun invoke(title: String?, choices: List<Choice>): ChoiceGroup = ChoiceGroup(title, choices.toList())
    }
}
