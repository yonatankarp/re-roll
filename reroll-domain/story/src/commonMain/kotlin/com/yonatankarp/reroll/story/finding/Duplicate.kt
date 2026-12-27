package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.encounter.Encounter.Id as EncounterId
import com.yonatankarp.reroll.story.scene.Beat.Id as BeatId
import com.yonatankarp.reroll.story.scene.Clock.Id as ClockId
import com.yonatankarp.reroll.story.scene.Faction.Id as FactionId
import com.yonatankarp.reroll.story.scene.Npc.Id as NpcId
import com.yonatankarp.reroll.story.scene.Scene.Id as SceneId
import com.yonatankarp.reroll.story.scene.Secret.Id as SecretId
import com.yonatankarp.reroll.story.scene.Variant.Id as VariantId

/** A thing with the id an earlier thing of its kind already has. Found once for each one after the first. */
sealed interface Duplicate : Finding {
    data class Scene(val id: SceneId) : Duplicate

    data class Npc(val id: NpcId) : Duplicate

    /** Clocks share one set of ids, whichever faction each belongs to. */
    data class Clock(val id: ClockId) : Duplicate

    data class Faction(val id: FactionId) : Duplicate

    data class Secret(val id: SecretId) : Duplicate

    data class Encounter(val id: EncounterId) : Duplicate

    data class Variant(val id: VariantId) : Duplicate

    data class Beat(val id: BeatId) : Duplicate
}
