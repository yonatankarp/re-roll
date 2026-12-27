package com.yonatankarp.reroll.dnd.ability

/** The eighteen skills, each with the ability a check with it uses. */
enum class Skill(val ability: Ability) {
    Acrobatics(Ability.Dexterity),
    AnimalHandling(Ability.Wisdom),
    Arcana(Ability.Intelligence),
    Athletics(Ability.Strength),
    Deception(Ability.Charisma),
    History(Ability.Intelligence),
    Insight(Ability.Wisdom),
    Intimidation(Ability.Charisma),
    Investigation(Ability.Intelligence),
    Medicine(Ability.Wisdom),
    Nature(Ability.Intelligence),
    Perception(Ability.Wisdom),
    Performance(Ability.Charisma),
    Persuasion(Ability.Charisma),
    Religion(Ability.Intelligence),
    SleightOfHand(Ability.Dexterity),
    Stealth(Ability.Dexterity),
    Survival(Ability.Wisdom),
}
