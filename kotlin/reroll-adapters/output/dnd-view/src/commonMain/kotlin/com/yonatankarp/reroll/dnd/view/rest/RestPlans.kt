package com.yonatankarp.reroll.dnd.view.rest

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.dnd.rest.longRestWait
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.RestStanding
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.restPreview
import com.yonatankarp.reroll.dnd.system.restsBetweenChoices
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.dnd.rest.Rest as DndRest

/**
 * The rests a scene offers as the camp shows them in full, in the words for where the rules say each living member of
 * the party, the player first, stands: a Short Rest by its hour and the Hit Points and Hit Dice each rests with; a Long
 * Rest by its eight hours, after the hours the party first waits, and the Hit Points, Hit Dice and spell slots, for a
 * member that has some, each comes back to. None for an option that is not a rest offered at [DndState].
 */
internal class RestPlans(private val rulebook: Rulebook, private val names: Names) {
    fun of(option: Option.Id, state: DndState): Rest? {
        val offered = state.restsBetweenChoices().firstOrNull { it.offered.id == option } ?: return null
        val rest = KINDS.firstOrNull { it.first == offered.effect }?.second ?: return null
        val standings = state.restPreview(rest, rulebook)
        return when (rest) {
            DndRest.Short -> Rest(SHORT, hours(rest.hours), Icon.ShortRest, standings.map { short(it, state) })
            DndRest.Long -> {
                val wait = longRestWait(state.sinceLongRest)
                val hours = if (wait > 0) "wait ${hours(wait)}, then ${rest.hours}" else hours(rest.hours)
                Rest(LONG, hours, Icon.LongRest, standings.map { long(it, state) })
            }
        }
    }

    /** "Ash, 14 of 20 HP and 2 of 2 Hit Dice (d10)": what a member rests with. */
    private fun short(standing: RestStanding, state: DndState): String =
        "${names.of(standing.member, state)}, ${of(standing.hp)} HP and ${hitDice(standing)}"

    /** "Wren, back to 15 HP, 3 of 3 Hit Dice (d6) and 3 of 3 spell slots": what a member comes back to. */
    private fun long(standing: RestStanding, state: DndState): String {
        val back = listOfNotNull(
            "${standing.hp.left} HP",
            hitDice(standing),
            standing.spellSlots.takeIf { it.most > 0 }?.let { "${of(it)} spell slots" },
        )
        return "${names.of(standing.member, state)}, back to ${back.dropLast(1).joinToString(", ")} and ${back.last()}"
    }

    private fun hitDice(standing: RestStanding): String =
        "${of(standing.hitDice)} Hit Dice (${standing.dice.map { "d${it.die.sides}" }.distinct().joinToString(" and ")})"

    private fun of(left: RestStanding.Left) = "${left.left} of ${left.most}"

    private fun hours(count: Int) = "$count hour${if (count == 1) "" else "s"}"

    private companion object {
        const val SHORT = "Short rest"
        const val LONG = "Long rest"

        /** The rest each rest's effect takes. */
        val KINDS = listOf(DndEffect.ShortRest to DndRest.Short, DndEffect.LongRest to DndRest.Long)
    }
}
