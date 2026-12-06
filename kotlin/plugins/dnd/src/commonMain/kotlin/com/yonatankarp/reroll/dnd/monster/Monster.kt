package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A stat block: its printed Armor Class, Hit Points, ability scores and proficiency bonus, and its actions, each an
 * attack, in the order printed.
 */
class Monster(
    val id: Id,
    private val armorClass: Int,
    private val hp: Int,
    private val abilities: AbilityScores,
    private val proficiency: Int,
    actions: List<Attack>,
) {
    private val actions: List<Attack> = actions.toList()

    init {
        require(hp >= 1) { "A monster has at least 1 Hit Point, not $hp" }
    }

    /**
     * Its numbers from the stat block alone. The Armor Class is the better of the printed one and 10 plus the
     * Dexterity modifier, since a monster wears no armour the rules know of; each action is known by its place.
     */
    fun stats(): Stats = Stats(
        abilities = abilities,
        proficiency = proficiency,
        maxHp = hp,
        armorClass = maxOf(armorClass, UNARMORED + abilities[Ability.Dexterity].modifier),
        actions = actions.mapIndexed { index, attack -> KnownAction(KnownAction.Id.Printed(index), attack) },
    )

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }
}

private const val UNARMORED = 10
