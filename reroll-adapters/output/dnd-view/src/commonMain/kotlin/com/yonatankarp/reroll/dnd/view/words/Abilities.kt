package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill

/** A skill as the player reads it: "Sleight of Hand". */
internal val Skill.words: String
    get() = when (this) {
        Skill.Acrobatics -> "Acrobatics"
        Skill.AnimalHandling -> "Animal Handling"
        Skill.Arcana -> "Arcana"
        Skill.Athletics -> "Athletics"
        Skill.Deception -> "Deception"
        Skill.History -> "History"
        Skill.Insight -> "Insight"
        Skill.Intimidation -> "Intimidation"
        Skill.Investigation -> "Investigation"
        Skill.Medicine -> "Medicine"
        Skill.Nature -> "Nature"
        Skill.Perception -> "Perception"
        Skill.Performance -> "Performance"
        Skill.Persuasion -> "Persuasion"
        Skill.Religion -> "Religion"
        Skill.SleightOfHand -> "Sleight of Hand"
        Skill.Stealth -> "Stealth"
        Skill.Survival -> "Survival"
    }

/** An ability by its three letters, as a score or an increase shows it: "STR". */
internal val Ability.short: String
    get() = when (this) {
        Ability.Strength -> "STR"
        Ability.Dexterity -> "DEX"
        Ability.Constitution -> "CON"
        Ability.Intelligence -> "INT"
        Ability.Wisdom -> "WIS"
        Ability.Charisma -> "CHA"
    }

/** An ability by its three letters as a save's odds give it: "Dex". */
internal val Ability.brief: String get() = short.lowercase().replaceFirstChar(Char::uppercaseChar)

/** An ability by its name, as a check of it is told: "Strength". */
internal val Ability.words: String
    get() = when (this) {
        Ability.Strength -> "Strength"
        Ability.Dexterity -> "Dexterity"
        Ability.Constitution -> "Constitution"
        Ability.Intelligence -> "Intelligence"
        Ability.Wisdom -> "Wisdom"
        Ability.Charisma -> "Charisma"
    }
