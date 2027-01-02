package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.MAGICIAN_CANTRIP
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.MAGICIAN
import com.yonatankarp.reroll.dnd.feature.PRIMAL_ORDER
import com.yonatankarp.reroll.dnd.feature.featId
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_SPECIES
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_PRICES
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions
import com.yonatankarp.reroll.dnd.treasure.Coins

/** Two Eldritch Invocations, Pact of the Tome asking its cantrips. */
val TWO_INVOCATIONS = CharacterClass.Choice.Invocations(1, listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_TOME))

/** Primal Order, the Magician asking its cantrip. */
val PRIMAL_ORDER_ASKING = CharacterClass.Choice.Variant(PRIMAL_ORDER, mapOf(MAGICIAN to listOf(MAGICIAN_CANTRIP)))

/** Archery, a Fighting Style feat here offered only where a variant asks for one. */
val ARCHERY = Feat(featId("archery"), Feature(featureId("archery"), "Archery", emptyList(), null, emptyList()))

/** The Fighting Style feat, of Archery and Defense, that the feat variant of a paladin's Fighting Style asks for. */
val A_VARIANTS_FIGHTING_STYLE = CharacterClass.Choice.FightingStyle(
    listOf(ARCHERY, DEFENSE),
    "variant:srd52:feature/paladin-fighting-style:feat-fighting-style",
)

private val FIGHTING_STYLE_FEAT = Feature.Variant("feat", "Fighting Style feat", emptyList())

/** A paladin's Fighting Style, its feat variant asking for a Fighting Style feat. */
val FIGHTING_STYLE_ASKING = CharacterClass.Choice.Variant(
    Feature(featureId("paladin-fighting-style"), "Fighting Style", emptyList(), null, emptyList(), listOf(FIGHTING_STYLE_FEAT)),
    mapOf(FIGHTING_STYLE_FEAT to listOf(A_VARIANTS_FIGHTING_STYLE)),
)

/**
 * A class whose first level asks for an invocation, Primal Order and a Fighting Style with variants, what a save names
 * of any of them found in it.
 */
val AN_INVOKING_DRUID: CharacterClass = characterClass(
    "srd52:class/invoking-druid",
    choices = mapOf(Level.of(1) to listOf(TWO_INVOCATIONS, PRIMAL_ORDER_ASKING, FIGHTING_STYLE_ASKING)),
)

/** A class whose first level picks one cantrip of a list holding only Light, so a save can hold a hero knowing it. */
val A_LIGHT_BEARER: CharacterClass = characterClass(
    "srd52:class/light-bearer", spellcasting = Ability.Wisdom,
    choices = mapOf(Level.of(1) to listOf(CharacterClass.Choice.Cantrips(1))), spellList = listOf(LIGHT),
)

/** A Fighter whose fourth level asks a general feat, then a weapon's mastery, as the shipped Fighter's does. */
val AN_IMPROVING_FIGHTER: CharacterClass = characterClass(
    "srd52:class/improving-fighter", CharacterClass.HitDie.D10,
    choices = mapOf(Level.of(4) to listOf(CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), CharacterClass.Choice.WeaponMastery(1))),
    primaryAbilities = listOf(Ability.Strength),
)

/** A torch, which a save names by its id alone when a turn offers to light it. */
val A_TORCH = srdItem("torch")

/** What [A_TORCH] sheds while it burns. */
val TORCHLIGHT = Glow.Shining(20, 20)

/** A lamp, a second light a turn may offer to light. */
val A_LAMP = srdItem("lamp")

/** What [A_LAMP] sheds while it burns. */
val LAMPLIGHT = Glow.Shining(15, 30)

/** A candle, the light the dying cleric of a save of every kind carries and holds burning. */
val A_CANDLE = srdItem("candle")

/** What [A_CANDLE] sheds while it burns. */
val CANDLELIGHT = Glow.Shining(5, 5)

/**
 * A rope, a Cloak of Protection, a torch, a lamp and a candle, carried in a save of every kind beside the SRD's gear, and
 * a hooded lantern, which burns oil and which no one carries.
 */
private val A_ROPE_AND_A_CLOAK = mapOf(
    srdItem("rope") to Item("Rope", Coins.of(100), null),
    srdItem("cloak-of-protection") to Item("Cloak of Protection", null, null, attunement = true),
    A_TORCH to Item("Torch", Coins.of(1), null, sheds = TORCHLIGHT, burnsFor = 1),
    A_LAMP to Item("Lamp", Coins.of(50), null, sheds = LAMPLIGHT, fuel = Item.Fuel(srdItem("oil"), 6)),
    A_CANDLE to Item("Candle", Coins.of(1), null, sheds = CANDLELIGHT, burnsFor = 1),
    srdItem("lantern-hooded") to Item("Lantern, Hooded", Coins.of(500), null, sheds = Glow.Shining(30, 30), fuel = Item.Fuel(srdItem("oil"), 6)),
)

/**
 * The SRD's four classes, the invoking druid, the light bearer and the improving fighter, every species, the SRD's backgrounds, and every item a save of every
 * kind carries: the SRD's gear and tools, its potion, ring and scroll, a rope, a Cloak of Protection, a charged
 * wand and a vial thrown; and a disease.
 */
val THE_RULEBOOK_WITH_INVOCATIONS: Rulebook = aRulebookWithCompanions(
    classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD, AN_INVOKING_DRUID, A_LIGHT_BEARER, AN_IMPROVING_FIGHTER),
    species = EVERY_SRD_SPECIES,
    items = SRD_PRICES + SrdItems.catalogue + A_ROPE_AND_A_CLOAK + THE_HUMMING_WAND + THE_STINGING_VIAL,
    diseases = listOf(A_DISEASE),
)
