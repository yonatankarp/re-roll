package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.story.plot.ClockId
import com.yonatankarp.reroll.story.plot.NpcId
import com.yonatankarp.reroll.story.plot.ResourceId
import com.yonatankarp.reroll.story.plot.SceneId
import com.yonatankarp.reroll.story.plot.SecretId

/** A thing of the adventure's own that some part of it names. */
sealed interface Reference {
    data class Scene(val id: SceneId) : Reference

    data class Clock(val id: ClockId) : Reference

    data class Npc(val id: NpcId) : Reference

    data class Resource(val id: ResourceId) : Reference

    data class Encounter(val id: EncounterId) : Reference

    data class Secret(val id: SecretId) : Reference
}
