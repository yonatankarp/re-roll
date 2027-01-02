package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.feature.Passive

/** Whether [this] character is proficient in saving throws of [ability], by its first class or a feature, as Slippery Mind. */
fun CharacterBuild.isProficientInSavesOf(ability: Ability): Boolean =
    ability in savingThrows || passives.any { it is Passive.SaveProficiency && ability in it.abilities }
