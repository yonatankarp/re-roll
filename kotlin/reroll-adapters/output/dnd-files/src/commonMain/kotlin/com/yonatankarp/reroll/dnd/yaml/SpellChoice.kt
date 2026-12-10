package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * Spells a feature's pick asks for, as its file holds the choice: [count] of the [list] class's spells, or of any class's
 * where none is written, cantrips when [most] is level 0, else of levels 1 to [most], those with the Ritual tag only
 * where [ritual] says so. Its [id] tells it apart from the feature's other choices.
 */
class SpellChoice(override val id: String, val count: Int, val most: Spell.Level, val list: ContentId?, val ritual: Boolean) : VariantChoice
