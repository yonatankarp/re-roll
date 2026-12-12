package com.yonatankarp.reroll.dnd.view.rest

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.dnd.rest.longRestWait
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.system.restsBetweenChoices
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.dnd.rest.Rest as DndRest

/**
 * The rests a scene offers as the camp shows them in full: a Short Rest by its hour and the Hit Points and Hit Dice each
 * living member of the party, the player first, rests with; a Long Rest by its eight hours, after the hours the party
 * first waits, and the Hit Points each comes back to, with every spell slot of a member that has some. None for an
 * option that is not a rest offered at [DndState].
 */
internal class RestPlans(private val rulebook: Rulebook, private val names: Names) {
    fun of(option: Option.Id, state: DndState): Rest? {
        val offered = state.restsBetweenChoices().firstOrNull { it.offered.id == option } ?: return null
        val rest = KINDS.firstOrNull { it.first == offered.effect }?.second ?: return null
        val members = (listOfNotNull(state.actors[ActorId.PLAYER]) + state.actors.values.filter { it.id != ActorId.PLAYER })
            .filter { it.side == Actor.Side.Party && !it.isDead && it.build != null }
        return when (rest) {
            DndRest.Short -> Rest(SHORT, hours(rest.hours), Icon.ShortRest, members.map { short(it, state) })
            DndRest.Long -> {
                val wait = longRestWait(state.sinceLongRest)
                val hours = if (wait > 0) "wait ${hours(wait)}, then ${rest.hours}" else hours(rest.hours)
                Rest(LONG, hours, Icon.LongRest, members.map { long(it, state) })
            }
        }
    }

    /** "Ash, 14 of 20 HP and 2 of 2 Hit Dice (d10)": what a member rests with. */
    private fun short(member: Actor, state: DndState): String {
        val build = checkNotNull(member.build)
        val left = build.hitDice.size - member.spent[Actor.Resource.HitDice]
        val dice = build.hitDice.map { "d${it.die.sides}" }.distinct().joinToString(" and ")
        return "${names.of(member.id, state)}, ${member.hp} of ${member.maxHp(rulebook)} HP and $left of ${build.hitDice.size} Hit Dice ($dice)"
    }

    /** "Wren, back to 15 HP and 3 of 3 spell slots": what a member comes back to. */
    private fun long(member: Actor, state: DndState): String {
        val slots = checkNotNull(member.build).spellSlots.counts.sum()
        val spells = if (slots > 0) " and $slots of $slots spell slots" else ""
        return "${names.of(member.id, state)}, back to ${member.maxHp(rulebook)} HP$spells"
    }

    private fun hours(count: Int) = "$count hour${if (count == 1) "" else "s"}"

    private companion object {
        const val SHORT = "Short rest"
        const val LONG = "Long rest"

        /** The rest each rest's effect takes. */
        val KINDS = listOf(DndEffect.ShortRest to DndRest.Short, DndEffect.LongRest to DndRest.Long)
    }
}
