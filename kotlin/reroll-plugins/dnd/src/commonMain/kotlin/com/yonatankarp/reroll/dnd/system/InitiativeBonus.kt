package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.Actor

/** What [this] character, built as [build], adds to its Initiative roll: its character's Initiative, 2 less for each level of Exhaustion. */
fun Actor.initiativeBonus(build: CharacterBuild): Int = build.initiative - exhaustion.d20Penalty
