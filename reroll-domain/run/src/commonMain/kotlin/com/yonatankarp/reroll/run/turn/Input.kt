package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** What a player puts into a run: its start, then each answer in turn. Two inputs that say the same are equal. */
sealed interface Input {
    /** The run begins with the options [settings] chose for the rule system's settings. */
    @ConsistentCopyVisibility
    data class Start private constructor(val settings: Map<SystemSetting.Id, Option.Id>) : Input {
        companion object {
            /** The start, with [settings] kept as they are now whatever becomes of the map given. */
            operator fun invoke(settings: Map<SystemSetting.Id, Option.Id>): Start = Start(settings.toMap())
        }
    }

    /** The decision whose id is [decision] answered with [option]. */
    data class Answer(val decision: String, val option: Option.Id) : Input {
        init {
            require(decision.isNotBlank()) { "An answer needs the id of the decision it answers" }
        }
    }
}
