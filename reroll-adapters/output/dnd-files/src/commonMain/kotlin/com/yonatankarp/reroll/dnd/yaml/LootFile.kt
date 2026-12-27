package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** An item's id: a content id of the kind `item`. */
internal val itemId: Reads<ContentId> = { value, at, found ->
    Values.contentId(value, at, found)?.let { id ->
        id.takeIf { it.kind == ITEM } ?: null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
    }
}

/** What an encounter's party finds when it wins: `gold` in gold pieces, none unless written, and `items`. */
internal val loot: Reads<DndEncounter.Loot> = Keys.map {
    val gold = optional("gold", Gold.whole(least = 0)) ?: Coins.None.takeUnless { has("gold") }
    val items = optional("items", Values.list(itemId)) ?: emptyList<ContentId>().takeUnless { has("items") }
    if (gold != null && items != null) DndEncounter.Loot(gold, items) else null
}

/** Treasure a story hands the party: its loot, and `goldEach` more gold pieces for each living member. */
internal val treasure: Reads<DndEffect.Treasure> = Keys.map {
    val gold = optional("gold", Gold.whole(least = 0)) ?: Coins.None.takeUnless { has("gold") }
    val items = optional("items", Values.list(itemId)) ?: emptyList<ContentId>().takeUnless { has("items") }
    val goldEach = optional("goldEach", Gold.whole(least = 0)) ?: Coins.None.takeUnless { has("goldEach") }
    if (gold != null && items != null && goldEach != null) DndEffect.Treasure(gold, items, goldEach) else null
}

private const val ITEM = "item"
