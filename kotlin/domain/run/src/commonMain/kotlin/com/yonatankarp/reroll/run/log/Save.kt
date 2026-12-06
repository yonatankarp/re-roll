package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.Seed

/**
 * A run kept to be taken up again: whose run it is, and its [log]. The log holds what happened, not only what the
 * player put in, so a run taken up from it never rolls again, and a change to the rules cannot change what already
 * happened in it. Two that say the same are equal.
 */
@ConsistentCopyVisibility
data class Save<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>
private constructor(
    val header: Header,
    val log: List<LogEntry<S, F, R, E, V>>,
) {
    /** The rule [system] the run was played under, the [adventure] it is a run of, and the [seed] it was started from. */
    data class Header(val system: PluginId, val adventure: PluginId, val seed: Seed)

    companion object {
        /** The save, with [log] kept as it is now whatever becomes of the list given. */
        operator fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> invoke(
            header: Header,
            log: List<LogEntry<S, F, R, E, V>>,
        ): Save<S, F, R, E, V> = Save(header, log.toList())
    }
}
