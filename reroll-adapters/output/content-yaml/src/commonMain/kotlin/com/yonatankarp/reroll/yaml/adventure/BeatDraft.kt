package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Scene

/** A beat as a story file writes it. */
internal class BeatDraft(val id: Beat.Id, val scene: Scene.Id, val condition: ConditionDraft?, val weight: Int) {
    companion object {
        val beat: Reads<BeatDraft> = Read.map {
            val id = required("id", Read.slug)
            val scene = required("scene", Read.slug)
            val condition = optional("when", ConditionDraft.condition)
            val weight = defaulted("weight", 1, Read.whole(positive = true))
            done { BeatDraft(Beat.Id(id.read), Scene.Id(scene.read), condition.read, weight.read) }
        }
    }
}
