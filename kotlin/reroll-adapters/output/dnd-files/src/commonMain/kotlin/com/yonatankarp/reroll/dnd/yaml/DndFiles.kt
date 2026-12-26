package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.lairOfMoreThanOneLegend
import com.yonatankarp.reroll.dnd.system.precedence
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Derived
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How D&D is read from YAML files: each entry of a content folder into what the rules play of it, with every piece they
 * do not play yet told. Each kind is a map of the keys the content knows of, read in the order its kind lists them; a
 * key the content knows of and the rules do not play is told as not played, and any other key is refused. An entry
 * that writes a creature type outside the fourteen, anywhere it writes one, is refused. An entry
 * that plays as another reaches D&D only once the reader has filled it from that entry, and a version of a magic item
 * that something names, as a +2 Longsword, is made from the item and read as written. An entry of a kind the rules
 * do not play (companions, and conditions other than those the rules build in) is held to its shape, kept by its id and
 * told whole as not played yet. An adventure's effects, predicates, checks and encounters are read into D&D's own: one the rules cannot
 * play at all is refused, and a piece they do not play yet of one whose rest plays as written is told, an encounter's
 * also once it is weighed against the stat blocks. The books rank as
 * the rules rank them where entries of two share a name.
 */
object DndFiles : SystemFiles<DndEntry>, StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter> {
    /**
     * Each content folder whose entries are read, with the kind its entries' ids carry (`spells` holds `spell`), as
     * D&D's definition declares them for the content reader. A folder of [UNPLAYED_KINDS] holds a kind the
     * readers do not read, and has no kind here.
     */
    val folderKinds: Map<String, String> = DndSystem.DEFINITION.contentKinds.mapValues { (_, kind) -> kind.idPrefix }

    // A book's rulings are lore of a world kind, which D&D does not read (#280 Q4′), and a folder of [UNPLAYED_KINDS]
    // holds a kind no rule reads yet: a run leaves both out, as checkPack tells them, rather than refuse the book.
    override val leftUnread: Set<String> = setOf("rulings") + UNPLAYED_KINDS.keys

    override fun entry(folder: String, item: Yaml): Decoded<DndEntry> = withCreatureTypes(folder, item, read(folder, item))

    private fun read(folder: String, item: Yaml): Decoded<DndEntry> = when (folder) {
        "classes" -> readClass(item)
        "subclasses" -> readSubclass(item)
        "backgrounds" -> readBackground(item)
        "equipment" -> readEquipment(item)
        "features" -> readFeature(item)
        "feats" -> readFeat(item)
        "species" -> readSpecies(item)
        "spells" -> readSpell(item)
        "monsters" -> readMonster(item)
        "pregens" -> readPregen(item)
        "conditions" -> readCondition(item)
        "companions" -> readCompanion(item)
        "dungeon-features" -> readDungeonFeature(item)
        "environmental-effects" -> readEnvironmentalEffect(item)
        "diseases" -> readDisease(item)
        "supernatural-gifts" -> readSupernaturalGift(item)
        // Kinds the rules do not read, as the rules plugins are read for the importer.
        else -> readUnread(folder, item)
    }

    // An entry with a creature type that is none of the fourteen is refused, beside whatever else is wrong with it.
    private fun withCreatureTypes(folder: String, item: Yaml, read: Decoded<DndEntry>): Decoded<DndEntry> {
        val flaws = creatureTypeFlaws(item, folder)
        if (flaws.isEmpty()) return read
        return Decoded.Refused(((read as? Decoded.Refused)?.flaws.orEmpty() + flaws).distinct())
    }

    override fun rank(plugin: PluginId): Int = precedence(plugin)

    /** An item's version, as a +2 Longsword, made from the item and the plain one it names; nothing else is made. */
    override fun derived(id: ContentId, written: (ContentId) -> Yaml.Mapping?, ids: List<ContentId>): Derived? =
        derivedItem(id, written, ids)

    override fun effect(name: String, args: Yaml): Decoded<DndEffect>? = readStoryEffect(name, args)

    override fun predicate(name: String, args: Yaml): Decoded<DndPredicate>? = readStoryPredicate(name, args)

    override fun check(check: Yaml): Decoded<DndCheck> = readCheck(check)

    override fun encounter(encounter: Yaml.Mapping): Decoded<DndEncounter> = readEncounter(encounter)

    /**
     * An encounter's `lair: true` is told once the stat blocks show it fields more than one legendary creature, as it
     * is then fought in no one's lair.
     */
    override fun weighed(encounter: DndEncounter, entry: (ContentId) -> ContentEntry?): List<NotPlayedYet> =
        if (encounter.lairOfMoreThanOneLegend { (entry(it) as? MonsterEntry)?.monster }) listOf(NotPlayedYet("lair", LAIR_OF_LEGENDS)) else emptyList()
}

/** The piece told of a `lair: true` fought where more than one legendary creature is fielded. */
internal const val LAIR_OF_LEGENDS = "lair: true with more than one legendary creature"

