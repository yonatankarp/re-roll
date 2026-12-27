package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndState

/**
 * Whether [frame] can have been stacked where the run stands: an attack roll or a burst aims at a creature in the run,
 * and one naming nobody here cannot have been made. Every other frame stands.
 */
internal fun DndState.stands(frame: DndFrame): Boolean {
    val aimedAt = (frame as? DndFrame.AttackRoll)?.target ?: (frame as? DndFrame.Burst)?.target ?: return true
    return aimedAt in actors
}
