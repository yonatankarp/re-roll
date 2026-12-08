package com.yonatankarp.reroll.dnd.spellcasting

/**
 * A spell as a class's list offers it to learn: a [Spell] the rules cast, or a [StorySpell] they don't cast yet, which a
 * character may still learn for the story. Whether it [acts] is whether its content says it does something, which is
 * what a companion learns first.
 */
sealed interface ListedSpell {
    val id: Spell.Id
    val level: Spell.Level
    val acts: Boolean
}
