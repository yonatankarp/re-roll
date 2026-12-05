package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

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
