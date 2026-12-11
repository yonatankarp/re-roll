package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// An ability score is 1 to 30.
private const val LOWEST_SCORE = 1
private const val HIGHEST_SCORE = 30

/** A score in each of the six abilities, each written under its short name, as `str: 15`, and each 1 to 30. */
internal val ABILITY_SCORES: Reads<AbilityScores> = Keys.map {
    val scores = Words.abilities.mapNotNull { (word, ability) ->
        required(word, Values.whole(least = LOWEST_SCORE, most = HIGHEST_SCORE))?.let { ability to Ability.Score.of(it) }
    }.toMap()
    if (scores.size == Ability.entries.size) {
        AbilityScores(
            scores.getValue(Ability.Strength),
            scores.getValue(Ability.Dexterity),
            scores.getValue(Ability.Constitution),
            scores.getValue(Ability.Intelligence),
            scores.getValue(Ability.Wisdom),
            scores.getValue(Ability.Charisma),
        )
    } else {
        null
    }
}
