package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads

/**
 * A `modifier` effect: its modifier as [modifier] reads it, given how long it lasts, which says nothing for a duration it
 * does not last for. That duration, and any other key but those its caller [reads] itself, is told, and the effect does
 * not play.
 */
internal fun <T> Keys.modifierEffect(modifier: Reads<(Lasts) -> T?>, vararg reads: String): T? {
    val given = required("modifier", modifier)
    val lasts = optional("duration", LASTS)
    val other = tells { notPlayed(*KnownKeys.modifierEffect.without(*reads)) }
    if (!has("duration")) tellWhole("modifier")
    return if (given != null && lasts != null && !other) given(lasts) ?: tellAt("duration", "duration") else null
}
