package com.yonatankarp.reroll.dnd.spellcasting

/**
 * A spell on a class's list that the rules don't cast yet: learned, it stays on the character for the story and is
 * never cast. Its content still says whether it [acts], doing something in a fight or between fights, or only tells.
 */
data class StorySpell(override val id: Spell.Id, override val level: Spell.Level, override val acts: Boolean) : ListedSpell
