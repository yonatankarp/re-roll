package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * An encounter of the adventure's, as the rule system's own class of one, and what the story does when it ends
 * each way. Null where the story does nothing of its own.
 */
class EncounterOutcomes<out E : SystemEffect, out N : Encounter>(
    val encounter: N,
    val onVictory: Effects<E>?,
    val onDefeat: Effects<E>?,
    val onFlee: Effects<E>?,
)
