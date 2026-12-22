package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/**
 * A deliberate difference: a spell the rules mark for outside a fight on the spell alone is an action marked for a scene
 * (`outOfCombat: scene`, after its cost), kept for scenes between fights. [read] holds its actions itself or in its
 * "entry".
 */
internal fun markedForScene(read: Value.Mapping, spell: String): Value.Mapping {
    val entry = read["entry"] as? Value.Mapping
    val holder = entry ?: read
    val actions = holder.with(
        "actions" to Value.Sequence(
            holder.itemsAt("actions").map { action ->
                if (action !is Value.Mapping || action.textAt("name") != spell) return@map action
                val activation = action["activation"] as Value.Mapping
                action.with(
                    "activation" to Value.Mapping(
                        activation.entries.flatMap { entry -> listOfNotNull(entry, ("outOfCombat" to Value.Text("scene")).takeIf { entry.first == "cost" }) },
                    ),
                )
            },
        ),
    )
    return if (entry == null) actions else read.with("entry" to actions)
}
