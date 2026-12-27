package com.yonatankarp.reroll.dnd.ability

/** A creature's scores for a test: 10 in each ability unless the test says otherwise. */
fun abilityScores(
    strength: Int = 10,
    dexterity: Int = 10,
    constitution: Int = 10,
    intelligence: Int = 10,
    wisdom: Int = 10,
    charisma: Int = 10,
) = AbilityScores(
    strength = Ability.Score.of(strength),
    dexterity = Ability.Score.of(dexterity),
    constitution = Ability.Score.of(constitution),
    intelligence = Ability.Score.of(intelligence),
    wisdom = Ability.Score.of(wisdom),
    charisma = Ability.Score.of(charisma),
)
