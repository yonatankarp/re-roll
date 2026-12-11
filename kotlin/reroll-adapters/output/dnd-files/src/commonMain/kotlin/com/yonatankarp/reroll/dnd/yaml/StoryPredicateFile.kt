package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys

/**
 * The D&D predicate called [name], with [args] as written, or null when D&D has no such predicate. Each is a map of its
 * own keys and no other; gold is written in gold pieces.
 */
internal fun readStoryPredicate(name: String, args: Yaml): Decoded<DndPredicate>? = when (name) {
    "$DND:hasInspiration" -> storyPart(args, Keys.map { DndPredicate.HasInspiration })
    "$DND:hasGold" -> storyPart(args, Keys.map { required("atLeast", Gold.whole(least = 1))?.let(DndPredicate::HasGold) })
    // Whether the party understands a language, which the rules do not play yet.
    "$DND:understands" -> notPlayedPart(name)
    else -> null
}
