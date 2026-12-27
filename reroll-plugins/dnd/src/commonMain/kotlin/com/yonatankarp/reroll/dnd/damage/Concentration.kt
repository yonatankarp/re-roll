package com.yonatankarp.reroll.dnd.damage

/** The DC of the saving throw that keeps Concentration after taking [damage]: half of it, at least 10, at most 30. */
fun concentrationDc(damage: Int): Int = halved(damage).coerceIn(10, 30)
