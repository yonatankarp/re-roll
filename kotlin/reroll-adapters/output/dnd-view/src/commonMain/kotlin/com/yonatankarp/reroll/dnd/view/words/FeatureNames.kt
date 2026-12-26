package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.feature.Feature

/**
 * A feature's name, or the [shown] name of one of its uses, as [build]'s sheet shows it: as it is once usable, and
 * until the character level it starts at, with that level after it, "Large Form (from level 5)" (owner, #287).
 */
internal fun Feature.nameOn(build: CharacterBuild, shown: String = name): String =
    if (starts.value > build.level.value) "$shown (from level ${starts.value})" else shown
