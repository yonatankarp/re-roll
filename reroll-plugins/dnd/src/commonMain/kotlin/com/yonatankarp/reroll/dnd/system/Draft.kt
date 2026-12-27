package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Species

/**
 * What a sheet is asked to hold: each part given is kept while the rules allow it, and each left out is filled with
 * the recommendation as the sheet is completed; the name typed is kept whatever else changes.
 */
internal data class Draft(
    val characterClass: CharacterClass? = null,
    val species: Species? = null,
    val background: Background? = null,
    val base: AbilityScores? = null,
    val increase: Map<Ability, Int>? = null,
    val picks: Map<String, List<Pick>> = emptyMap(),
    val originPicks: Map<String, List<OriginPick>> = emptyMap(),
    val name: String? = null,
)
