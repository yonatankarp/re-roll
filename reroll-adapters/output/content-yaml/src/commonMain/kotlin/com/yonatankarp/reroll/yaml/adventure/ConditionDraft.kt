package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** A condition as a story file writes it: one thing asked, or all or any of several. */
internal sealed interface ConditionDraft {
    class One(val leaf: Leaf) : ConditionDraft

    class AllOf(val leaves: List<Leaf>) : ConditionDraft

    class AnyOf(val leaves: List<Leaf>) : ConditionDraft

    /** One thing asked: of the story, or of the rule system, by name, its args unread. */
    sealed interface Leaf {
        class Story(val leaf: Condition.Leaf<Nothing>) : Leaf

        class System(val name: String, val args: Yaml) : Leaf
    }

    companion object {
        private val KINDS: Map<String, Fields.() -> Got<Leaf>> = linkedMapOf(
            "flag" to {
                val flag = required("flag", Read.slug)
                val expected = defaulted("is", true, Read.truth)
                done { Leaf.Story(Condition.Flag(FlagId(flag.read), expected.read)) }
            },
            "clock" to {
                val clock = required("clock", Read.slug)
                bounded { Condition.Clock(Clock.Id(clock.read), it) }
            },
            "resource" to {
                val resource = required("resource", Read.slug)
                bounded { Condition.Resource(ResourceId(resource.read), it) }
            },
            "visited" to {
                val scene = required("scene", Read.slug)
                val atLeast = defaulted("atLeast", 1, Read.whole(least = 1))
                done { Leaf.Story(Condition.Visited(Scene.Id(scene.read), atLeast.read)) }
            },
            "attitude" to {
                val npc = required("npc", Read.slug)
                bounded { Condition.Attitude(Npc.Id(npc.read), it) }
            },
            "system" to {
                val name = required("predicate", Read.text())
                val args = required("args", Read.anything)
                done { Leaf.System(name.read, args.read) }
            },
        )

        private val leaf: Reads<Leaf> = Read.ofKind(KINDS)

        /** What must hold: one thing asked, `all` of a list of them, or `any`. */
        val condition: Reads<ConditionDraft> = Read.either(
            { value, at -> leaf(value, at).map(::One) },
            Read.map {
                val all = required("all", Read.list(least = 1, item = leaf))
                done { AllOf(all.read) }
            },
            Read.map {
                val any = required("any", Read.list(least = 1, item = leaf))
                done { AnyOf(any.read) }
            },
        )

        // A number asked about with a least, a most, or both, and never neither.
        private fun Fields.bounded(leaf: (Bounds) -> Condition.Leaf<Nothing>): Got<Leaf> {
            val least = optional("atLeast", Read.whole())
            val most = optional("atMost", Read.whole())
            val rule = { Problem.NeedsBound.takeUnless { written("atLeast") != null || written("atMost") != null } }
            return done(rule) { Leaf.Story(leaf(boundsOf(least.read, most.read))) }
        }

        private fun boundsOf(least: Int?, most: Int?): Bounds = when {
            least != null && most != null -> Bounds.Between(least, most)
            least != null -> Bounds.AtLeast(least)
            most != null -> Bounds.AtMost(most)
            else -> error("A number is asked about with a bound")
        }
    }
}
