package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/** A step the D&D rules run themselves. */
sealed interface DndFrame : SystemFrame {
    /** The player chose to play [pregen]. */
    data class CharacterChosen(val pregen: Pregen) : DndFrame

    /** [actor] does what it chose with its turn. */
    data class TakeAction(val actor: ActorId, val choice: TurnChoice) : DndFrame

    /** [actor] moves to [to], along the cheapest way there. */
    data class Move(val actor: ActorId, val to: Square) : DndFrame

    /**
     * [actor] ends its walk on [to], having spent [feet] of its movement, once any Opportunity Attacks it provoked are
     * made: not when they left it down, nor with no movement left to spend.
     */
    data class FinishMove(val actor: ActorId, val to: Square, val feet: Int) : DndFrame

    /** [actor] has run from the fight: the party gets away unless it is down. */
    data class Escape(val actor: ActorId) : DndFrame

    /** [actor] chose not to move after all. */
    data class Stay(val actor: ActorId) : DndFrame

    /**
     * [attacker] makes an attack roll with its [action] at [target]; one [withoutModifier], as Cleave's, deals no
     * damage from the ability's modifier when it is above 0.
     */
    data class AttackRoll(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val withoutModifier: Boolean = false,
    ) : DndFrame

    /**
     * [attacker]'s hit with its [action] on [target] is dealt: a [critical] one, rolled with [edge] (Advantage only when
     * Disadvantage did not cancel it).
     */
    data class ApplyHit(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val critical: Boolean,
        val edge: Edge,
        val withoutModifier: Boolean = false,
    ) : DndFrame

    /** [thrower]'s [weapon], thrown at [target], leaves its hand and lands on the ground, hit or miss. */
    data class ThrowWeapon(val thrower: ActorId, val weapon: ContentId, val target: ActorId) : DndFrame

    /** [attacker] spends its Heroic Inspiration to roll its missed attack with [action] at [target] again. */
    data class Reroll(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val withoutModifier: Boolean = false,
    ) : DndFrame

    /** [attacker] keeps its miss at [target]. */
    data class KeepTheMiss(val attacker: ActorId, val target: ActorId) : DndFrame

    /** What [attacker]'s miss with its [action] at [target] does by its mastery. */
    data class MasteryMiss(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId) : DndFrame

    /** What [attacker]'s hit with its [action] on [target], having [dealt] that much damage, adds by its mastery. */
    data class MasteryHit(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId, val dealt: Int) :
        DndFrame

    /**
     * [actor] has done what it chose: whoever's turn it is ends it when nothing is left for it to do, or when it is
     * down or Incapacitated.
     */
    data class AfterAction(val actor: ActorId) : DndFrame

    /** The turn of whoever's turn it is ends, and the next one's begins. */
    data object EndTurn : DndFrame

    /** Whether the fight is over: one side beaten, or the player's character dead. */
    data object CheckCombatEnd : DndFrame
}
