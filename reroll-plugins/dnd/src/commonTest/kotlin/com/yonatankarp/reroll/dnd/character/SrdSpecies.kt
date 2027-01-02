package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT

// The species of plugins/rules/srd52 (species/*.yaml, features/core.yaml, features/species.yaml) beyond the human, the
// halfling and the orc, as far as the rules read them: their speed, the Darkvision, Resistances, Speed and Hit Points
// their traits give, and the choices they ask as a character of them is made, the options of each in the order listed.

/** A species' trait or a trait's option, under [name], doing [passives] all the time. */
private fun trait(name: String, label: String, vararg passives: Passive) =
    Feature(featureId(name), label, passives.toList(), null, emptyList())

/** Intelligence, Wisdom or Charisma, as an elf, a gnome and a tiefling choose for their traits' spells. */
private val MENTAL_SPELLCASTING = OriginChoice.SpellAbility("spellcasting", listOf(Intelligence, Wisdom, Charisma))

val RED_DRAGON_ANCESTRY =
    trait("dragonborn-red-dragon-ancestry", "Red Dragon Ancestry", Passive.Resistance(DamageType.Fire))

/** A dragonborn, who sees 60 feet in the dark and chooses one of ten ancestries, each resisting its damage. */
val DRAGONBORN = Species(
    srdSpecies("dragonborn"),
    30,
    listOf(trait("dragonborn-darkvision", "Darkvision", Passive.Darkvision(60))),
    listOf(
        OriginChoice.Lineage(
            "draconic-ancestry",
            listOf(
                trait("dragonborn-black-dragon-ancestry", "Black Dragon Ancestry", Passive.Resistance(DamageType.Acid)),
                trait("dragonborn-blue-dragon-ancestry", "Blue Dragon Ancestry", Passive.Resistance(DamageType.Lightning)),
                trait("dragonborn-brass-dragon-ancestry", "Brass Dragon Ancestry", Passive.Resistance(DamageType.Fire)),
                trait(
                    "dragonborn-bronze-dragon-ancestry", "Bronze Dragon Ancestry", Passive.Resistance(DamageType.Lightning),
                ),
                trait("dragonborn-copper-dragon-ancestry", "Copper Dragon Ancestry", Passive.Resistance(DamageType.Acid)),
                trait("dragonborn-gold-dragon-ancestry", "Gold Dragon Ancestry", Passive.Resistance(DamageType.Fire)),
                trait("dragonborn-green-dragon-ancestry", "Green Dragon Ancestry", Passive.Resistance(DamageType.Poison)),
                RED_DRAGON_ANCESTRY,
                trait("dragonborn-silver-dragon-ancestry", "Silver Dragon Ancestry", Passive.Resistance(DamageType.Cold)),
                trait("dragonborn-white-dragon-ancestry", "White Dragon Ancestry", Passive.Resistance(DamageType.Cold)),
            ),
        ),
    ),
    size = Size.Medium,
)

/** A dwarf, who sees 120 feet in the dark, resists Poison, has a Hit Point more at each level and chooses nothing. */
val DWARF = Species(
    srdSpecies("dwarf"),
    30,
    listOf(
        trait(
            "dwarf-traits", "Dwarf Traits", Passive.Darkvision(120), Passive.Resistance(DamageType.Poison),
            Passive.HitPointPerLevel,
        ),
    ),
    size = Size.Medium,
)

/** The drow's lineage, which sees 120 feet in the dark. */
val DROW = trait("elf-drow-lineage", "Drow", Passive.Darkvision(120))
val HIGH_ELF = trait("elf-high-elf-lineage", "High Elf")

/** The wood elf's lineage, which walks 5 feet more. */
val WOOD_ELF = trait("elf-wood-elf-lineage", "Wood Elf", Passive.SpeedBonus(5))

/**
 * An elf, who sees 60 feet in the dark, and chooses its lineage, a skill of Keen Senses, then the ability its
 * lineage's spells are cast with.
 */
val ELF = Species(
    srdSpecies("elf"),
    30,
    listOf(trait("elf-traits", "Elf Traits", Passive.Darkvision(60))),
    listOf(
        OriginChoice.Lineage("elven-lineage", listOf(DROW, HIGH_ELF, WOOD_ELF)),
        OriginChoice.Skills("keen-senses", 1, listOf(Skill.Insight, Skill.Perception, Skill.Survival)),
        MENTAL_SPELLCASTING,
    ),
    size = Size.Medium,
)

val FOREST_GNOME = trait("gnome-forest-gnome-lineage", "Forest Gnome")

/** A gnome, who sees 60 feet in the dark, has Advantage on Intelligence, Wisdom and Charisma saves, and chooses its lineage, then the ability its lineage's spells are cast with. */
val GNOME = Species(
    srdSpecies("gnome"),
    30,
    listOf(
        trait("gnome-darkvision", "Darkvision", Passive.Darkvision(60)),
        trait("gnome-gnomish-cunning", "Gnomish Cunning", Passive.SaveAdvantage(setOf(Intelligence, Wisdom, Charisma), unlessIncapacitated = false)),
    ),
    listOf(OriginChoice.Lineage("gnomish-lineage", listOf(FOREST_GNOME, trait("gnome-rock-gnome-lineage", "Rock Gnome"))), MENTAL_SPELLCASTING),
    size = Size.Small,
)

val FIRE_GIANT_ANCESTRY = trait(
    "goliath-fire-giant-ancestry", "Fire’s Burn",
    Passive.HitRider(Pool.of("giant-ancestry"), listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D10), DamageType.Fire)), null, 120),
)

/** A goliath, who walks 35 feet and chooses one of six giant ancestries. */
val GOLIATH = Species(
    srdSpecies("goliath"),
    35,
    choices = listOf(
        OriginChoice.Lineage(
            "giant-ancestry",
            listOf(
                trait("goliath-cloud-giant-ancestry", "Cloud’s Jaunt"),
                FIRE_GIANT_ANCESTRY,
                trait(
                    "goliath-frost-giant-ancestry", "Frost’s Chill",
                    Passive.HitRider(Pool.of("giant-ancestry"), listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D6), DamageType.Cold), Passive.HitRider.Does.Slowed), null, 120),
                ),
                trait(
                    "goliath-hill-giant-ancestry", "Hill’s Tumble",
                    Passive.HitRider(Pool.of("giant-ancestry"), listOf(Passive.HitRider.Does.Prone), Size.Large, 120),
                ),
                trait("goliath-stone-giant-ancestry", "Stone’s Endurance"),
                trait(
                    "goliath-storm-giant-ancestry", "Storm’s Thunder",
                    Passive.StrikeBack(Pool.of("giant-ancestry"), 60, seen = false, Passive.StrikeBack.Does.Damage(DiceExpression(1, Die.D8), DamageType.Thunder)),
                ),
            ),
        ),
    ),
    size = Size.Medium,
)

/** The chthonic legacy, which resists Necrotic damage. */
val CHTHONIC_LEGACY = trait("tiefling-chthonic-legacy", "Chthonic", Passive.Resistance(DamageType.Necrotic))

/** The infernal legacy, which resists Fire damage and whose Fire Bolt its tiefling knows; its other spells aren't played. */
val INFERNAL_LEGACY = trait(
    "tiefling-infernal-legacy", "Infernal", Passive.PreparedSpells(listOf(FIRE_BOLT)), Passive.Resistance(DamageType.Fire),
)

/**
 * A tiefling, who sees 60 feet in the dark, and chooses its legacy, then the ability its legacy's spells are cast
 * with.
 */
val TIEFLING = Species(
    srdSpecies("tiefling"),
    30,
    listOf(trait("tiefling-darkvision", "Darkvision", Passive.Darkvision(60))),
    listOf(
        OriginChoice.Lineage(
            "fiendish-legacy",
            listOf(
                trait("tiefling-abyssal-legacy", "Abyssal", Passive.Resistance(DamageType.Poison)),
                CHTHONIC_LEGACY,
                INFERNAL_LEGACY,
            ),
        ),
        MENTAL_SPELLCASTING,
    ),
    size = Size.Medium,
)
