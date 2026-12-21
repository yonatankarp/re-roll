package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.yaml.adventure.StoryRead.Finding
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text

/**
 * What the story files of an adventure say: each part that reads well, as written, and everything found wrong
 * reading them, file by file and item by item. [info] is null when `adventure.yaml` does not read well.
 */
internal class StoryDrafts<out N : Encounter>(
    val info: Info?,
    val scenes: List<SceneDraft>,
    val npcs: List<Npc>,
    val factions: List<FactionDraft>,
    val secrets: List<Secret>,
    val variants: List<VariantDraft>,
    val beats: List<BeatDraft>,
    val encounters: List<EncounterDraft<N>>,
    val findings: List<Finding>,
) {
    companion object {
        /**
         * The drafts of the story [documents], one for each story file there is: null for one that could not be read.
         * Each encounter's own part is read by [encounter].
         */
        fun <N : Encounter> of(
            documents: Map<StoryFile, Yaml?>,
            encounter: (Yaml.Mapping) -> Decoded<N>,
        ): StoryDrafts<N> {
            val findings = mutableListOf<Finding>()

            // An item that does not read well is left out, and each of its flaws is told.
            fun <T> items(
                file: StoryFile,
                reads: (Yaml, String) -> Got<T>,
                named: (Yaml, Flaw) -> String? = { _, _ -> null },
            ): List<T> {
                // A file there is nothing in, or that could not be read, holds no item.
                val document = documents[file]
                val items = if (document == null || document == Yaml.Nothing) emptyList()
                else document.sequence() ?: return emptyList<T>().also { findings += Finding.NotAList(file) }
                return items.mapIndexedNotNull { place, item ->
                    when (val got = reads(item, "$place")) {
                        is Got.Value -> got.value
                        is Got.Flawed -> null.also { findings += got.flaws.map { Finding.Malformed(file, it, named(item, it)) } }
                    }
                }
            }

            val info = when (val got = Info.info(documents[StoryFile.Adventure], "")) {
                is Got.Value -> got.value
                is Got.Flawed -> null.also { findings += got.flaws.map { Finding.Malformed(StoryFile.Adventure, it) } }
            }
            if (StoryFile.Scenes !in documents) findings += Finding.NoScenes
            val scenes = items(StoryFile.Scenes, SceneDraft.scene)
            val npcs = items(StoryFile.Npcs, Cast.npc, ::itemId)
            val factions = items(StoryFile.Factions, FactionDraft.faction, ::factionOrClockId)
            val secrets = items(StoryFile.Secrets, Cast.secret, ::itemId)
            val variants = items(StoryFile.Variants, VariantDraft.variant)
            findings += variants.filter { variant -> variant.options.sumOf { it.first.toLong() } > Int.MAX_VALUE }
                .map { Finding.VariantTooHeavy(it.id) }
            val beats = items(StoryFile.Beats, BeatDraft.beat)
            if (beats.sumOf { it.weight.toLong() } > Int.MAX_VALUE) findings += Finding.BeatsTooHeavy
            val encounters = items(StoryFile.Encounters, { item, at -> EncounterDraft.read(item, at, encounter) })
            return StoryDrafts(info, scenes, npcs, factions, secrets, variants, beats, encounters, findings)
        }

        /** The id [item] writes, when it writes one as words. */
        private fun idOf(item: Yaml?): String? = item?.mapping()?.get("id")?.text()?.takeIf { it.isNotEmpty() }

        private fun itemId(item: Yaml, flaw: Flaw): String? = idOf(item)

        /** The id of the faction, followed by the clock's when [flaw] is in one of its clocks. */
        private fun factionOrClockId(item: Yaml, flaw: Flaw): String? {
            val steps = flaw.at.split('.')
            val clock = steps.getOrNull(2)?.toIntOrNull()?.takeIf { steps[1] == "clocks" }
                ?.let { item.mapping()?.get("clocks")?.sequence()?.getOrNull(it) }
            return listOfNotNull(idOf(item), idOf(clock)).joinToString("/").ifEmpty { null }
        }
    }
}
