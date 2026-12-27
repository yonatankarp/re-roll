package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Options of the decision waited on, gathered under a [title], none for a plain list such as a story's choices, in
 * the order they are drawn, with a short [note] on the group in the rule system's own words, such as "2 slots", or none.
 * The [choices] are kept as they are now whatever becomes of the list given.
 */
@ConsistentCopyVisibility
data class ChoiceGroup private constructor(val title: String?, val choices: List<Choice>, val note: String?) {
    /**
     * The option [option] as the player reads it: its [label], and its small print, such as a price, when it has some.
     * A fight action's numbers are its [figures], worked out by the rule system, and then left out of the [detail];
     * any other option has none. How likely it is to go the player's way ([band]), where the rule system tells it, as a
     * DM would say it, never the number behind the screen; none where it tells none.
     */
    data class Choice(
        val option: Option.Id,
        val label: String,
        val detail: String?,
        val figures: Figures? = null,
        val band: Band? = null,
    ) {
        /** How likely an option is to go the player's way, which the UI writes out: likely, even odds, or a long shot. */
        enum class Band {
            Likely,
            EvenOdds,
            LongShot,
        }

        /**
         * The columns of a fight row: the action's [name] without its target, how far it [reach]es, how it lands
         * ([odds]), and what it does ([effect]), each in the rule system's own words, or null where it has none; and
         * whom or how it is aimed ([aim]), "Goblin Chief (unhurt)" or "lowest HP first", where another row of the turn
         * has the same name, else null.
         */
        data class Figures(
            val name: String,
            val reach: String? = null,
            val odds: Odds? = null,
            val effect: String? = null,
            val aim: String? = null,
        )

        /** How an action lands, which the UI writes out: "+4", or "DC 13 Dex". */
        sealed interface Odds {
            /** A roll to hit with [value] added. */
            data class Bonus(val value: Int) : Odds

            /** A save against [dc], of the ability the rule system calls [ability], as "Dex". */
            data class Save(val dc: Int, val ability: String) : Odds
        }
    }

    companion object {
        operator fun invoke(title: String?, choices: List<Choice>, note: String? = null): ChoiceGroup =
            ChoiceGroup(title, choices.toList(), note)
    }
}
