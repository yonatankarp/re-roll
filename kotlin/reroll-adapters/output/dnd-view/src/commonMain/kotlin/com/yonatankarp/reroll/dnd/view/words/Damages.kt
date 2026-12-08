package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.damage.DamageType

/** A damage type as the player reads it after an amount: "piercing". */
internal val DamageType.words: String
    get() = name.lowercase()
