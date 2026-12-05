package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** What the story does when [encounter] ends each way. Null where it does nothing of its own. */
class EncounterOutcomes<out E : SystemEffect>(
    val encounter: EncounterId,
    val onVictory: Effects<E>?,
    val onDefeat: Effects<E>?,
    val onFlee: Effects<E>?,
)
