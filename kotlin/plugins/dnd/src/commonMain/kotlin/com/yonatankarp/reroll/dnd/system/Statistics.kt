package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Character
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId

// A creature's numbers in play: a character's from its build and the gear at hand, a monster's from its stat block.

/** What this creature has at hand: what it carries, less one copy for each item stowed. */
private fun Actor.atHand(): List<ContentId> {
    val atHand = inventory.items.toMutableList()
    inventory.stowed.forEach { atHand.remove(it) }
    return atHand
}

/** The armour this creature wears: the armour among what it has at hand. */
internal fun Actor.armourWorn(rulebook: Rulebook): List<Armor> = atHand().mapNotNull(rulebook::armor)

/** The character it plays, with the weapons, armour and shields it has at hand; null for a creature with no build. */
private fun Actor.character(rulebook: Rulebook): Character? = build?.let { build ->
    Character(
        build,
        atHand().mapNotNull { item ->
            rulebook.weapon(item)?.let { Character.Equipped.Wielded(item, it) }
                ?: rulebook.armor(item)?.let { Character.Equipped.Worn(it) }
                ?: rulebook.shield(item)?.let { Character.Equipped.Held(it) }
        },
    )
}

/** Its stat block: it has no character, so it is a monster. */
internal fun Actor.statBlock(rulebook: Rulebook): Monster {
    val statBlock = checkNotNull(monster) { "${id.value} is neither a character nor a monster" }
    return checkNotNull(rulebook.monster(statBlock)) { "No stat block for $statBlock" }
}

/** The actions it knows: its character's with its gear at hand, or its stat block's. */
internal fun Actor.knownActions(rulebook: Rulebook): List<KnownAction> =
    character(rulebook)?.actions ?: statBlock(rulebook).stats().actions

/** Its Armor Class: its character's in its gear at hand, or its stat block's. */
internal fun Actor.armorClass(rulebook: Rulebook): Int =
    character(rulebook)?.armorClass ?: statBlock(rulebook).stats().armorClass

/** The lowest d20 its attack rolls land as Critical Hits on: a 20, or less with a feature such as Improved Critical. */
internal val Actor.criticalFrom: D20Face
    get() = build?.passives.orEmpty().mapNotNull { passive ->
        when (passive) {
            is Passive.CriticalRange -> passive.from
            is Passive.ArmorClassInArmor, Passive.ProficiencyToInitiative -> null
        }
    }.fold(D20Face.TWENTY) { lowest, from -> minOf(lowest, from) }
