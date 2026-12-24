package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

// What a monster's Legendary Actions spend, and their coming back.

/** The pool a monster counts the Legendary Actions it took since its own turn started in. */
val LEGENDARY: Actor.Resource = Actor.Resource.of("legendary")

/**
 * The pool a monster counts its uses of the legendary option printed at [place] in (the first being 0), so the log tells
 * which option each Legendary Action was, and one taken only once between two of its own turns is held to one.
 */
fun legendaryOption(place: Int): Actor.Resource = Actor.Resource.of("$LEGENDARY_OPTION$place")

private const val LEGENDARY_OPTION = "legendary:"

/**
 * The name of [this] monster's legendary option whose uses [resource] counts, as [legendaryOption] names its pool;
 * null for any other resource, an option told, or a character.
 */
fun Actor.legendaryOptionNamed(resource: Actor.Resource, rulebook: Rulebook): String? {
    val place = when (resource) {
        is Actor.Resource.Pool -> resource.toString().removePrefix(LEGENDARY_OPTION).takeIf { it != resource.toString() }?.toIntOrNull()
        Actor.Resource.HitDice, is Actor.Resource.SpellSlot -> null
    } ?: return null
    if (build != null) return null
    return (statBlock(rulebook).legendary?.options?.getOrNull(place) as? Monster.Legendary.Option.Attack)?.name
}

/**
 * Everything [this] monster spent on Legendary Actions given back as its own turn starts: its [LEGENDARY] pool and the
 * pool of each option it took, each that has a use spent, in that order. Nothing for a character, or a monster that
 * printed no Legendary Actions that play.
 *
 * shortcut: uses spent in a fight the monster leaves stay spent into the next until its first turn there, though its
 * turns between would give them back; weaker than printed, upgrade if a fight ever opens on a legendary action.
 */
internal fun Actor.legendaryRestored(rulebook: Rulebook): List<DndEvent> {
    if (build != null) return emptyList()
    val legendary = statBlock(rulebook).legendary ?: return emptyList()
    val pools = listOf(LEGENDARY) + legendary.options.indices.map(::legendaryOption)
    return pools.filter { spent[it] > 0 }.map { DndEvent.ResourceRestored(id, it, DndEvent.ResourceRestored.Restoring.All) }
}
