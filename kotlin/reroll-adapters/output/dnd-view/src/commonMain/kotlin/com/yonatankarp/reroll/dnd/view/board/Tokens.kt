package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.view.words.ContentWords

/**
 * The picture [actor]'s token is drawn with, as the content draws it: its pregen's portrait, else its monster's token;
 * none for a hero built on the sheet.
 */
internal fun ContentWords.tokenOf(actor: Actor): PicturePath? =
    actor.pregen?.let { portrait(it.content) } ?: actor.monster?.let { token(it.content) }

/**
 * The kind of creature [actor] is as the party first sees it: its monster's name and token picture; none for a
 * character, or a monster the content names or draws none for.
 */
internal fun ContentWords.kindOf(actor: Actor): Combat.Fighter.Kind? {
    val monster = actor.monster?.content ?: return null
    val picture = token(monster) ?: return null
    return name(monster)?.let { Combat.Fighter.Kind(it, picture) }
}
