package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.unseenInvisible
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * The edge [attacker]'s [attack] at [target] is likely to have, as a judge of the fight weighs it before anyone moves:
 * from the conditions on either creature, Dodge, a grapple held by another, a ranged attack with a foe beside the
 * attacker, a Prone target (Advantage from within 5 feet, and for a melee attack reaching 5 feet from wherever it
 * stands, since it will step beside it; Disadvantage otherwise), and the effects on the attacker's next attack or that
 * opened the target to it, Advantage on the spell's attack rolls from an effect on its class's spells, as Innate
 * Sorcery's, and a creature Blinded beyond its Blindsight, or the other Invisible to it. Light and
 * reactions are left out.
 */
internal fun DndState.likelyEdge(attacker: Actor, target: Actor, action: KnownAction, rulebook: Rulebook): Edge {
    val attack = action.attack
    val id = action.id
    val close = feetBetween(attacker, target) <= BESIDE || (attack.range.isMelee && attack.range.feet <= BESIDE)
    val known = knownBy(attacker.side, rulebook)
    val crowded = !attack.range.isMelee && combat?.order.orEmpty().map(actors::getValue).any {
        it.side != attacker.side && known(it) && !it.isDown && !it.isIncapacitated && feetBetween(it, attacker) <= BESIDE
    }
    val advantage = attacker.nextAttackHas(Modifier.AdvantageOnItsNextAttack) ||
        target.nextAttackHas(Modifier.OpenToTheNextAttack) || unseenInvisible(attacker, target, rulebook) ||
        blindedTo(target, attacker, rulebook) || OPEN.any(target::has) || (target.has(Condition.Prone) && close) ||
        (id is KnownAction.Id.Cast && attacker.favoured(id.spell))
    val disadvantage = crowded || target.dodging(rulebook) || attacker.grappledAwayFrom(target) ||
        (target.has(Condition.Prone) && !close) || attacker.nextAttackHas(Modifier.DisadvantageOnItsNextAttack) ||
        HAMPERED.any(attacker::has) || blindedTo(attacker, target, rulebook) ||
        unseenInvisible(target, attacker, rulebook)
    return Edge.of(advantage, disadvantage)
}

/** Conditions that leave a target open: attacks at it are likely to have Advantage. */
private val OPEN = listOf(
    Condition.Paralyzed, Condition.Petrified, Condition.Restrained, Condition.Stunned, Condition.Unconscious,
)

/** Conditions that hamper an attacker: its attacks are likely to have Disadvantage. */
private val HAMPERED = listOf(Condition.Frightened, Condition.Poisoned, Condition.Prone, Condition.Restrained)

private const val BESIDE = 5
