package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.DRAGONBORN
import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.GNOME
import com.yonatankarp.reroll.dnd.character.GOLIATH
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.SKILLED
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.RunSetup

// What a companion is made from: the SRD's four classes the rules play, two species with no choices of their own or all
// nine, its four backgrounds, and every SRD weapon and armour with its price, each in the order plugins/rules/srd52 lists them.

/** Every SRD weapon, in the content's order. */
val EVERY_SRD_WEAPON = mapOf(
    srdItem("battleaxe") to SrdEquipment.battleaxe,
    srdItem("blowgun") to SrdEquipment.blowgun,
    srdItem("club") to SrdEquipment.club,
    srdItem("dagger") to SrdEquipment.dagger,
    srdItem("dart") to SrdEquipment.dart,
    srdItem("flail") to SrdEquipment.flail,
    srdItem("glaive") to SrdEquipment.glaive,
    srdItem("greataxe") to SrdEquipment.greataxe,
    srdItem("greatclub") to SrdEquipment.greatclub,
    srdItem("greatsword") to SrdEquipment.greatsword,
    srdItem("halberd") to SrdEquipment.halberd,
    srdItem("hand-crossbow") to SrdEquipment.handCrossbow,
    srdItem("handaxe") to SrdEquipment.handaxe,
    srdItem("heavy-crossbow") to SrdEquipment.heavyCrossbow,
    srdItem("javelin") to SrdEquipment.javelin,
    srdItem("lance") to SrdEquipment.lance,
    srdItem("light-crossbow") to SrdEquipment.lightCrossbow,
    srdItem("light-hammer") to SrdEquipment.lightHammer,
    srdItem("longbow") to SrdEquipment.longbow,
    srdItem("longsword") to SrdEquipment.longsword,
    srdItem("mace") to SrdEquipment.mace,
    srdItem("maul") to SrdEquipment.maul,
    srdItem("morningstar") to SrdEquipment.morningstar,
    srdItem("musket") to SrdEquipment.musket,
    srdItem("pike") to SrdEquipment.pike,
    srdItem("pistol") to SrdEquipment.pistol,
    srdItem("quarterstaff") to SrdEquipment.quarterstaff,
    srdItem("rapier") to SrdEquipment.rapier,
    srdItem("scimitar") to SrdEquipment.scimitar,
    srdItem("shortbow") to SrdEquipment.shortbow,
    srdItem("shortsword") to SrdEquipment.shortsword,
    srdItem("sickle") to SrdEquipment.sickle,
    srdItem("sling") to SrdEquipment.sling,
    srdItem("spear") to SrdEquipment.spear,
    srdItem("trident") to SrdEquipment.trident,
    srdItem("war-pick") to SrdEquipment.warPick,
    srdItem("warhammer") to SrdEquipment.warhammer,
    srdItem("whip") to SrdEquipment.whip,
)

/** Every SRD armour, in the content's order. */
val EVERY_SRD_ARMOUR = mapOf(
    srdItem("breastplate") to SrdEquipment.breastplate,
    srdItem("chain-mail") to SrdEquipment.chainMail,
    srdItem("chain-shirt") to SrdEquipment.chainShirt,
    srdItem("half-plate-armor") to SrdEquipment.halfPlateArmor,
    srdItem("hide-armor") to SrdEquipment.hideArmor,
    srdItem("leather-armor") to SrdEquipment.leatherArmor,
    srdItem("padded-armor") to SrdEquipment.paddedArmor,
    srdItem("plate-armor") to SrdEquipment.plateArmor,
    srdItem("ring-mail") to SrdEquipment.ringMail,
    srdItem("scale-mail") to SrdEquipment.scaleMail,
    srdItem("splint-armor") to SrdEquipment.splintArmor,
    srdItem("studded-leather-armor") to SrdEquipment.studdedLeatherArmor,
)

/** The price of every SRD weapon and armour, of the shield and of the tools the classes and backgrounds give. */
val SRD_PRICES = mapOf(
    srdItem("battleaxe") to Item("Battleaxe", Coins.of(1000), null),
    srdItem("blowgun") to Item("Blowgun", Coins.of(1000), null),
    srdItem("club") to Item("Club", Coins.of(10), null),
    srdItem("dagger") to Item("Dagger", Coins.of(200), null),
    srdItem("dart") to Item("Dart", Coins.of(5), null),
    srdItem("flail") to Item("Flail", Coins.of(1000), null),
    srdItem("glaive") to Item("Glaive", Coins.of(2000), null),
    srdItem("greataxe") to Item("Greataxe", Coins.of(3000), null),
    srdItem("greatclub") to Item("Greatclub", Coins.of(20), null),
    srdItem("greatsword") to Item("Greatsword", Coins.of(5000), null),
    srdItem("halberd") to Item("Halberd", Coins.of(2000), null),
    srdItem("hand-crossbow") to Item("Hand Crossbow", Coins.of(7500), null),
    srdItem("handaxe") to Item("Handaxe", Coins.of(500), null),
    srdItem("heavy-crossbow") to Item("Heavy Crossbow", Coins.of(5000), null),
    srdItem("javelin") to Item("Javelin", Coins.of(50), null),
    srdItem("lance") to Item("Lance", Coins.of(1000), null),
    srdItem("light-crossbow") to Item("Light Crossbow", Coins.of(2500), null),
    srdItem("light-hammer") to Item("Light Hammer", Coins.of(200), null),
    srdItem("longbow") to Item("Longbow", Coins.of(5000), null),
    srdItem("longsword") to Item("Longsword", Coins.of(1500), null),
    srdItem("mace") to Item("Mace", Coins.of(500), null),
    srdItem("maul") to Item("Maul", Coins.of(1000), null),
    srdItem("morningstar") to Item("Morningstar", Coins.of(1500), null),
    srdItem("musket") to Item("Musket", Coins.of(50000), null),
    srdItem("pike") to Item("Pike", Coins.of(500), null),
    srdItem("pistol") to Item("Pistol", Coins.of(25000), null),
    srdItem("quarterstaff") to Item("Quarterstaff", Coins.of(20), null),
    srdItem("rapier") to Item("Rapier", Coins.of(2500), null),
    srdItem("scimitar") to Item("Scimitar", Coins.of(2500), null),
    srdItem("shortbow") to Item("Shortbow", Coins.of(2500), null),
    srdItem("shortsword") to Item("Shortsword", Coins.of(1000), null),
    srdItem("sickle") to Item("Sickle", Coins.of(100), null),
    srdItem("sling") to Item("Sling", Coins.of(10), null),
    srdItem("spear") to Item("Spear", Coins.of(100), null),
    srdItem("trident") to Item("Trident", Coins.of(500), null),
    srdItem("war-pick") to Item("War Pick", Coins.of(500), null),
    srdItem("warhammer") to Item("Warhammer", Coins.of(1500), null),
    srdItem("whip") to Item("Whip", Coins.of(200), null),
    srdItem("breastplate") to Item("Breastplate", Coins.of(40000), null),
    srdItem("chain-mail") to Item("Chain Mail", Coins.of(7500), null),
    srdItem("chain-shirt") to Item("Chain Shirt", Coins.of(5000), null),
    srdItem("half-plate-armor") to Item("Half Plate Armor", Coins.of(75000), null),
    srdItem("hide-armor") to Item("Hide Armor", Coins.of(1000), null),
    srdItem("leather-armor") to Item("Leather Armor", Coins.of(1000), null),
    srdItem("padded-armor") to Item("Padded Armor", Coins.of(500), null),
    srdItem("plate-armor") to Item("Plate Armor", Coins.of(150000), null),
    srdItem("ring-mail") to Item("Ring Mail", Coins.of(3000), null),
    srdItem("scale-mail") to Item("Scale Mail", Coins.of(5000), null),
    srdItem("splint-armor") to Item("Splint Armor", Coins.of(20000), null),
    srdItem("studded-leather-armor") to Item("Studded Leather Armor", Coins.of(4500), null),
    srdItem("shield") to Item("Shield", Coins.of(1000), null),
    srdItem("calligrapher-s-supplies") to Item("Calligrapher's Supplies", Coins.of(1000), null),
    srdItem("gaming-set") to Item("Gaming Set", Coins.of(100), null),
    srdItem("thieves-tools") to Item("Thieves' Tools", Coins.of(2500), null),
)

/** Halfling Nimbleness: through the space of any creature a size larger. */
val HALFLING_NIMBLENESS = Feature(
    featureId("halfling-halfling-nimbleness"), "Halfling Nimbleness", listOf(Passive.MovesThrough(Passage(Passage.Creatures.Larger))), null, emptyList(),
)

/** A halfling's Luck: the first d20 of its D20 Test to show a 1 is rolled again. */
val HALFLING_LUCK = Feature(featureId("halfling-luck"), "Luck", listOf(Passive.RerollsAOne), null, emptyList())

/**
 * A halfling, as far as the rules read it: it walks 30 feet, is Small, passes larger creatures by Halfling Nimbleness,
 * and rolls a 1 again by its Luck.
 */
val HALFLING = Species(srdSpecies("halfling"), 30, listOf(HALFLING_NIMBLENESS, HALFLING_LUCK), size = Size.Small)

/** An orc, as far as the rules read it: it walks 30 feet and sees 120 feet in the dark. */
val ORC = Species(
    srdSpecies("orc"),
    30,
    listOf(Feature(featureId("orc-darkvision"), "Darkvision", listOf(Passive.Darkvision(120)), null, emptyList())),
    size = Size.Medium,
)

/** Every SRD species, in the content's order. */
val EVERY_SRD_SPECIES = listOf(DRAGONBORN, DWARF, ELF, GNOME, GOLIATH, HALFLING, HUMAN, ORC, TIEFLING)

/**
 * The content with what companions are made from, alongside the SRD's pregens: [classes], [species] and [backgrounds],
 * the SRD's four unless the test says otherwise, its weapons and armour, and [items], the SRD's gear and tools unless
 * the test says otherwise.
 */
fun aRulebookWithCompanions(
    classes: List<CharacterClass> = listOf(CLERIC, FIGHTER, ROGUE, WIZARD),
    species: List<Species> = listOf(HALFLING, ORC),
    backgrounds: List<Background> = listOf(ACOLYTE, CRIMINAL, SAGE, SOLDIER),
    items: Map<ContentId, Item> = SRD_PRICES,
    diseases: List<Disease> = emptyList(),
): Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD),
        EVERY_SRD_ARMOUR,
        EVERY_SRD_WEAPON,
        SRD_SHIELDS,
        SRD_MONSTERS,
        items,
        classes = classes,
        species = species,
        backgrounds = backgrounds,
        diseases = diseases.associateBy { it.id },
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** The content with the four classes and two species with no choices of their own. */
val THE_RULEBOOK_WITH_COMPANIONS = aRulebookWithCompanions()

val THE_RULES_WITH_COMPANIONS = DndSystem(THE_RULEBOOK_WITH_COMPANIONS)

/** The content with the four classes and all nine species. */
val THE_RULEBOOK_WITH_EVERY_SPECIES = aRulebookWithCompanions(species = EVERY_SRD_SPECIES)

val THE_RULES_WITH_EVERY_SPECIES = DndSystem(THE_RULEBOOK_WITH_EVERY_SPECIES)

/** An acolyte whose feat is Skilled, which asks its three skills as a character with it is made. */
val A_SKILLED_ACOLYTE = Background(srdBackground("skilled-acolyte"), ACOLYTE.abilities, ACOLYTE.skills, SKILLED, srdItem("calligrapher-s-supplies"))

/** The four classes, the elf alone, and the SRD's backgrounds with the acolyte's feat Skilled. */
val THE_RULES_WITH_SKILLED_ACOLYTE_ELVES = DndSystem(
    aRulebookWithCompanions(species = listOf(ELF), backgrounds = listOf(A_SKILLED_ACOLYTE, CRIMINAL, SAGE, SOLDIER)),
)

val THE_NEW_ALLY = ActorId("ally")

/** A companion named for [id]. */
fun aCompanionSettingOut(id: ActorId = THE_NEW_ALLY) = RunSetup.Member(id, id.value, RunSetup.Member.Role.Companion)

/** The party set out with the player and [members] after it, on dice seeded with [seed], by [rules]. */
fun aPartySetOut(
    seed: String,
    vararg members: RunSetup.Member,
    rules: DndSystem = THE_RULES_WITH_COMPANIONS,
): Pair<Map<ActorId, Actor>, SeededDice> {
    val dice = seeded(seed)
    val run = rules.createRun(RunSetup(emptyMap(), listOf(THE_PLAYER) + members, dice))
    return run.actors to dice
}

/** The one companion that sets out beside the player on dice seeded with [seed], made by [rules]. */
fun theAllyMadeOn(seed: String, rules: DndSystem = THE_RULES_WITH_COMPANIONS): Actor =
    aPartySetOut(seed, aCompanionSettingOut(), rules = rules).first.getValue(THE_NEW_ALLY)

/** What [seed]'s dice drew making the one companion beside the player by [rules], each as the count drawn below. */
fun drawsMakingTheAllyOn(seed: String, rules: DndSystem = THE_RULES_WITH_COMPANIONS): List<Dice.Roll> =
    aPartySetOut(seed, aCompanionSettingOut(), rules = rules).second.rolls

/** Dice rolls written "value/count" each, in the order drawn, separated by spaces: "2/4 1/2". */
fun rollsOf(text: String): List<Dice.Roll> = text.split(" ").map { roll ->
    val (value, count) = roll.split("/").map(String::toInt)
    Dice.Roll(count, value)
}
