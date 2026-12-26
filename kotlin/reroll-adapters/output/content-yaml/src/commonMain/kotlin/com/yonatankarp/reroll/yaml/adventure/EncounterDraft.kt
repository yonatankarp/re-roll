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
private const val LIBRARY = "library"


/**
 * An encounter as the rule system read it, and what the story does when it ends each way, as written; [notPlayed]
 * holds each piece of it the system does not play yet, at its place in the file; and the library headings it names for
 * the DM ([library]), the story's too, as written.
 */
internal class EncounterDraft<out N : Encounter>(
    val encounter: N,
    val onVictory: List<EffectDraft>?,
    val onDefeat: List<EffectDraft>?,
    val onFlee: List<EffectDraft>?,
    val notPlayed: List<NotPlayedYet>,
    val library: List<String> = emptyList(),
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
            val library = map[LIBRARY]?.let { Read.library(it, placeOf(at, LIBRARY)) } ?: Got.Value(emptyList())
            val flaws = outcomes.flatMap { it.flaws } + library.flaws
            if (flaws.isNotEmpty()) return Got.Flawed(flaws)
            val (onVictory, onDefeat, onFlee) = outcomes.map { it.read }
            return when (val read = encounter(Yaml.Mapping(map.entries.filter { it.first !in OUTCOMES && it.first != LIBRARY }))) {
                is Decoded.Refused -> Got.Flawed(read.flaws.map { Flaw(placeOf(at, it.at), it.problem) })
                is Decoded.Read ->
                    Got.Value(EncounterDraft(read.value, onVictory, onDefeat, onFlee, read.notPlayed.map { it.within(at) }, library.read))
            }
        }
    }
}
