package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.yaml.PregenEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The pregens the rules play, in the content's order: each one's build of its species, background and levels, each
 * level in its class and with what was picked at it, and its equipment, each an item. A
 * spell picked that the rules do not play yet is left out of what was picked; anything else picked or named that they
 * do not play, and a build the rules refuse, keep the pregen from playing.
 */
internal class Pregens(private val shelf: Shelf, private val feats: Feats, private val classes: Classes, private val origins: Origins) {
    /** Every pregen the rules play, in the content's order. */
    val played: List<Pregen> get() = shelf.pregens.values.mapNotNull(::pregenOf)

    private fun pregenOf(entry: PregenEntry): Pregen? {
        val species = origins.species(entry.species, entry.id)
        val background = origins.background(entry.background, entry.id)
        val levels = entry.levels.map { level -> levelOf(level, entry.id) }
        val equipment = entry.equipment.map { item -> item.takeIf { it in shelf.equipment } ?: shelf.notPlayed(item, entry.id) }
        if (species == null || background == null) return null
        val built = CharacterBuild.of(entry.base, species, background, entry.backgroundIncrease, levels.map { it ?: return null })
        return when (built) {
            is CharacterBuild.Result.Built ->
                Pregen(Pregen.Id(entry.id), entry.name, built.build, equipment.map { it ?: return null }, entry.hero)
            is CharacterBuild.Result.Refused -> null.also {
                shelf.findings += built.findings.map { Assembled.Finding.BuildRefused(entry.id, it) }
            }
        }
    }

    private fun levelOf(level: PregenEntry.Level, pregen: ContentId): CharacterBuild.LevelEntry? {
        val characterClass = classes.characterClass(level.characterClass, pregen)
        val answers = level.answers.map { answerOf(it, pregen) }
        return characterClass?.let { CharacterBuild.LevelEntry(it, answers.map { answer -> answer ?: return null }.flatten()) }
    }

    // What was picked, as the rules hold it: spells the rules don't cast yet kept for the story, nothing for spells the
    // content doesn't hold, null, found, for anything else picked that does not play.
    private fun answerOf(answer: PregenEntry.Answer, pregen: ContentId): List<CharacterBuild.Answer>? = when (answer) {
        is PregenEntry.Answer.Skills -> listOf(CharacterBuild.Answer.Skills(answer.skills))
        is PregenEntry.Answer.Expertise -> listOf(CharacterBuild.Answer.Expertise(answer.skills))
        is PregenEntry.Answer.Spells ->
            listOfNotNull(answer.spells.mapNotNull(shelf::listedSpell).takeIf { it.isNotEmpty() }?.let(CharacterBuild.Answer::Spells))
        is PregenEntry.Answer.Feats -> answer.feats.map { feats.feat(it, pregen) }
            .let { picked -> picked.filterNotNull().takeIf { it.size == picked.size } }
            ?.let { listOf(CharacterBuild.Answer.Feats(it)) }
        is PregenEntry.Answer.WeaponMastery -> answer.weapons.filter { it !in shelf.equipment }
            .onEach { shelf.notPlayed(it, pregen) }
            .takeIf { it.isEmpty() }?.let { listOf(CharacterBuild.Answer.WeaponMastery(answer.weapons)) }
        is PregenEntry.Answer.Variant -> shelf.feature(answer.feature, pregen)
            ?.let { shelf.features[answer.feature]?.variants?.get(answer.variant) ?: shelf.notPlayed(answer.feature, pregen) }
            ?.let { listOf(CharacterBuild.Answer.Variant(it)) }
    }
}
