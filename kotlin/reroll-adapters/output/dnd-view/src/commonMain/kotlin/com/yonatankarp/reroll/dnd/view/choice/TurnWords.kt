package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId

/** The words for what [actor] can do with its turn at [state], each naming creatures and gear as the player knows them. */
internal class TurnWords(
    private val names: Names,
    private val actor: ActorId,
    private val state: DndState,
) {
    fun of(choice: TurnChoice): String = when (choice) {
        TurnChoice.Pass -> "End your turn"
        TurnChoice.DeathSave -> "Roll a death saving throw"
        is TurnChoice.Move -> "Move (${choice.feetLeft} ft left)"
        is TurnChoice.StandUp -> "Stand up (${choice.feet} ft of movement)"
        is TurnChoice.Dash -> tactic(Tactic.Dash, choice.spending, "${choice.feet} ft more this turn")
        is TurnChoice.Disengage -> tactic(Tactic.Disengage, choice.spending, "no Opportunity Attacks this turn")
        is TurnChoice.Dodge -> tactic(Tactic.Dodge, choice.spending, "attacks against you have Disadvantage")
        is TurnChoice.Hide -> tactic(Tactic.Hide, choice.spending, "Stealth, DC 15")
        TurnChoice.Search -> "Search for hidden foes (Perception)"
        is TurnChoice.LightUp -> "Light your ${choice.name} (Bonus Action)"
        TurnChoice.Douse -> "Put out your light (Utilize)"
        is TurnChoice.Study -> "Study ${name(choice.foe)} (${choice.skill.name})"
        is TurnChoice.HelpAttack -> "Help an ally attack ${name(choice.foe)}"
        is TurnChoice.HelpCheck -> "Help ${name(choice.ally)} with a check"
        is TurnChoice.Shake -> "Shake ${name(choice.ally)} out of it"
        is TurnChoice.BreakFree -> "Break free (${choice.skill.ability.words} (${choice.skill.words}), DC ${choice.dc.value})"
        is TurnChoice.Stabilise -> "Stabilize ${name(choice.ally)} (Medicine, DC 10)"
        is TurnChoice.PickUp -> "Pick up ${names.nameOf(choice.item)}"
        is TurnChoice.Smash -> "Attack ${names.objectOf(choice.thing, state)} with ${action(choice.action)}"
        is TurnChoice.Grapple -> "Grapple ${name(choice.foe)} (DC ${choice.dc.value})"
        is TurnChoice.Shove -> "Shove ${name(choice.foe)} ${choice.how.words} (DC ${choice.dc.value})"
        is TurnChoice.Escape -> "Escape ${if (choice.present) "${name(choice.grappler)}'s" else "the"} grapple " +
            "(Athletics or Acrobatics, DC ${choice.dc.value})"
        is TurnChoice.OffHand -> "Off-hand ${action(choice.action)}: ${name(choice.target)} (${choice.looks.text})" +
            if (choice.nick) ", with Nick" else ""
        is TurnChoice.Flee -> when (choice.attacks) {
            0 -> "Flee the fight"
            1 -> "Flee the fight (1 opportunity attack)"
            else -> "Flee the fight (${choice.attacks} opportunity attacks)"
        }
        is TurnChoice.Drink -> "Drink ${choice.name}"
        is TurnChoice.Extend -> "Extend ${choice.name}"
        is TurnChoice.UseFeature -> when (val aim = choice.aim) {
            TurnChoice.UseFeature.Aim.Itself -> choice.name
            is TurnChoice.UseFeature.Aim.At -> "${choice.name}: ${name(aim.id)} (${aim.looks.text})"
            is TurnChoice.UseFeature.Aim.Choose -> "${choice.name}: choose up to ${aim.count} targets"
        }
        is TurnChoice.Use -> "${action(choice.action)}: ${name(choice.target)} (${choice.looks.text})" +
            choice.slot?.let { " (level ${it.value} slot)" }.orEmpty()
        is TurnChoice.MoveMark -> "${names.nameOf(choice.spell.content)}: ${name(choice.target)} (${choice.looks.text})"
        is TurnChoice.Read -> "Read ${names.nameOf(choice.scroll)}: ${aimed(choice.aim)}"
        is TurnChoice.Cast -> "${names.nameOf(choice.spell.content)}${if (choice.free) " (free)" else ""}: ${aimed(choice.aim)}" +
            choice.slot?.let { " (level ${it.value} slot)" }.orEmpty()
    }

    private fun name(id: ActorId): String = names.of(id, state)

    /** A tactic taken with the action, or with the Bonus Action a feature allows, and [what] it does. */
    private fun tactic(tactic: Tactic, spending: TurnChoice.Spending, what: String): String = when (spending) {
        TurnChoice.Spending.Action -> "${tactic.name} ($what)"
        TurnChoice.Spending.BonusAction -> "${tactic.name} as a Bonus Action ($what)"
    }

    /** What an action is called: its weapon, its spell, the stat block's own action, or a bare hand. */
    private fun action(id: KnownAction.Id): String = names.actionOf(actor, id, state)

    private fun aimed(aim: TurnChoice.Cast.Aim): String = when (aim) {
        is TurnChoice.Cast.Aim.At -> "${name(aim.target)} (${aim.looks.text})"
        is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints, TurnChoice.Cast.Aim.Area -> aim.words
    }
}
