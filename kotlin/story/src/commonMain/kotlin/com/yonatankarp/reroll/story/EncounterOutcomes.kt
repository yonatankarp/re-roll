package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

/** What the story does when [encounter] ends each way. Null where it does nothing of its own. */
class EncounterOutcomes(
    val encounter: EncounterId,
    val onVictory: Effects?,
    val onDefeat: Effects?,
    val onFlee: Effects?,
)
