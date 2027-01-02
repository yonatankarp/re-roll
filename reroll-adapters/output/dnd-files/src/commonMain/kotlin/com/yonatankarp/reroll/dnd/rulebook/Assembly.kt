package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.EquipmentEntry
import com.yonatankarp.reroll.dnd.yaml.MonsterEntry
import com.yonatankarp.reroll.dnd.yaml.SpellEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.story.adventure.Adventure

/**
 * The rulebook a run of [adventure] plays by, put together from the [entries] it read, by precedence and then by id:
 * every item, with the armour, weapons and shields among them; every stat block the rules play; the classes, species
 * and backgrounds a hero is made of, the first the rules play of each name; the pregens, each with the content it
 * names; the check each dungeon feature asks; what each environmental effect does; and each disease. The [derived] entries, made
 * from declared ones as a version of an item, are found by their ids and never offered as gear. An item, a stat block,
 * a dungeon feature's check, an environmental effect or a disease the adventure or an entry names that another entry replaces is found by that id too, as the entry [playing] for it, after the entry itself, so a tie between them goes
 * to the entry replacing it; one an entry the rules do not play replaces is not played. Or everything that
 * keeps the rules from playing the content, in the order found: what the entries name that the rules do not play as
 * what it is named for, as the classes, species, backgrounds and pregens are made, with each pregen's build the rules
 * refuse; then what the adventure names; then each fight for those set apart that says nothing of their losing it;
 * then what the rules find wrong with the whole.
 */
fun assembled(
    entries: List<DndEntry>,
    adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>,
    derived: List<DndEntry>,
    playing: (ContentId) -> DndEntry?,
): Assembled {
    val shelf = Shelf(entries + derived, standingFor(entries + derived, adventure, playing))
    val feats = Feats(shelf)
    val classes = Classes(shelf, feats)
    val origins = Origins(shelf, feats)
    val offered = classes.offered
    val species = origins.species
    val backgrounds = origins.backgrounds
    val pregens = Pregens(shelf, feats, classes, origins).played
    shelf.findUnplayedIn(adventure)
    val armour = mutableMapOf<ContentId, Armor>()
    val weapons = mutableMapOf<ContentId, Weapon>()
    val shields = mutableMapOf<ContentId, Shield>()
    for ((id, item) in shelf.equipment) {
        when (val gear = item.gear) {
            is EquipmentEntry.Gear.Worn -> armour[id] = gear.armor
            is EquipmentEntry.Gear.Wielded -> weapons[id] = gear.weapon
            is EquipmentEntry.Gear.Held -> shields[id] = gear.shield
            null -> Unit
        }
    }
    val rulebook = Rulebook.of(
        pregens,
        armour,
        weapons,
        shields,
        shelf.monsters.entries.associate { (id, entry) -> Monster.Id(id) to entry.playedBeside(shelf.spells.values) },
        shelf.equipment.mapValues { (_, entry) -> entry.spell?.let(shelf::playedSpell)?.let(entry.item::holding) ?: entry.item },
        offered,
        species,
        backgrounds,
        classes.played,
        origins.playedSpecies,
        origins.playedBackgrounds,
        shelf.featureChecks,
        derived.map { it.id }.toSet(),
        shelf.environments,
        shelf.diseases,
    )
    // A fight for those set apart may be lost with the player's character alive elsewhere, so the story must say what
    // happens then.
    val unlost = adventure.encounters.filter { it.encounter.apart && it.onDefeat == null }
        .map { Assembled.Finding.ApartWithoutDefeat(it.encounter.id) }
    val found = shelf.findings + unlost
    return when (rulebook) {
        is Rulebook.Result.Built -> if (found.isEmpty()) Assembled.Built(rulebook.rulebook) else Assembled.Refused(found)
        is Rulebook.Result.Refused -> Assembled.Refused(found + rulebook.findings.map(Assembled.Finding::OfTheRules))
    }
}

// Each id [adventure] or one of [entries] names that no entry of them is declared under, as a replaced one, mapped onto
// the id of the entry [playing] for it.
private fun standingFor(
    entries: List<DndEntry>,
    adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>,
    playing: (ContentId) -> DndEntry?,
): Map<ContentId, ContentId> {
    val own = entries.map { it.id }.toSet()
    return (adventure.references + entries.flatMap { it.references }).filter { it !in own }
        .mapNotNull { id -> playing(id)?.id?.takeIf { it != id }?.let { id to it } }.toMap()
}

/**
 * What [this] stat block plays beside [spells]: its save and sure actions with no `spell` key written that are named as
 * one of them, whatever the case, left out. shortcut: a save or sure action named like a spell without spell: true stays
 * told, upgrade once every book marks its cast save and sure actions.
 */
internal fun MonsterEntry.playedBeside(spells: Collection<SpellEntry>): Monster = monster.leavingOut(namedAsSpells(spells))

// The places of [this] stat block's save and sure actions with no `spell` key written that are named as one of [spells].
private fun MonsterEntry.namedAsSpells(spells: Collection<SpellEntry>): Set<Int> {
    val names = spells.map { it.name.namedAlike() }.toSet()
    return unmarked.filter { (monster.saveAction(it) ?: monster.sureAction(it))?.name?.namedAlike() in names }.toSet()
}

/** The stat blocks among [entries] that [playedBeside] leaves save and sure actions out of at assembly, each with those places. */
fun leftOutAtAssembly(entries: List<DndEntry>): Map<ContentId, Set<Int>> {
    val shelf = Shelf(entries, emptyMap())
    return shelf.monsters.values.associate { it.id to it.namedAsSpells(shelf.spells.values) }.filterValues { it.isNotEmpty() }
}

// A name as two namings of one thing match: in lower case, with a typeset apostrophe as a plain one.
private fun String.namedAlike(): String = lowercase().replace('\u2019', '\'')
