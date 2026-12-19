package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** One effect as a story file writes it: one of the story's own, or the rule system's, by name, its args unread. */
internal sealed interface EffectDraft {
    class Story(val effect: StoryEffect<Nothing>) : EffectDraft

    class System(val name: String, val args: Yaml) : EffectDraft

    companion object {
        private val KINDS: Map<String, Fields.() -> Got<EffectDraft>> = linkedMapOf(
            "setFlag" to {
                val flag = required("flag", Read.slug)
                val value = defaulted("value", true, Read.truth)
                done { Story(StoryEffect.SetFlag(FlagId(flag.read), value.read)) }
            },
            "goto" to {
                val scene = required("scene", Read.slug)
                done { Story(StoryEffect.Goto(Scene.Id(scene.read))) }
            },
            "advanceClock" to {
                val clock = required("clock", Read.slug)
                val by = defaulted("by", 1, Read.whole(least = 1))
                done { Story(StoryEffect.AdvanceClock(Clock.Id(clock.read), by.read)) }
            },
            "adjustAttitude" to {
                val npc = required("npc", Read.slug)
                val by = required("by", Read.whole())
                done { Story(StoryEffect.AdjustAttitude(Npc.Id(npc.read), by.read)) }
            },
            "adjustResource" to {
                val resource = required("resource", Read.slug)
                val by = required("by", Read.whole())
                done { Story(StoryEffect.AdjustResource(ResourceId(resource.read), by.read)) }
            },
            "startEncounter" to {
                val encounter = required("encounter", Read.slug)
                done { Story(StoryEffect.StartEncounter(Encounter.Id(encounter.read.toString()))) }
            },
            "reveal" to {
                val secret = required("secret", Read.slug)
                done { Story(StoryEffect.Reveal(Secret.Id(secret.read))) }
            },
            "system" to {
                val name = required("effect", Read.text())
                val args = required("args", Read.anything)
                done { System(name.read, args.read) }
            },
        )

        /** What happens, one effect or more. */
        val effects: Reads<List<EffectDraft>> = Read.list(least = 1, item = Read.ofKind(KINDS))
    }
}
