package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Faction

/** A faction as a story file writes it: its id and its clocks. Its name and goal are for the screen. */
internal class FactionDraft(val id: Faction.Id, val clocks: List<ClockDraft>) {
    /** A clock, and what each of its thresholds sets off, by the value it is reached at. */
    class ClockDraft(val id: Clock.Id, val max: Int, val thresholds: List<Pair<Int, List<EffectDraft>>>)

    companion object {
        private val threshold: Reads<Pair<Int, List<EffectDraft>>> = Read.map {
            val value = required("value", Read.whole(least = 1))
            val effects = required("effects", EffectDraft.effects)
            done { value.read to effects.read }
        }

        private val clock: Reads<ClockDraft> = Read.map {
            val id = required("id", Read.slug)
            required("label", Read.text(least = 1))
            val max = required("max", Read.whole(least = 1))
            val thresholds = defaulted("at", emptyList(), Read.list(item = threshold))
            done { ClockDraft(Clock.Id(id.read), max.read, thresholds.read) }
        }

        val faction: Reads<FactionDraft> = Read.map {
            val id = required("id", Read.slug)
            required("name", Read.text(least = 1))
            required("goal", Read.text(least = 1))
            val clocks = defaulted("clocks", emptyList(), Read.list(item = clock))
            done { FactionDraft(Faction.Id(id.read), clocks.read) }
        }
    }
}
