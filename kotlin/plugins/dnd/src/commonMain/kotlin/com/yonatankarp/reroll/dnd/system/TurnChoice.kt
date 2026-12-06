package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option

/** What a creature can do when its turn comes, and the option that picks it. */
enum class TurnChoice(val option: Option) {
    /** End the turn, doing nothing more. */
    Pass(Option(Option.Id("pass"), "End your turn")),

    /** Roll a Death Saving Throw, all a dying creature does on its turn. */
    DeathSave(Option(Option.Id("deathSave"), "Roll a death saving throw")),
}
