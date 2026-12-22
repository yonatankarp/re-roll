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
 * spared); with none the attack is lost and not made. An [opportunity] attack is made only at the creature that
 * provoked it, from [provokedFrom]: lost once that is down, and lost when something (an earlier one's Push) moved it
 * off that square out of the attacker's reach, which it was in there; otherwise it is not checked for reach, since it
 * comes before the mover sets out, so one at a mover whose walk enters the attacker's reach from outside is made. Any
 * other attack off the attacker's turn (a reroll, Cleave) is made at its standing target as it is. An attack that
 * [leapt] on from a creature it hit goes where it leapt, measured from that creature, not from the attacker. Nor is it
 * made at one the action [spares], as a Tail is not made at the creature its monster's Bite holds.
 *
 * The d20 has Advantage and Disadvantage from each [EdgeRule] that holds for the roll as it is made. The total is the
 * d20, the attack's bonus, what effects on the attacker add to its attack rolls (rolled after the d20), and 2 less for
 * each level of Exhaustion; it hits at the target's Armor Class with its cover added. A natural 1 misses, and a d20 the
 * attacker lands Critical Hits on (a natural 20 for most) hits as one; so does any hit from within 5 feet on a target that is
 * Paralyzed or Unconscious.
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
): AttackRolled? {
    val combat = combat ?: return null
    val attacking = actors.getValue(attacker)
    if (attacking.isDead || attacking.isDown) return null
    val known = checkNotNull(attacking.knownActions(rulebook).find { it.id == action }) {
        "${attacker.value} has no action $action"
    }
    // shortcut: DndFrame.Reroll carries no mark of an Opportunity Attack, so a Heroic Inspiration reroll of one made on
    // the attacker's own turn (at a creature its spell sends fleeing) is taken for its own attack and checks its reach
    // from where the mover stands (weaker than printed); upgrade with the mark on the Reroll frame (a save change).
    val ownAttack = !opportunity && combat.current == attacker
    val checksReach = if (ownAttack) !leapt else opportunity && pushedOffItsSquare(attacker, known, target, provokedFrom)
    val aimed = actors.getValue(target).takeUnless { it.isDown || (checksReach && !attacking.reaches(known, it, this)) }
        ?: attacking.takeIf { ownAttack }?.foesInReach(known, this, rulebook)?.firstOrNull()
        ?: return null
    if (attacking.spares(action, aimed, rulebook)) return null
    val attack = known.attack
    val roll = EdgeRule.Roll(this, attacking, aimed, known, rulebook)
    val edge = EdgeRule.exact(roll)
    val (natural, total) = attacking.rollD20Test(edge, attacking.attackBonus(attack), RollBonus.Roll.AttackRolls, dice)
    val armorClass = aimed.armorClass(rulebook) + coverAgainst(attacking, aimed).acBonus
    val critical = natural >= attacking.criticalFrom
    val hits = critical || (natural != D20Face.ONE && total >= armorClass)
    val outcome = if (hits) {
        AttackOutcome.Hit(critical || CertainCritical.exact(roll))
    } else {
        AttackOutcome.Miss
    }
    val against = DndEvent.RollReported.Against.Attack(aimed.id, armorClass, outcome, action)
    val spent = attacking.nextAttackSpent() + aimed.openingsSpent() + attacking.givenAway()
    return AttackRolled(DndEvent.RollReported(attacker, natural, total, against), aimed.id, edge, spent)
}

// shortcut: a walk's Opportunity Attacks come in the Initiative order, not in the order the walk leaves each reach, so
// a Push from one whose reach the walk leaves later can lose one it leaves earlier (weaker than printed); and the walk
// goes on to the square it chose, not from where it was pushed. Upgrade with the walk's steps played one by one (#332's Owed).
/**
 * Whether [mover] stands off [provokedFrom], the square it provoked [attacker]'s Opportunity Attack with [known] from,
 * having been in its reach there: then the attack checks its reach where the mover stands now.
 */
private fun DndState.pushedOffItsSquare(attacker: ActorId, known: KnownAction, mover: ActorId, provokedFrom: Square?): Boolean {
    val positions = combat?.placement?.positions.orEmpty()
    val from = provokedFrom ?: return false
    val at = positions[attacker] ?: return false
    return positions[mover] != from && at.feetTo(from) <= known.attack.range.feet
}

/**
 * An attack roll made: its [report], the creature it went to, the edge it was rolled with, and what making it [spent]:
 * each effect on the attacker's next attack, each effect that opened the target to the next attack, and the attacker's
 * hiding.
 */
internal class AttackRolled(
    val report: DndEvent.RollReported,
    val target: ActorId,
    val edge: Edge,
    val spent: List<DndEvent>,
)

/** What [this] creature adds to an attack roll with [attack]: its bonus, 2 less for each level of Exhaustion. */
internal fun Actor.attackBonus(attack: Attack): Int = attack.bonus - exhaustion.d20Penalty

/** Grappled, and not by [target]: it can only fight well against what holds it. */
internal fun Actor.grappledAwayFrom(target: Actor): Boolean {
    val holders = effects.filter { it.what == ActiveEffect.What.Has(Condition.Grappled) }.map { it.caster }
    return holders.isNotEmpty() && target.id !in holders
}
