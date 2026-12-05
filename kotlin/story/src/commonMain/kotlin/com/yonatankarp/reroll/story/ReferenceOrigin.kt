package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

/** The part of an adventure that names something, as closely as the adventure can say. */
sealed interface ReferenceOrigin {
    /** One of the clock's thresholds. */
    data class InClock(val clock: ClockId) : ReferenceOrigin

    data object InVariant : ReferenceOrigin

    /** What the story does when the encounter ends. */
    data class AfterEncounter(val encounter: EncounterId) : ReferenceOrigin

    data class KnownBy(val npc: NpcId) : ReferenceOrigin

    data class ClueOf(val secret: SecretId) : ReferenceOrigin

    data object InBeat : ReferenceOrigin

    /** One of the scene's choices. */
    data class InScene(val scene: SceneId) : ReferenceOrigin

    data object StartScene : ReferenceOrigin
}
