package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant

/** The part of an adventure that names something, as closely as the adventure can say. */
sealed interface ReferenceOrigin {
    /** One of the clock's thresholds. */
    data class InClock(val clock: Clock.Id) : ReferenceOrigin

    /** One of the variant's options. */
    data class InVariant(val variant: Variant.Id) : ReferenceOrigin

    /** What the story does when the encounter ends. */
    data class AfterEncounter(val encounter: Encounter.Id) : ReferenceOrigin

    data class KnownBy(val npc: Npc.Id) : ReferenceOrigin

    data class ClueOf(val secret: Secret.Id) : ReferenceOrigin

    /** The beat's scene or its condition. */
    data class InBeat(val beat: Beat.Id) : ReferenceOrigin

    /** One of the scene's other texts or its choices. */
    data class InScene(val scene: Scene.Id) : ReferenceOrigin

    data object StartScene : ReferenceOrigin

    /** A pin of the adventure's map. */
    data object OnMap : ReferenceOrigin
}
