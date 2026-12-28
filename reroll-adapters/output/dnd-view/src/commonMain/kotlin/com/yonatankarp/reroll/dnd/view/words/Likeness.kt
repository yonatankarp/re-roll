package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.state.Actor

/**
 * The picture [actor] is shown by, on its sheet and as its token on the board alike: its pregen's portrait, else its
 * monster's token, else the picture the content shows a hero of its first class and its species by; none where the
 * content has none of them.
 */
internal fun ContentWords.likenessOf(actor: Actor): PicturePath? =
    actor.pregen?.let { portrait(it.content) }
        ?: actor.monster?.let { token(it.content) }
        ?: actor.build?.let { build -> build.levels.firstOrNull()?.let { classPicture(it.characterClass.id.content, build.species.id) } }
