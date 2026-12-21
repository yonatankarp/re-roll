package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.view.words.words

/** One line on how each class plays, for newcomers, by the class's name. */
private val PITCHES = mapOf(
    "barbarian" to "Shrugs off blows and hits back twice as hard.",
    "bard" to "Cheers friends on, talks foes down, and knows a spell for it.",
    "cleric" to "Heals the party and smites whatever threatens it.",
    "druid" to "Calls on nature's magic, and heals in a pinch.",
    "fighter" to "Tough, armored, and good with every weapon.",
    "monk" to "Quick fists and quicker feet.",
    "paladin" to "A holy knight who guards friends and smites foes.",
    "ranger" to "Strikes from afar and never loses a trail.",
    "rogue" to "Sneaks, picks locks, and strikes where it hurts.",
    "sorcerer" to "Born with magic, and blasts foes with it.",
    "warlock" to "Bargained for power, and hurls it from afar.",
    "wizard" to "Studied a spell for every problem.",
)

/** How [characterClass] plays in one line; for a class with none written, the abilities it relies on. */
internal fun pitchOf(characterClass: CharacterClass): String =
    PITCHES[characterClass.id.content.name] ?: "Relies on ${characterClass.primaryAbilities.joinToString(" or ") { it.words }}."
