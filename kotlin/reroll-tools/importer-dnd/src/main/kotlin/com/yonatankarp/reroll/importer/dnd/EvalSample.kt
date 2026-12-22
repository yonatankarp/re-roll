package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ImportSource
import com.yonatankarp.reroll.kernel.dice.Dice

/** The spells an evaluation compares the model's drafts with, each encoded by hand in the rules, by slug. */
internal val HAND_ENCODED = listOf("bless", "cure-wounds", "fire-bolt", "fireball", "healing-word", "magic-missile", "sacred-flame", "shield")

/** [size] slugs of the [sources] not encoded by hand, each drawn by [dice] from those left, or all of them where fewer. */
internal fun sampleOf(sources: List<ImportSource>, size: Int, dice: Dice): List<String> {
    val others = sources.filterNot { it.slug in HAND_ENCODED }.toMutableList()
    val sampled = mutableListOf<String>()
    while (sampled.size < size && others.isNotEmpty()) sampled += others.removeAt(dice.below(others.size)).slug
    return sampled
}
