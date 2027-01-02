package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.chargesLeft
import com.yonatankarp.reroll.dnd.view.words.Names

/**
 * What reading [choice] is called for [reader]: "Read Spell Scroll (Magic Missile)" for a scroll, and for a charged
 * item "Use Wand of Magic Missiles (2 of 7 charges)", the charges the copy cast from has left of its most.
 */
internal fun Names.readingWords(choice: TurnChoice.Read, reader: Actor?, rulebook: Rulebook): String {
    val most = rulebook.item(choice.scroll)?.charges?.most ?: return "Read ${nameOf(choice.scroll)}"
    val left = reader?.chargesLeft(choice.scroll, rulebook)?.getOrNull(choice.copy) ?: most
    return "Use ${nameOf(choice.scroll)} ($left of $most charges)"
}
