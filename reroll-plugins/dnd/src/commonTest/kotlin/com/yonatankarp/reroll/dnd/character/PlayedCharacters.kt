package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.Deception
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Character.Equipped
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.ORIGIN_FEATS
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice

// The SRD pregens as they play: a Human (speed 30, from plugins/rules/srd52/species/core.yaml) with
// the pregen's gear on and to hand. The rogue's thieves' tools are left out: nothing here reads them.

/**
 * A human: 30 feet of speed, its traits, of which only Resourceful's Heroic Inspiration plays, and as one is made, a
 * skill of Skillful and an origin feat of Versatile.
 */
val HUMAN = Species(
    srdSpecies("human"),
    30,
    listOf(
        Feature(featureId("human-traits"), "Human Traits", listOf(Passive.InspirationAfterRest(Rest.Long)), null, emptyList()),
    ),
    listOf(OriginChoice.Skills("skillful", 1, Skill.entries), OriginChoice.Feat("versatile", ORIGIN_FEATS)),
    size = Size.Medium,
)

fun srdItem(name: String) = requireNotNull(ContentId.parse("srd52:item/$name"))

fun srdMonster(name: String) = Monster.Id(requireNotNull(ContentId.parse("srd52:monster/$name")))

fun srdSpecies(name: String) = requireNotNull(ContentId.parse("srd52:species/$name"))

fun srdBackground(name: String) = requireNotNull(ContentId.parse("srd52:background/$name"))

fun wielded(name: String, weapon: Weapon) = Equipped.Wielded(srdItem(name), weapon)

fun worn(armor: Armor) = Equipped.Worn(armor)

fun held(shield: Shield) = Equipped.Held(shield)

val longsword = wielded("longsword", SrdEquipment.longsword)
val shortbow = wielded("shortbow", SrdEquipment.shortbow)
val shortsword = wielded("shortsword", SrdEquipment.shortsword)
val dagger = wielded("dagger", SrdEquipment.dagger)
val spear = wielded("spear", SrdEquipment.spear)
val rapier = wielded("rapier", SrdEquipment.rapier)
val handCrossbow = wielded("hand-crossbow", SrdEquipment.handCrossbow)

val mace = wielded("mace", SrdEquipment.mace)

val CLERIC_GEAR = listOf(mace, shortbow, worn(SrdEquipment.scaleMail), held(SrdEquipment.shield))
val WIZARD_GEAR = listOf(dagger, shortbow)
val FIGHTER_GEAR = listOf(longsword, shortbow, worn(SrdEquipment.chainMail), held(SrdEquipment.shield))
val ROGUE_GEAR = listOf(shortsword, shortbow, worn(SrdEquipment.leatherArmor))

fun theFighter(level: Int = 1, gear: List<Equipped> = FIGHTER_GEAR) =
    Character(fighterPregen(level).built(), gear)

fun theRogue(level: Int = 1, gear: List<Equipped> = ROGUE_GEAR) = Character(roguePregen(level).built(), gear)

fun theCleric(level: Int = 1, gear: List<Equipped> = CLERIC_GEAR) =
    Character(clericPregen(level).built(), gear)

fun theWizard(level: Int = 1, gear: List<Equipped> = WIZARD_GEAR) =
    Character(wizardPregen(level).built(), gear)

/** The fighter pregen answering [spell] at its level, though no class of its casts. */
fun theFighterKnowing(spell: Spell) = Character(
    buildOf(
        abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
        listOf(level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight), spells(spell))),
    ).built(),
    FIGHTER_GEAR,
)

/** The wizard pregen's scores with the given levels. */
fun aWizardWith(levels: List<CharacterBuild.LevelEntry>) =
    Character(buildOf(wizardScores, SAGE, wizardIncrease, levels).built(), WIZARD_GEAR)

/** The fighter pregen with another base Strength score, before the background's +2. */
fun theFighterWithStrength(strength: Int, gear: List<Equipped>, species: Species = HUMAN) = Character(
    buildOf(
        abilityScores(strength, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
        listOf(level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight))),
        species,
    ).built(),
    gear,
)

/** The fighter pregen with [rogueLevels] Rogue levels after its Fighter level. */
fun theFighterWithRogueLevels(rogueLevels: Int, gear: List<Equipped>) = Character(
    buildOf(
        abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
        listOf(level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight))) +
            levels(ROGUE, rogueLevels),
    ).built(),
    gear,
)

/** The rogue pregen with one Fighter level after its Rogue level. */
fun theRogueWithAFighterLevel(gear: List<Equipped>) = Character(
    buildOf(
        abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
        listOf(
            level(
                ROGUE,
                skills(Perception, Acrobatics, Deception, Investigation),
                expertise(Stealth, Perception),
                skills(Insight),
            ),
            level(FIGHTER),
        ),
    ).built(),
    gear,
)

/** The fighter pregen with one Rogue level after its Fighter level. */
fun theFighterThenRogue(gear: List<Equipped>) = theFighterWithRogueLevels(1, gear)

val padded = worn(SrdEquipment.paddedArmor)
val leather = worn(SrdEquipment.leatherArmor)
val chainMail = worn(SrdEquipment.chainMail)
val shield = held(SrdEquipment.shield)

/** A made-up shield of +1. */
val buckler = held(Shield(1))

/** The action of [character] named [id]. */
fun actionOf(character: Character, id: KnownAction.Id): KnownAction = character.actions.single { it.id == id }

/** A weapon's attack, named by the weapon. */
fun swing(name: String) = KnownAction.Id.Wielded(srdItem(name))

/** A weapon's throw, named by the weapon. */
fun throwOf(name: String) = KnownAction.Id.Thrown(srdItem(name))

/** Each damage of [action], rolled once on the seed roll-0 with [abilities], as type total:dice drawn. */
fun rolled(action: KnownAction, abilities: AbilityScores): List<String> = action.attack.damage.map { damage ->
    val dice = SeededDice(RngState.fromSeed("roll-0"))
    val total = damage.amount.roll(FakeNumbers(abilities = abilities), dice, times = 1)
    "${damage.type} $total:" + dice.rolls.joinToString(",") { "d${it.below}" }
}
