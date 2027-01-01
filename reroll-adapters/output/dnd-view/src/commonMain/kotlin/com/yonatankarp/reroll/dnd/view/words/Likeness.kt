package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The picture [actor] is shown by, on its sheet and as its token on the board alike: its pregen's portrait, else its
 * monster's token, unless the content has it borrow none, else the picture the content shows a hero of its first class
 * and its species by; each with the face the content gives in it; none where the content has none of them.
 */
internal fun ContentWords.likenessOf(actor: Actor): Likeness? =
    actor.pregen?.let { portrait(it.content) }
        ?: borrowedFrom(actor)?.let(::token)
        ?: actor.build?.let { build -> build.levels.firstOrNull()?.let { classPicture(it.characterClass.id.content, build.species.id) } }

/** The monster whose picture [actor] shows: its own, unless the content has it borrow none. */
internal fun ContentWords.borrowedFrom(actor: Actor): ContentId? = actor.monster?.content?.takeUnless { borrowsNoPicture(actor.id) }
