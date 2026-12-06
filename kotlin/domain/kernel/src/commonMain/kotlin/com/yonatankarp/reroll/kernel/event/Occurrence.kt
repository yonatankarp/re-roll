package com.yonatankarp.reroll.kernel.event

/**
 * One thing a rule system's handler says happened: an event every system shares, or one of the system's own. A
 * result lists both kinds in the order they happened, and only the system's own are folded into its state.
 */
sealed interface Occurrence<out V : SystemEvent> : GameEvent {
    data class Told(val event: NarrativeEvent) : Occurrence<Nothing>

    data class Own<out V : SystemEvent>(val event: V) : Occurrence<V>
}
