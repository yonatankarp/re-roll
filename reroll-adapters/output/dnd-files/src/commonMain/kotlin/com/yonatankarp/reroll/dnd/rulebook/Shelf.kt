package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.dnd.yaml.BackgroundEntry
import com.yonatankarp.reroll.dnd.yaml.ClassEntry
import com.yonatankarp.reroll.dnd.yaml.DiseaseEntry
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.DungeonFeatureEntry
import com.yonatankarp.reroll.dnd.yaml.EnvironmentalEffectEntry
import com.yonatankarp.reroll.dnd.yaml.EquipmentEntry
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.dnd.yaml.FeatureEntry
import com.yonatankarp.reroll.dnd.yaml.MonsterEntry
import com.yonatankarp.reroll.dnd.yaml.PregenEntry
import com.yonatankarp.reroll.dnd.yaml.SpeciesEntry
import com.yonatankarp.reroll.dnd.yaml.SpellEntry
import com.yonatankarp.reroll.dnd.yaml.SubclassEntry
import com.yonatankarp.reroll.dnd.yaml.SupernaturalGiftEntry
import com.yonatankarp.reroll.dnd.yaml.UnplayedEntry
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The entries a run read, each kind by id in the order the content lists them, with what is found wrong as they are
 * put together. Content one entry names is looked up here; what the rules do not play as what it is named for is
 * found, and nothing is made in its place. An item, a stat block, an environmental effect or a disease replaced is
 * shelved under its own id too, as the one replacing it, after the rest, and one replaced by an
 * entry of a kind the rules do not play is not played either: [standsFor] maps each id named that is replaced onto the
 * id of the entry playing for it.
 */
internal class Shelf(entries: List<DndEntry>, standsFor: Map<ContentId, ContentId>) {
    val classes = LinkedHashMap<ContentId, ClassEntry>()
    val subclasses = LinkedHashMap<ContentId, SubclassEntry>()
    val backgrounds = LinkedHashMap<ContentId, BackgroundEntry>()
    val equipment = LinkedHashMap<ContentId, EquipmentEntry>()
    val features = LinkedHashMap<ContentId, FeatureEntry>()
    val feats = LinkedHashMap<ContentId, FeatEntry>()
    val species = LinkedHashMap<ContentId, SpeciesEntry>()
    val spells = LinkedHashMap<ContentId, SpellEntry>()
    val monsters = LinkedHashMap<ContentId, MonsterEntry>()
    val pregens = LinkedHashMap<ContentId, PregenEntry>()

    /** The check each dungeon feature that asks one asks, by the feature's id. */
    val featureChecks = LinkedHashMap<ContentId, FeatureCheck>()

    /** What each environmental effect does, by its id. */
    val environments = LinkedHashMap<ContentId, Environment>()

    /** Each disease, by its id. */
    val diseases = LinkedHashMap<ContentId, Disease>()

    /** The entries of the kinds the rules do not play at all. */
    val unplayed = mutableSetOf<ContentId>()

    /** What is found wrong so far, in the order found. */
    val findings = mutableListOf<Assembled.Finding>()

    private val made = mutableMapOf<ContentId, Feature>()

    init {
        for (entry in entries) {
            when (entry) {
                is ClassEntry -> classes[entry.id] = entry
                is SubclassEntry -> subclasses[entry.id] = entry
                is BackgroundEntry -> backgrounds[entry.id] = entry
                is EquipmentEntry -> equipment[entry.id] = entry
                is FeatureEntry -> features[entry.id] = entry
                is FeatEntry -> feats[entry.id] = entry
                is SpeciesEntry -> species[entry.id] = entry
                is SpellEntry -> spells[entry.id] = entry
                is MonsterEntry -> monsters[entry.id] = entry
                is PregenEntry -> pregens[entry.id] = entry
                is DungeonFeatureEntry -> entry.check?.let { featureChecks[entry.id] = it }
                is EnvironmentalEffectEntry -> environments[entry.id] = entry.environment
                is DiseaseEntry -> diseases[entry.id] = entry.disease
                is SupernaturalGiftEntry -> Unit
                is UnplayedEntry -> unplayed += entry.id
            }
        }
        // shortcut: a replaced spell, feature or feat is not shelved under its own id, since those are listed by value
        // and would be listed twice; assembly finds it not played, or leaves out a spell, so nothing throws in play;
        // upgrade when a book's class or pregen names one another entry replaces.
        // shortcut: a replaced stat block the content names is a second form a polymorph offers, the same as the one
        // replacing it; upgrade when forms are listed by stat block rather than by id.
        // shortcut: a scene's check against a dungeon feature names no reference, so one replaced is not shelved under
        // its own id and its check throws in play, as a check against any feature the content lacks does; upgrade when
        // the story counts its checks' features among what it names.
        for ((replaced, by) in standsFor) {
            equipment[by]?.let { equipment[replaced] = it }
            monsters[by]?.let { monsters[replaced] = it }
            environments[by]?.let { environments[replaced] = it }
            diseases[by]?.let { diseases[replaced] = it }
            if (by in unplayed) unplayed += replaced
        }
    }

    /** Nothing, with [reference], named by [from] (the adventure when null), found not played as what it is named for. */
    fun notPlayed(reference: ContentId, from: ContentId?): Nothing? =
        null.also { findings += Assembled.Finding.NotPlayed(reference, from) }

    /** The feature [id], which [from] names, made once and shared by all that name it. */
    fun feature(id: ContentId, from: ContentId): Feature? =
        features[id]?.let { entry -> made.getOrPut(id) { featureOf(entry) } } ?: notPlayed(id, from)

    /** The spell [id] as the rules play it, or null when they do not play it yet; its pieces are told as it is read. */
    fun playedSpell(id: ContentId): Spell? = spells[id]?.spell

    /**
     * The spell [id] as a character learns it: the spell the rules cast, or one they don't cast yet, learned for the
     * story; null when the content holds no such spell.
     */
    fun listedSpell(id: ContentId): ListedSpell? =
        spells[id]?.let { entry -> entry.spell ?: StorySpell(Spell.Id(entry.id), entry.level, entry.acts) }

    // A feature's spells always prepared are those the rules play of the first level that gives any; the rules hold
    // them for every level the feature is had at. Those are the spells its uses cast without a slot, where it has some.
    private fun featureOf(entry: FeatureEntry): Feature {
        val prepared = entry.spells.minByOrNull { (level, _) -> level.value }?.value.orEmpty().mapNotNull(::playedSpell)
        val free = entry.freeCasts?.let { pool -> Passive.FreeCasts(pool, prepared.map { it.id }.toSet()) }
        val passives = listOfNotNull(prepared.takeIf { it.isNotEmpty() }?.let(Passive::PreparedSpells)) +
            listOfNotNull(free.takeIf { prepared.isNotEmpty() }) + entry.passives
        return Feature(
            Feature.Id(entry.id), entry.name, passives, entry.uses, entry.activations, entry.variants.values.toList(), entry.starts,
            entry.follows?.let(Feature::Id),
        )
    }
}
