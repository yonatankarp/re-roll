package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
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
 * [attacker]'s attack roll with its [action] at [target], reported with what came of it, or null when none is made. Nothing happens outside a
 * fight, nor when the attacker is down or dead. On the attacker's own turn, a target already down, or one still standing
 * that the action no longer [reaches] (pushed away between a routine's attacks), is passed over for the first foe in
 * the Initiative order the action reaches ([foesInReach]: within its reach or range, not behind Total Cover, not
 * spared); with none the attack is lost and not made. An [opportunity] attack, rerolled or not, is made only at the
 * creature that provoked it, from [provokedFrom]: lost once that is down, and lost when something (an earlier one's
 * Push) moved it off that square, wherever it stands; otherwise it is not checked for reach, since it comes before the
 * mover sets out, so one at a mover still on that square whose walk enters the attacker's reach from outside is made. Any other attack off the attacker's turn (a reroll, Cleave) is made at its standing target as it is. An attack that
 * [leapt] on from a creature it hit goes where it leapt, measured from that creature, not from the attacker. Nor is it
 * made at one the action [spares], as a Tail is not made at the creature its monster's Bite holds.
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
    leapt: Boolean = false,
    opportunity: Boolean = false,
    provokedFrom: Square? = null,
    again: D20Test.Again? = null,
    luck: Luck? = null,
): AttackRolled? {
    val aimed = attackAimed(attacker, action, target, rulebook, leapt, opportunity, provokedFrom) ?: return null
    val attacking = aimed.attacking
    val attack = aimed.known.attack
    val roll = aimed.roll
    val edge = EdgeRule.exact(roll, luck.edge)
    val made = attacking.rollD20Test(edge, attacking.attackBonus(attack), RollBonus.Roll.AttackRolls, dice, again)
    val (natural, total) = made
    val armorClass = aimed.target.armorClass(rulebook) + coverAgainst(attacking, aimed.target).acBonus
    val critical = attack.canCrit && natural >= attacking.criticalFrom
    val hits = critical || (natural != D20Face.ONE && total >= armorClass)
    val outcome = if (hits) {
        AttackOutcome.Hit(critical || (attack.canCrit && CertainCritical.exact(roll)))
    } else {
        AttackOutcome.Miss
    }
    val against = DndEvent.RollReported.Against.Attack(aimed.target.id, armorClass, outcome, action)
    val spent = attacking.nextAttackSpent() + aimed.target.openingsSpent(attacking.id) + attacking.givenAway()
    return AttackRolled(
        DndEvent.RollReported(attacker, natural, total, against), aimed.target.id, edge, spent,
        D20Test.Again(made.kept, made.added),
    )
}

/** The edge a Luck Point spent on an attack roll adds: Advantage for the attacker's own, Disadvantage for its target's. */
private val Luck?.edge: Edge get() = when (this) {
    Luck.Spent -> Edge.Advantage
    Luck.Imposed -> Edge.Disadvantage
    Luck.Declined, null -> Edge.None
}

/** [frame]'s attack roll as it would be made now ([attackRoll]), before any die is drawn, or null when none is made. */
internal fun DndState.attackAimed(frame: DndFrame.AttackRoll, rulebook: Rulebook): AttackAimed? =
    attackAimed(frame.attacker, frame.action, frame.target, rulebook, frame.leapt.isNotEmpty(), frame.opportunity, frame.provokedFrom)

/** Whom [attacker]'s attack roll with [action] goes to and what holds for it, as [attackRoll] makes it, drawing nothing. */
private fun DndState.attackAimed(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    leapt: Boolean,
    opportunity: Boolean,
    provokedFrom: Square?,
): AttackAimed? {
    val combat = combat ?: return null
    val attacking = actors.getValue(attacker)
    if (attacking.isDead || attacking.isDown) return null
    val known = checkNotNull(attacking.knownActions(rulebook).find { it.id == action }) {
        "${attacker.value} has no action $action"
    }
    if (opportunity && movedSinceItProvoked(target, provokedFrom)) return null
    val ownAttack = !opportunity && combat.current == attacker
    val checksReach = ownAttack && !leapt
    val aimed = actors.getValue(target).takeUnless { it.isDown || (checksReach && !attacking.reaches(known, it, this)) }
        ?: attacking.takeIf { ownAttack }?.foesInReach(known, this, rulebook)?.firstOrNull()
        ?: return null
    if (attacking.spares(action, aimed, rulebook)) return null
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
internal fun Actor.attackBonus(attack: Attack): Int = attack.bonus - exhaustion.d20Penalty

/** Grappled, and not by [target]: it can only fight well against what holds it. */
internal fun Actor.grappledAwayFrom(target: Actor): Boolean {
    val holders = effects.filter { it.what == ActiveEffect.What.Has(Condition.Grappled) }.map { it.caster }
    return holders.isNotEmpty() && target.id !in holders
}
