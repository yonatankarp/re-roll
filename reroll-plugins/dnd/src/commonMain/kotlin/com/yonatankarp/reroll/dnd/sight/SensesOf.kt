package com.yonatankarp.reroll.dnd.sight

import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.state.Actor

/** Where sight learns how far each creature sees without light. */
interface SensesOf {
    /** How far [actor] sees without light. */
    fun sensesOf(actor: Actor): Senses
}
