package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping

// The keys of an encounter that are the story's; the rest are the rule system's.
private val OUTCOMES = listOf("onVictory", "onDefeat", "onFlee")

/**
 * An encounter as the rule system read it, and what the story does when it ends each way, as written; [notPlayed]
 * holds each piece of it the system does not play yet, at its place in the file.
 */
internal class EncounterDraft<out N : Encounter>(
    val encounter: N,
    val onVictory: List<EffectDraft>?,
    val onDefeat: List<EffectDraft>?,
    val onFlee: List<EffectDraft>?,
    val notPlayed: List<NotPlayedYet>,
) {
    companion object {
        /**
         * The encounter at [at]: the story's keys first, and only when they read well the rest, handed to the
         * rule system's [encounter].
         */
        fun <N : Encounter> read(
            value: Yaml,
            at: String,
            encounter: (Yaml.Mapping) -> Decoded<N>,
        ): Got<EncounterDraft<N>> {
            val map = value.mapping() ?: return flawed(at, Problem.WrongShape(Shape.Map, value.shape))
            val outcomes = OUTCOMES.map { key ->
                map[key]?.let { EffectDraft.effects(it, placeOf(at, key)) } ?: Got.Value(null)
            }
            val flaws = outcomes.flatMap { it.flaws }
            if (flaws.isNotEmpty()) return Got.Flawed(flaws)
            val (onVictory, onDefeat, onFlee) = outcomes.map { it.read }
            return when (val read = encounter(Yaml.Mapping(map.entries.filter { it.first !in OUTCOMES }))) {
                is Decoded.Refused -> Got.Flawed(read.flaws.map { Flaw(placeOf(at, it.at), it.problem) })
                is Decoded.Read ->
                    Got.Value(EncounterDraft(read.value, onVictory, onDefeat, onFlee, read.notPlayed.map { it.within(at) }))
            }
        }
    }
}
