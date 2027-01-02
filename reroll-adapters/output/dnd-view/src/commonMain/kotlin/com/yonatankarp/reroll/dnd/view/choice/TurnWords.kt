package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The words for what [actor] can do with its turn at [state], each naming creatures and gear as the player knows them,
 * and the DC only where it is the actor's own, as a Grapple's; a check's DC stays behind the DM's screen.
 */
internal class TurnWords(
    private val names: Names,
    private val actor: ActorId,
    private val state: DndState,
    private val rulebook: Rulebook,
) {
    fun of(choice: TurnChoice): String = when (choice) {
        TurnChoice.Pass -> "End your turn"
        TurnChoice.DeathSave -> "Roll a death saving throw"
        is TurnChoice.Move -> "Move (${choice.feetLeft} ft left)"
        is TurnChoice.StandUp -> "Stand up (${choice.feet} ft of movement)"
        is TurnChoice.Dash -> tactic(Tactic.Dash, choice.spending, "${choice.feet} ft more this turn")
        is TurnChoice.Disengage -> tactic(Tactic.Disengage, choice.spending, "no Opportunity Attacks this turn")
        is TurnChoice.Dodge -> tactic(Tactic.Dodge, choice.spending, "attacks against you have Disadvantage")
        is TurnChoice.Hide -> tactic(Tactic.Hide, choice.spending, "Stealth")
        TurnChoice.Search -> "Search for hidden foes (Perception)"
        is TurnChoice.LightUp -> "Light your ${choice.name} (Bonus Action)"
        TurnChoice.Douse -> "Put out your light (Utilize)"
        is TurnChoice.Study -> "Study ${name(choice.foe)} (${choice.skill.name})"
        is TurnChoice.HelpAttack -> "Help an ally attack ${name(choice.foe)}"
        is TurnChoice.HelpCheck -> "Help ${name(choice.ally)} with a check"
        is TurnChoice.Shake -> "Shake ${name(choice.ally)} out of it"
        is TurnChoice.BreakFree -> "Break free (${choice.skill.ability.words} (${choice.skill.words}))"
        is TurnChoice.Stabilise -> "Stabilize ${name(choice.ally)} (Medicine)"
        is TurnChoice.PickUp -> "Pick up ${names.nameOf(choice.item)}"
        is TurnChoice.Door -> "${choice.how.name} ${names.objectOf(choice.thing, state)}"
        is TurnChoice.Smash -> "Attack ${names.objectOf(choice.thing, state)} with ${action(choice.action)}"
        is TurnChoice.Grapple -> "Grapple ${name(choice.foe)} (DC ${choice.dc.value})"
        is TurnChoice.Shove -> "Shove ${name(choice.foe)} ${choice.how.words} (DC ${choice.dc.value})"
        is TurnChoice.Escape -> "Escape ${if (choice.present) "${name(choice.grappler)}'s" else "the"} grapple (Athletics or Acrobatics)"
        is TurnChoice.OffHand -> "Off-hand ${action(choice.action)}: ${aimOf(choice)}" +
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
            is TurnChoice.UseFeature.Aim.At, is TurnChoice.UseFeature.Aim.Choose -> "${choice.name}: ${aimOf(choice)}"
        }
        is TurnChoice.Use -> "${action(choice.action)}: ${aimOf(choice)}" +
            choice.slot?.let { " (level ${it.value} slot)" }.orEmpty()
        is TurnChoice.MoveMark -> "${names.nameOf(choice.spell.content)}: ${aimOf(choice)}"
        is TurnChoice.Read -> "${names.readingWords(choice, state.actors[actor], rulebook)}: ${aimOf(choice)}"
        is TurnChoice.UseItem -> "Use ${names.nameOf(choice.item)}: ${aimOf(choice)}"
        is TurnChoice.Cast -> "${names.nameOf(choice.spell.content)}${if (choice.free) " (free)" else ""}: ${aimOf(choice)}" +
            choice.slot?.let { " (level ${it.value} slot)" }.orEmpty()
    }

    /**
     * Whom or how [choice] is aimed, in the words its label gives after the action's name: "Goblin Chief (unhurt)",
     * "lowest HP first", "choose where 3 go"; null for a choice whose words name no aim.
     */
    fun aimOf(choice: TurnChoice): String? = when (choice) {
        is TurnChoice.Use -> looking(choice.target, choice.looks)
        is TurnChoice.OffHand -> looking(choice.target, choice.looks)
        is TurnChoice.MoveMark -> looking(choice.target, choice.looks)
        is TurnChoice.Read -> aimed(choice.aim)
        is TurnChoice.UseItem -> aimed(choice.aim)
        is TurnChoice.Cast -> aimed(choice.aim)
        is TurnChoice.UseFeature -> when (val aim = choice.aim) {
            TurnChoice.UseFeature.Aim.Itself -> null
            is TurnChoice.UseFeature.Aim.At -> looking(aim.id, aim.looks)
            is TurnChoice.UseFeature.Aim.Choose -> "choose up to ${aim.count} targets"
        }
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage,
        is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.Study,
        is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Stabilise,
        is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.Flee,
        is TurnChoice.Drink, is TurnChoice.Extend,
        -> null
    }

    private fun looking(id: ActorId, looks: TurnChoice.Use.Looks) = "${name(id)} (${looks.text})"

    private fun name(id: ActorId): String = names.of(id, state)

    /** A tactic taken with the action, or with the Bonus Action a feature allows, and [what] it does. */
    private fun tactic(tactic: Tactic, spending: TurnChoice.Spending, what: String): String = when (spending) {
        TurnChoice.Spending.Action -> "${tactic.name} ($what)"
        TurnChoice.Spending.BonusAction -> "${tactic.name} as a Bonus Action ($what)"
    }

    /** What an action is called: its weapon, its spell, the stat block's own action, or a bare hand. */
    private fun action(id: KnownAction.Id): String = names.actionOf(actor, id, state)

    private fun aimed(aim: TurnChoice.Cast.Aim): String = when (aim) {
        is TurnChoice.Cast.Aim.At -> looking(aim.target, aim.looks)
        is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints, TurnChoice.Cast.Aim.Area -> aim.words
    }
}
