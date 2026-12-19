package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Icon

/** The picture on each class's tile, by the class's name. */
private val CLASS_PICTURES = mapOf(
    "barbarian" to Icon.Axe,
    "bard" to Icon.Lute,
    "cleric" to Icon.Sun,
    "druid" to Icon.Sprout,
    "fighter" to Icon.CrossedSwords,
    "monk" to Icon.Lotus,
    "paladin" to Icon.Helm,
    "ranger" to Icon.Bow,
    "rogue" to Icon.Dagger,
    "sorcerer" to Icon.Spiral,
    "warlock" to Icon.Eye,
    "wizard" to Icon.PointedHat,
)

/** The picture on each species' tile, by the species' name. */
private val SPECIES_PICTURES = mapOf(
    "aasimar" to Icon.Wing,
    "dragonborn" to Icon.DragonHead,
    "dwarf" to Icon.Beard,
    "elf" to Icon.Leaf,
    "gnome" to Icon.Mushroom,
    "goliath" to Icon.StandingStone,
    "halfling" to Icon.Clover,
    "human" to Icon.Laurel,
    "orc" to Icon.Tusks,
    "tiefling" to Icon.Horns,
)

/** The picture of a class by its [name]; none for a class with none drawn. */
internal fun classPicture(name: String): Icon? = CLASS_PICTURES[name]

/** The picture of a species by its [name]; none for a species with none drawn. */
internal fun speciesPicture(name: String): Icon? = SPECIES_PICTURES[name]

