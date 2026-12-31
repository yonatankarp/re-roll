package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.borrowedFrom

/**
 * The kind of creature [actor] is as the party first sees it: its monster's name and token picture; none for a
 * character, a monster the content names or draws none for, or a fighter it has borrow no picture from its monster.
 */
internal fun ContentWords.kindOf(actor: Actor): Combat.Fighter.Kind? {
    val monster = borrowedFrom(actor) ?: return null
    val picture = token(monster)?.path ?: return null
    return name(monster)?.let { Combat.Fighter.Kind(it, picture) }
}
