package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The picture [actor]'s token is drawn with, as the content draws it: its pregen's portrait, else its monster's token;
 * none for a hero built on the sheet, or a fighter the content has borrow no picture from its monster.
 */
internal fun ContentWords.tokenOf(actor: Actor): PicturePath? =
    actor.pregen?.let { portrait(it.content) } ?: borrowedFrom(actor)?.let(::token)

/**
 * The kind of creature [actor] is as the party first sees it: its monster's name and token picture; none for a
 * character, a monster the content names or draws none for, or a fighter it has borrow no picture from its monster.
 */
internal fun ContentWords.kindOf(actor: Actor): Combat.Fighter.Kind? {
    val monster = borrowedFrom(actor) ?: return null
    val picture = token(monster) ?: return null
    return name(monster)?.let { Combat.Fighter.Kind(it, picture) }
}

// The monster whose picture [actor] shows: its own, unless the content has it borrow none.
private fun ContentWords.borrowedFrom(actor: Actor): ContentId? = actor.monster?.content?.takeUnless { borrowsNoPicture(actor.id) }
