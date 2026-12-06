package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** What the story does when [encounter] ends each way. Null where it does nothing of its own. */
class EncounterOutcomes<out E : SystemEffect>(
    val encounter: Encounter.Id,
    val onVictory: Effects<E>?,
    val onDefeat: Effects<E>?,
    val onFlee: Effects<E>?,
)
