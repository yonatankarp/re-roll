package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Which attack on an object a party member's tactics take.

/**
 * The first attack offered at an object a foe still standing gives up over ([objectives]), when [actor] is offered
 * nothing aimed at a foe still standing or at a party member down, dying or dead ([needs]), and no burst of the object
 * would catch [actor] itself or a party member dying; null otherwise.
 */
// shortcut: the first offered, not the attack that would do most; a party member never walks to an object to attack it.
internal fun DndState.objectiveSmash(actor: Actor, choices: List<TurnChoice>): TurnChoice? {
    if (choices.any { needs(actor, it) }) return null
    val objectives = objectives()
        .filter { thing -> thing.of.burst?.let { burst -> caughtIn(thing.of, burst).none { (caught, _) -> spared(actor, caught) } } ?: true }
        .map { it.of.id }.toSet()
    return choices.firstOrNull { it is TurnChoice.Smash && it.thing in objectives }
}

/** Whether [caught] is one [actor] keeps out of a burst: itself, or a party member dying. */
private fun spared(actor: Actor, caught: Actor): Boolean =
    caught.id == actor.id || (caught.side == Actor.Side.Party && caught.isDown && !caught.isDead)

/**
 * Whether [choice] is aimed at a creature that needs [actor] more than an object does: a foe still standing, or a party
 * member down, dying or dead (a dead one is offered nothing but a spell that revives it, `revivable`). A choice aimed
 * at creatures chosen later or at an area counts as aimed at foes; one aimed at no creature, or at [actor] alone (a
 * potion, drunk only by whoever has the turn), does not, nor Study, which learns of a foe and does nothing to it,
 * offered at any foe in sight.
 */
// shortcut: a spell or feature aimed later or at an area is taken as aimed at foes, whatever it does (weaker: the
// object waits).
private fun DndState.needs(actor: Actor, choice: TurnChoice): Boolean = when (choice) {
    TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
    is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, is TurnChoice.Flee, is TurnChoice.PickUp, is TurnChoice.Door,
    is TurnChoice.Smash, is TurnChoice.BreakFree, is TurnChoice.Escape, is TurnChoice.Extend, is TurnChoice.HelpCheck,
    is TurnChoice.Shake, is TurnChoice.Study, is TurnChoice.Drink, is TurnChoice.LightUp, TurnChoice.Douse,
    -> false
    is TurnChoice.HelpAttack -> needed(actor, choice.foe)
    is TurnChoice.Stabilise -> needed(actor, choice.ally)
    is TurnChoice.Grapple -> needed(actor, choice.foe)
    is TurnChoice.Shove -> needed(actor, choice.foe)
    is TurnChoice.OffHand -> needed(actor, choice.target)
    is TurnChoice.MoveMark -> needed(actor, choice.target)
    is TurnChoice.Use -> needed(actor, choice.target)
    is TurnChoice.Read -> aimed(actor, choice.aim)
    is TurnChoice.UseItem -> needed(actor, choice.aim.target)
    is TurnChoice.Cast -> aimed(actor, choice.aim)
    is TurnChoice.UseFeature -> when (val aim = choice.aim) {
        TurnChoice.UseFeature.Aim.Itself -> false
        is TurnChoice.UseFeature.Aim.At -> needed(actor, aim.id)
        is TurnChoice.UseFeature.Aim.Choose -> true
    }
}

/** Whether a spell aimed as [aim] is aimed at a creature that needs [actor] more than an object does. */
private fun DndState.aimed(actor: Actor, aim: TurnChoice.Cast.Aim): Boolean = when (aim) {
    is TurnChoice.Cast.Aim.At -> needed(actor, aim.target)
    is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints, TurnChoice.Cast.Aim.Area -> true
}

/**
 * Whether [id] is a foe of [actor] still standing, or a party member down: dying, or dead and so offered a choice only as
 * it may be revived.
 */
private fun DndState.needed(actor: Actor, id: ActorId): Boolean {
    val creature = actors[id] ?: return false
    return if (creature.side == actor.side) creature.isDown else !creature.isDown && !creature.isDead
}
