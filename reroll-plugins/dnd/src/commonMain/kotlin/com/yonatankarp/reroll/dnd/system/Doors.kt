package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// The doors on a fight's map: opened and shut once a turn for free, a locked one forced with the action.

/**
 * What [this] creature, the player, up and on the map, can do with the doors still standing within 5 feet of it, door by
 * door in the order the map lists them: open a shut one or shut an open one no one stands in, once a turn between them,
 * and force a locked one that can be forced, with its action. Every other creature is played by the rules' policy,
 * which never takes them.
 */
internal fun Actor.doors(state: DndState): List<TurnChoice.Door> {
    val combat = state.combat ?: return emptyList()
    val square = combat.placement.positions[id] ?: return emptyList()
    if (id != ActorId.PLAYER || isDown) return emptyList()
    val handled = DOOR_HANDLED in usedThisTurn
    return combat.objects.filter { thing -> !thing.destroyed && thing.of.at.any { square.feetTo(it) <= BESIDE } }
        .mapNotNull { thing ->
            val how = when (thing.door) {
                null -> null
                MapObject.Door.Open ->
                    TurnChoice.Door.How.Close.takeUnless { handled || combat.placement.positions.values.any { it in thing.of.at } }
                MapObject.Door.Closed -> TurnChoice.Door.How.Open.takeUnless { handled }
                MapObject.Door.Locked -> TurnChoice.Door.How.Force.takeIf { budget.action && thing.of.forceDc != null }
            }
            how?.let { TurnChoice.Door(thing.of.id, it) }
        }
}

/**
 * [actor] does with the door what [choice] says: opens or shuts it, which marks its turn, or forces it with a Strength
 * (Athletics) check against its DC, which opens it on a success.
 */
internal fun DndState.doorUsed(actor: ActorId, choice: TurnChoice.Door, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val thing = checkNotNull(combat?.thing(choice.thing)) { "No door ${choice.thing} on the fight's map" }
    val opened = Occurrence.Own(DndEvent.DoorChanged(choice.thing, MapObject.Door.Open))
    return when (choice.how) {
        TurnChoice.Door.How.Open -> listOf(Occurrence.Own(DndEvent.OncePerTurnUsed(actor, DOOR_HANDLED)), opened)
        TurnChoice.Door.How.Close -> listOf(
            Occurrence.Own(DndEvent.OncePerTurnUsed(actor, DOOR_HANDLED)),
            Occurrence.Own(DndEvent.DoorChanged(choice.thing, MapObject.Door.Closed)),
        )
        TurnChoice.Door.How.Force -> {
            val dc = checkNotNull(thing.of.forceDc) { "${choice.thing} can't be forced" }
            val rolled = checkedInAFight(actors.getValue(actor), DndCheck.OfSkill(Skill.Athletics, dc), rulebook, dice)
            if (rolled.success) rolled.events + opened else rolled.events
        }
    }
}

/** The mark opening or shutting a door leaves on the turn. */
private val DOOR_HANDLED = Actor.TurnMark.of("door")

private const val BESIDE = 5
