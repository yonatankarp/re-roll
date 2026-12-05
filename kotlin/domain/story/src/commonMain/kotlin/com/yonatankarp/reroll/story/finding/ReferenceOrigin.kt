package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.story.plot.BeatId
import com.yonatankarp.reroll.story.plot.ClockId
import com.yonatankarp.reroll.story.plot.NpcId
import com.yonatankarp.reroll.story.plot.SceneId
import com.yonatankarp.reroll.story.plot.SecretId
import com.yonatankarp.reroll.story.plot.VariantId

/** The part of an adventure that names something, as closely as the adventure can say. */
sealed interface ReferenceOrigin {
    /** One of the clock's thresholds. */
    data class InClock(val clock: ClockId) : ReferenceOrigin

    /** One of the variant's options. */
    data class InVariant(val variant: VariantId) : ReferenceOrigin

    /** What the story does when the encounter ends. */
    data class AfterEncounter(val encounter: EncounterId) : ReferenceOrigin

    data class KnownBy(val npc: NpcId) : ReferenceOrigin

    data class ClueOf(val secret: SecretId) : ReferenceOrigin

    /** The beat's scene or its condition. */
    data class InBeat(val beat: BeatId) : ReferenceOrigin

    /** One of the scene's choices. */
    data class InScene(val scene: SceneId) : ReferenceOrigin

    data object StartScene : ReferenceOrigin
}
