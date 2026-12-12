package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.frightenedInSight
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.sight.unseenInvisible
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * [attacker]'s attack roll with its [action] at [target], reported with what came of it, or null when none is made. Nothing happens outside a
 * fight, nor when the attacker is down or dead. A target already down is passed over for the first foe in the
 * Initiative order the attacker may attack ([foesOf]), and with none the attack is not made.
 *
 * The d20 has Advantage and Disadvantage from the conditions on either creature, from a target Prone within 5 feet
 * (beyond, Disadvantage), from a ranged attack with a foe beside the attacker or past its normal range, from a creature
 * that can't see the other (Blinded beyond its Blindsight, the other Invisible to it, or the other's square too dark
 * for it), Advantage at a target that Help opened to the next attack,
 * Disadvantage at a target that is Dodging, and either from an effect on the attacker's next attack. The total is the d20, the attack's bonus, what effects on the
 * attacker add to its attack rolls (rolled after the d20), and 2 less for each level of Exhaustion; it hits at the target's Armor Class with its cover added. A natural 1 misses, and a d20 the attacker
 * lands Critical Hits on (a natural 20 for most) hits as one; so does any hit from within 5 feet on a target that is
 * Paralyzed or Unconscious.
 */
internal fun DndState.attackRoll(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): AttackRolled? {
    if (combat == null) return null
    val attacking = actors.getValue(attacker)
    if (attacking.isDead || attacking.isDown) return null
    val aimed = actors.getValue(target).takeUnless { it.isDown }
        ?: foesOf(attacking, rulebook).firstOrNull()
        ?: return null
    val attack = checkNotNull(attacking.knownActions(rulebook).find { it.id == action }) {
        "${attacker.value} has no action $action"
    }.attack
    val feet = feetBetween(attacking, aimed)
    val close = feet <= WITHIN
    val crowded = !attack.range.isMelee && otherSideOf(attacking).any {
        !it.isDown && !it.isIncapacitated && feetBetween(it, attacking) <= WITHIN
    }
    val longRange = attack.range.normal?.let { feet > it } ?: false
    val advantage = aimed.openingsSpent().isNotEmpty() || attacking.nextAttackHas(Modifier.AdvantageOnItsNextAttack) ||
        !sees(aimed, squareOf(attacking), rulebook) || unseenInvisible(attacking, aimed, rulebook) ||
        blindedTo(aimed, attacking, rulebook) || HELPLESS.any(aimed::has) || aimed.isUnconscious ||
        (aimed.has(Condition.Prone) && close) || (action is KnownAction.Id.Cast && attacking.favoured(action.spell))
    val disadvantage = crowded || longRange || (aimed.has(Condition.Prone) && !close) ||
        attacking.grappledAwayFrom(aimed) || HAMPERING.any(attacking::has) || attacking.frightenedInSight(this) ||
        !sees(attacking, squareOf(aimed), rulebook) || blindedTo(attacking, aimed, rulebook) ||
        unseenInvisible(aimed, attacking, rulebook) || aimed.dodging(rulebook) ||
        attacking.nextAttackHas(Modifier.DisadvantageOnItsNextAttack)
    val edge = Edge.of(advantage, disadvantage)
    val natural = dice.d20(edge, rerollOnes = false, thirdDie = false).natural
    val total = natural.value + attack.bonus + attacking.rolledBonus(RollBonus.Roll.AttackRolls, dice) -
        EXHAUSTION_PENALTY * attacking.exhaustion.levels
    val armorClass = aimed.armorClass(rulebook) + coverAgainst(attacking, aimed).acBonus
    val critical = natural >= attacking.criticalFrom
    val hits = critical || (natural != D20Face.ONE && total >= armorClass)
    val outcome = if (hits) {
        AttackOutcome.Hit(critical || (close && (aimed.has(Condition.Paralyzed) || aimed.isUnconscious)))
    } else {
        AttackOutcome.Miss
    }
    val against = DndEvent.RollReported.Against.Attack(aimed.id, armorClass, outcome, action)
    val spent = attacking.nextAttackSpent() + aimed.openingsSpent() + attacking.givenAway()
    return AttackRolled(DndEvent.RollReported(attacker, natural, total, against), aimed.id, edge, spent)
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

/** The creatures on the other side from [actor] in the fight, in the Initiative order. */
private fun DndState.otherSideOf(actor: Actor): List<Actor> =
    combat?.order.orEmpty().map(actors::getValue).filter { it.side != actor.side }

/** Grappled, and not by [target]: it can only fight well against what holds it. */
internal fun Actor.grappledAwayFrom(target: Actor): Boolean {
    val holders = effects.filter { it.what == ActiveEffect.What.Has(Condition.Grappled) }.map { it.caster }
    return holders.isNotEmpty() && target.id !in holders
}

/** Conditions that leave a target open to attack: attack rolls against it have Advantage. */
private val HELPLESS = listOf(Condition.Paralyzed, Condition.Petrified, Condition.Restrained, Condition.Stunned)

/** Conditions that hamper an attacker: its attack rolls have Disadvantage. */
private val HAMPERING = listOf(Condition.Poisoned, Condition.Prone, Condition.Restrained)

/** Feet within which a creature is beside another. */
private const val WITHIN = 5

private const val EXHAUSTION_PENALTY = 2
