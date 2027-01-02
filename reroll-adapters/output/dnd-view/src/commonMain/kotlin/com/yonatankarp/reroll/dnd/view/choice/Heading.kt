package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.system.TurnChoice

/**
 * The heading a turn's option is drawn under: attacks first, the other actions and spells by level between, cantrips
 * first among them, and the rest last.
 */
internal class Heading private constructor(val title: String, private val rank: Int) : Comparable<Heading> {
    override fun compareTo(other: Heading): Int = compareValuesBy(this, other, { it.rank }, { it.title != CANTRIPS }, { it.title })

    override fun equals(other: Any?): Boolean = other is Heading && other.title == title

    override fun hashCode(): Int = title.hashCode()

    companion object {
        private const val CANTRIPS = "Cantrips"
        private val ATTACKS = Heading("Attacks", 0)
        private val ACTIONS = Heading("Actions", 1)
        private val ITEMS = Heading("Items", 1)
        private val OTHER = Heading("Other", 2)

        private fun ofSpell(level: Spell.Level): Heading =
            if (level.isCantrip) Heading(CANTRIPS, 1) else Heading("Level ${level.value} spells", 1)

        /** Where [choice] goes, given the [level] of each spell the creature knows. */
        fun of(choice: TurnChoice, level: (Spell.Id) -> Spell.Level): Heading = when (choice) {
            is TurnChoice.OffHand, is TurnChoice.Smash -> ATTACKS
            is TurnChoice.Use -> when (val action = choice.action) {
                is KnownAction.Id.Cast -> ofSpell(level(action.spell))
                is KnownAction.Id.Printed, is KnownAction.Id.Wielded, is KnownAction.Id.Thrown,
                KnownAction.Id.UnarmedStrike,
                -> ATTACKS
            }
            is TurnChoice.Cast -> ofSpell(level(choice.spell))
            is TurnChoice.MoveMark -> ofSpell(level(choice.spell))
            is TurnChoice.Drink, is TurnChoice.Read, is TurnChoice.UseItem -> ITEMS
            is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
            is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.Study, is TurnChoice.HelpAttack,
            is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Stabilise, is TurnChoice.Grapple,
            is TurnChoice.Shove, is TurnChoice.Escape,
            -> ACTIONS
            // Forcing a door takes the action; opening or shutting one is free, as picking something up is.
            is TurnChoice.Door -> when (choice.how) {
                TurnChoice.Door.How.Force -> ACTIONS
                TurnChoice.Door.How.Open, TurnChoice.Door.How.Close -> OTHER
            }
            is TurnChoice.UseFeature, is TurnChoice.Extend, TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move,
            is TurnChoice.PickUp, is TurnChoice.Flee,
            -> OTHER
        }

        /** The spell [choice] casts, which puts it under its level's heading; null for a choice that casts none. */
        fun spellOf(choice: TurnChoice): Spell.Id? = when (choice) {
            is TurnChoice.Use -> (choice.action as? KnownAction.Id.Cast)?.spell
            is TurnChoice.Cast -> choice.spell
            is TurnChoice.MoveMark -> choice.spell
            is TurnChoice.OffHand, is TurnChoice.Smash, is TurnChoice.Drink, is TurnChoice.Read, is TurnChoice.UseItem, is TurnChoice.StandUp, is TurnChoice.Dash,
            is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
            is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
            is TurnChoice.Stabilise, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.UseFeature,
            is TurnChoice.Extend, TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Flee,
            -> null
        }

        /** Whether [choice] is one of the creature's own actions, which a turn is grouped by. */
        fun isAction(choice: TurnChoice): Boolean = when (choice) {
            is TurnChoice.Use, is TurnChoice.Cast, is TurnChoice.MoveMark, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.Drink,
            is TurnChoice.Read, is TurnChoice.UseItem, is TurnChoice.Smash,
            -> true
            TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
            is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
            is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
            is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Grapple, is TurnChoice.Shove,
            is TurnChoice.Escape, is TurnChoice.OffHand, is TurnChoice.Flee,
            -> false
        }
    }
}
