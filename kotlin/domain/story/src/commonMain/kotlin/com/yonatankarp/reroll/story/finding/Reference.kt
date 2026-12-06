package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.encounter.Encounter.Id as EncounterId
import com.yonatankarp.reroll.story.scene.Clock.Id as ClockId
import com.yonatankarp.reroll.story.scene.Npc.Id as NpcId
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene.Id as SceneId
import com.yonatankarp.reroll.story.scene.Secret.Id as SecretId

/** A thing of the adventure's own that some part of it names. */
sealed interface Reference {
    data class Scene(val id: SceneId) : Reference

    data class Clock(val id: ClockId) : Reference

    data class Npc(val id: NpcId) : Reference

    data class Resource(val id: ResourceId) : Reference

    data class Encounter(val id: EncounterId) : Reference

    data class Secret(val id: SecretId) : Reference
}
