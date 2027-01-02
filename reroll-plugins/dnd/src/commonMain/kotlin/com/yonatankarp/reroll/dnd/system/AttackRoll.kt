package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * Where [attacker]'s attack with its [action] at [target] goes as it is made ([AttackAim]). None is made outside a fight, nor
 * when the attacker is down or dead. On the attacker's own turn, a target already down, or one still standing that the
 * action no longer [reaches] (pushed away between a routine's attacks), is passed over for a foe the action reaches
 * ([foesInReach]: within its reach or range, not behind Total Cover, not spared): the player chooses among two or more,
 * and anyone else takes the first in the Initiative order; with none the attack is lost. An [opportunity] attack,
 * rerolled or not, is made only at the creature that provoked it, from [provokedFrom]: lost once that is down, and lost
 * when something (an earlier one's Push) moved it off that square, wherever it stands; otherwise it is not checked for
 * reach, since it comes before the mover sets out, so one at a mover still on that square whose walk enters the
 * attacker's reach from outside is made. Any other attack off the attacker's turn (a reroll, Cleave) is made at its
 * standing target as it is, and lost once that is down. An attack that [leapt] on from a creature it hit goes where it
 * leapt, measured from that creature, not from the attacker. Nor is it made at one the action [spares], as a Tail is not
 * made at the creature its monster's Bite holds, nor at one it doesn't see where it is printed only at one it can see
 * ([seesToAim]).
 */
// shortcut: the player's choice of a new target offers no "hold the attack", and nobody moves between a routine's attacks
// before choosing (weaker than printed: each attack of Extra Attack may wait on a move). Upgrade when Extra Attack plays.
internal fun DndState.aimOf(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    leapt: Boolean = false,
    opportunity: Boolean = false,
    provokedFrom: Square? = null,
): AttackAim {
    val combat = combat ?: return AttackAim.Unmade
    val attacking = actors.getValue(attacker)
    if (attacking.isDead || attacking.isDown) return AttackAim.Unmade
    val known = attacking.known(action, rulebook)
    if (opportunity && movedSinceItProvoked(target, provokedFrom)) return AttackAim.Lost(DndEvent.AttackLost.Why.Moved)
    val ownAttack = !opportunity && combat.current == attacker
    val aimed = actors.getValue(target)
    val why = when {
        aimed.isDown -> DndEvent.AttackLost.Why.Down
        ownAttack && !leapt && !attacking.reaches(known, aimed, this, rulebook) -> DndEvent.AttackLost.Why.OutOfReach
        else -> null
    }
    val goes = if (why == null) {
        aimed
    } else {
        val foes = if (ownAttack) attacking.foesInReach(known, this, rulebook) else emptyList()
        if (attacker == ActorId.PLAYER && foes.size > 1) return AttackAim.Among(foes.map { it.id })
        foes.firstOrNull() ?: return AttackAim.Lost(why)
    }
    return if (attacking.spares(action, goes, rulebook) || !attacking.seesToAim(action, goes, this, rulebook)) AttackAim.Unmade else AttackAim.At(goes.id)
}

/** Where an attack goes as it is made. */
internal sealed interface AttackAim {
    /** At [target]. */
    data class At(val target: ActorId) : AttackAim

    /** Its target gone, at one of [foes] the player chooses. */
    data class Among(val foes: List<ActorId>) : AttackAim

    /** Lost, for the reason [why]. */
    data class Lost(val why: DndEvent.AttackLost.Why) : AttackAim

    /** Not made, and nothing told of it: no fight, a downed attacker, or a target its action spares. */
    data object Unmade : AttackAim
}

private fun Actor.known(action: KnownAction.Id, rulebook: Rulebook): KnownAction =
    checkNotNull(knownActions(rulebook).find { it.id == action }) { "${id.value} has no action $action" }

/**
 * [attacker]'s attack roll with its [action] at [target], where it goes ([aimOf]), reported with what came of it.
 *
 * The d20 has Advantage and Disadvantage from each [EdgeRule] that holds for the roll as it is made. The total is the
 * d20, the attack's bonus, what effects on the attacker add to its attack rolls (rolled after the d20), and 2 less for
 * each level of Exhaustion; it hits at the target's Armor Class with its cover added. A natural 1 misses, and a d20 the
 * attacker lands Critical Hits on (a natural 20 for most) hits as one; so does any hit from within 5 feet on a target that is
 * Paralyzed or Unconscious. An attack that can't crit lands none. An attack rolled [again] (a Heroic Inspiration
 * reroll) rerolls one d20 only, the lower beside the higher it kept, and adds what its effects' dice added before. A
 * Luck Point spent on it ([luck]) adds Advantage, or Disadvantage where its target spent it ([Luck.Imposed]), to what
 * the rules give.
 */
internal fun DndState.attackRoll(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
    again: D20Test.Again? = null,
    luck: Luck? = null,
): AttackRolled {
    val aimedAt = attackAimed(attacker, action, target, rulebook)
    val attacking = aimedAt.attacking
    val aimed = aimedAt.target
    val attack = aimedAt.known.attack
    val roll = aimedAt.roll
    val edge = EdgeRule.exact(roll, luck.edge)
    val made = attacking.rollD20Test(edge, attacking.attackBonus(attack), RollBonus.Roll.AttackRolls, dice, again)
    val (natural, total) = made
    val armorClass = aimed.armorClass(rulebook) + coverAgainst(attacking, aimed).acBonus
    val critical = attack.canCrit && natural >= attacking.criticalFrom
    val hits = critical || (natural != D20Face.ONE && total >= armorClass)
    val outcome = if (hits) {
        AttackOutcome.Hit(critical || (attack.canCrit && CertainCritical.exact(roll)))
    } else {
        AttackOutcome.Miss
    }
    val against = DndEvent.RollReported.Against.Attack(aimed.id, armorClass, outcome, action)
    // A stat block's spell attack is the casting of its spell too; a character's spell was cast before its attack.
    val deeds = listOfNotNull(Deed.AttackRoll, Deed.SpellCast.takeIf { attacking.castsAPrintedSpell(action, rulebook) })
    val spent = attacking.nextAttackSpent() + aimed.openingsSpent(attacking.id) + attacking.givenAway() +
        attacking.endedByItsDeeds(*deeds.toTypedArray())
    return AttackRolled(
        DndEvent.RollReported(attacker, natural, total, against, made.setAside), aimed.id, edge, spent,
        D20Test.Again(made.kept, made.added),
    )
}

/** The edge a Luck Point spent on an attack roll adds: Advantage for the attacker's own, Disadvantage for its target's. */
private val Luck?.edge: Edge get() = when (this) {
    Luck.Spent -> Edge.Advantage
    Luck.Imposed -> Edge.Disadvantage
    Luck.Declined, null -> Edge.None
}

/**
 * [frame]'s attack roll as it would be made now ([attackRoll]), before any die is drawn, at whoever it goes to
 * ([aimOf]), or null when it goes to no one yet: not made, lost, or waiting on the player's choice of a new target.
 */
internal fun DndState.attackAimed(frame: DndFrame.AttackRoll, rulebook: Rulebook): AttackAimed? {
    val aim = aimOf(frame.attacker, frame.action, frame.target, rulebook, frame.leapt.isNotEmpty(), frame.opportunity, frame.provokedFrom)
    return (aim as? AttackAim.At)?.let { attackAimed(frame.attacker, frame.action, it.target, rulebook) }
}

/** [attacker]'s attack roll with [action] at [target], the creature it goes to, and what holds for it, drawing nothing. */
internal fun DndState.attackAimed(attacker: ActorId, action: KnownAction.Id, target: ActorId, rulebook: Rulebook): AttackAimed {
    val attacking = actors.getValue(attacker)
    val aimed = actors.getValue(target)
    val known = attacking.known(action, rulebook)
    return AttackAimed(attacking, known, aimed, EdgeRule.Roll(this, attacking, aimed, known, rulebook))
}

// shortcut: an Opportunity Attack at a mover moved since it provoked it (an earlier one's Push) is lost wherever the mover
// stands, though in print its walk goes on from the pushed square and leaves a reach it is still in when it ends outside
// it (weaker than printed: the end square is not on the frame). Upgrade with the walk's steps played one by one (#332's
// Owed), or with the walk's end square on the frame (a save change).

/** Whether [mover] no longer stands on [provokedFrom], the square it provoked an Opportunity Attack from. */
private fun DndState.movedSinceItProvoked(mover: ActorId, provokedFrom: Square?): Boolean =
    provokedFrom != null && combat?.placement?.positions?.get(mover) != provokedFrom

/**
 * An attack roll made: its [report], the creature it went to, the edge it was rolled with, what making it [spent]:
 * each effect on the attacker's next attack, each effect that opened the target to the next attack, and the attacker's
 * hiding; and what a reroll of it keeps ([held]): the higher of two d20s, and what its effects' dice added.
 */
internal class AttackRolled(
    val report: DndEvent.RollReported,
    val target: ActorId,
    val edge: Edge,
    val spent: List<DndEvent>,
    val held: D20Test.Again,
)

/** What [this] creature adds to an attack roll with [attack]: its bonus, 2 less for each level of Exhaustion. */
fun Actor.attackBonus(attack: Attack): Int = attack.bonus - d20Penalty

/** Grappled, and not by [target]: it can only fight well against what holds it. */
internal fun Actor.grappledAwayFrom(target: Actor): Boolean {
    val holders = effects.filter { it.what == ActiveEffect.What.Has(Condition.Grappled) }.map { it.caster }
    return holders.isNotEmpty() && target.id !in holders
}
