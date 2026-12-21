package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Variant

/** A variant as a story file writes it: each option's weight and effects. An option's id names it for no one. */
internal class VariantDraft(val id: Variant.Id, val options: List<Pair<Int, List<EffectDraft>>>) {
    companion object {
        private val option: Reads<Pair<Int, List<EffectDraft>>> = Read.map {
            required("id", Read.slug)
            val weight = defaulted("weight", 1, Read.whole(positive = true))
            val effects = required("effects", EffectDraft.effects)
            done { weight.read to effects.read }
        }

        val variant: Reads<VariantDraft> = Read.map {
            val id = required("id", Read.slug)
            val options = required("options", Read.list(least = 2, item = option))
            done { VariantDraft(Variant.Id(id.read), options.read) }
        }
    }
}
