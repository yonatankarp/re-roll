package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What is made of each entry, by id, made once whether the rules play it or not, so what keeps an entry from playing is
 * found once however often it is named.
 */
internal class Made<T : Any> {
    private val made = mutableMapOf<ContentId, T?>()

    /** What is made of [id], by [make] the first time it is asked for. */
    fun of(id: ContentId, make: () -> T?): T? = if (id in made) made[id] else make().also { made[id] = it }
}
