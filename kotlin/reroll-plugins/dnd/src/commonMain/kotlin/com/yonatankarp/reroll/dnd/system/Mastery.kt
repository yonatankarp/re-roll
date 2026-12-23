package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Weapon mastery: what a weapon a character has mastered adds to a hit or a miss.

/**
 * The mastery property this creature can use with its [action]: the weapon's own, when the action is made with a
 * weapon its character has mastered; null for anything else.
 */
internal fun Actor.masteryOf(action: KnownAction.Id, rulebook: Rulebook): Weapon.Mastery? {
    val weapon = weaponOf(action) ?: return null
    if (weapon !in build?.masteredWeapons.orEmpty()) return null
    return rulebook.weapon(weapon)?.mastery
}

/** What a mastery adds: its events, and the frames to run after them. */
internal class MasteryPlayed(val events: List<DndEvent>, val next: List<DndFrame>)

private val NOTHING = MasteryPlayed(emptyList(), emptyList())

/**
 * What [attacker]'s hit with its [action] on [target], having [dealt] that much damage, adds by its weapon's mastery,
 * each only once the fight is over: nothing.
 * - Sap gives a target still up Disadvantage on its next attack, until the attacker's next turn; Vex, when the hit dealt
 *   damage, gives the attacker Advantage on its next attack, until the end of its next turn; neither again while one
 *   from the same mastery is still unused.
 * - Slow, when the hit dealt damage, takes 10 feet off a target's speed while it is up and not Slowed already, until the
 *   attacker's next turn.
 * - Topple: a target still up and not Prone makes a Constitution save against the attacker's mastery DC or falls Prone,
 *   unless it is immune to being Prone.
 * - Push pushes a target still up and Large or smaller 10 feet straight away from the attacker; an Opportunity Attack's push marks the mover
 *   [PUSHED], so the walk's later Opportunity Attacks check their reach.
 * - Cleave, with a melee weapon and once a turn, makes an attack without the ability modifier's damage at the foe it may
 *   attack ([foesOf]) with the fewest Hit Points (the first in the order among equals) that is within 5 feet of the
 *   target and in the weapon's reach.
 * - Graze and Nick add nothing to a hit.
 */
internal fun DndState.masteryHit(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    dealt: Int,
    rulebook: Rulebook,
    dice: Dice,
): MasteryPlayed {
    val combat = combat ?: return NOTHING
    val hitting = actors[attacker] ?: return NOTHING
    val hit = actors[target] ?: return NOTHING
    val mastery = hitting.masteryOf(action, rulebook) ?: return NOTHING
    val source = ActiveEffect.Source.ofMastery(mastery)
    val unused = { actor: Actor -> actor.effects.none { it.source == source } }
    val effect = { on: ActorId, what: ActiveEffect.What, lasts: ActiveEffect.Lasts ->
        MasteryPlayed(listOf(DndEvent.EffectAdded(on, ActiveEffect(source, attacker, what, lasts))), emptyList())
    }
    return when (mastery) {
        Weapon.Mastery.Sap -> if (!hit.isDown && unused(hit)) {
            effect(target, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack), ActiveEffect.Lasts.UntilCastersNextTurn)
        } else {
            NOTHING
        }
        Weapon.Mastery.Vex -> if (dealt > 0 && unused(hitting)) {
            effect(attacker, ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack), ActiveEffect.Lasts.UntilCastersNextTurnEnds)
        } else {
            NOTHING
        }
        Weapon.Mastery.Slow -> if (!hit.isDown && dealt > 0 && hit.effects.none { it.what == SLOWED }) {
            effect(target, SLOWED, ActiveEffect.Lasts.UntilCastersNextTurn)
        } else {
            NOTHING
        }
        Weapon.Mastery.Topple -> if (!hit.isDown && !hit.has(Condition.Prone)) {
            val save = hit.rollSave(Ability.Constitution, hitting.masteryDc(action, rulebook), this, rulebook, dice)
            val toppled = if (save.saved || hit.immuneTo(Condition.Prone, rulebook)) {
                emptyList()
            } else {
                listOf(
                    DndEvent.EffectAdded(
                        target, ActiveEffect(source, attacker, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded),
                    ),
                )
            }
            MasteryPlayed(listOfNotNull(save.rolled) + toppled, emptyList())
        } else {
            NOTHING
        }
        Weapon.Mastery.Push -> {
            val pushable = !hit.isDown && hit.noLargerThan(Size.Large, rulebook)
            val to = if (pushable) pushedTo(combat.placement.positions[attacker], hit, PUSH) else null
            val marked = DndEvent.OncePerTurnUsed(target, PUSHED).takeUnless { hitting.attacksOnItsTurn(this) }
            if (to == null) NOTHING else MasteryPlayed(listOfNotNull(DndEvent.Moved(target, to, 0), marked), emptyList())
        }
        Weapon.Mastery.Cleave -> cleaving(hitting, action, hit, rulebook)
        Weapon.Mastery.Graze, Weapon.Mastery.Nick -> NOTHING
    }
}

/** Cleave's attack at the next foe, as [masteryHit] tells it. */
private fun DndState.cleaving(attacker: Actor, action: KnownAction.Id, target: Actor, rulebook: Rulebook): MasteryPlayed {
    val reach = attacker.knownActions(rulebook).single { it.id == action }.attack.range
    if (!reach.isMelee || CLEAVED in attacker.usedThisTurn) return NOTHING
    val next = foesOf(attacker, rulebook)
        .filter { it.id != target.id }
        .filter { feetBetween(it, target) <= BESIDE && feetBetween(attacker, it) <= reach.feet }
        .minByOrNull { it.hp }
        ?: return NOTHING
    return MasteryPlayed(
        listOf(DndEvent.OncePerTurnUsed(attacker.id, CLEAVED)),
        listOf(DndFrame.AttackRoll(attacker.id, action, next.id, withoutModifier = true)),
    )
}

/**
 * What [attacker]'s miss with its [action] at [target] does by its weapon's mastery: Graze deals a target still up the
 * modifier of the ability the weapon is used with, when that is above 0, as damage of the weapon's type; no other
 * mastery does anything on a miss, nor any once the fight is over.
 */
internal fun DndState.masteryMiss(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    if (combat == null) return emptyList()
    val missing = actors[attacker] ?: return emptyList()
    val missed = actors[target] ?: return emptyList()
    if (missing.masteryOf(action, rulebook) != Weapon.Mastery.Graze || missed.isDown) return emptyList()
    val amount = missing.weaponModifier(action, rulebook)
    if (amount <= 0) return emptyList()
    val type = missing.knownActions(rulebook).single { it.id == action }.attack.damage.first().type
    return dealt(target, mapOf(type to amount), critical = false, rulebook, dice)
}

/** The modifier of the ability [this] character uses its weapon for [action] with; 0 for an action with no weapon. */
internal fun Actor.weaponModifier(action: KnownAction.Id, rulebook: Rulebook): Int {
    val build = build ?: return 0
    val weapon = weaponOf(action)?.let(rulebook::weapon) ?: return 0
    return build.abilities[weapon.abilityFor(build.abilities)].modifier
}

/** [this] character's mastery DC with its weapon for [action]: 8, the ability's modifier and the proficiency bonus. */
private fun Actor.masteryDc(action: KnownAction.Id, rulebook: Rulebook): Dc =
    Dc.of(MASTERY_DC_BASE + weaponModifier(action, rulebook) + (build?.proficiency ?: 0))

/** The weapon behind [action], by its content; null for an action no weapon makes. */
private fun weaponOf(action: KnownAction.Id): ContentId? = when (action) {
    is KnownAction.Id.Wielded -> action.weapon
    is KnownAction.Id.Thrown -> action.weapon
    is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

private val SLOWED = ActiveEffect.What.Changes(Modifier.Slowed)

private val CLEAVED = Actor.TurnMark.of("mastery:cleave")

// shortcut: the walk's later Opportunity Attacks are judged by reach from the pushed square, not by what the walk
// provoked: one from a foe whose reach the path enters from outside is lost when that square is out of its reach
// (weaker than printed), and one whose attacker still reaches that square is kept though the rest of the walk would
// not leave its reach (stronger than printed). The mark also lasts until the mover's next turn, not only the walk it
// was pushed on, so a later walk before then is judged the same way. Upgrade to the square each was provoked from,
// saved on DndFrame.AttackRoll (#334's clean fix, the owner's batch), when that is approved.
/** On a creature an Opportunity Attack's Push moved: the walk's later Opportunity Attacks at it check their reach. */
internal val PUSHED = Actor.TurnMark.of("mastery:pushed")

private const val PUSH = 10

private const val BESIDE = 5

private const val MASTERY_DC_BASE = 8

/** What an attack roll by [this] creature spends of its own: each effect on its next attack, in the order they came. */
internal fun Actor.nextAttackSpent(): List<DndEvent> = effects.filter { it.what in NEXT_ATTACK }
    .map { DndEvent.EffectEnded(id, it.source, null) }

/** Whether [this] creature's next attack has [modifier]: Advantage or Disadvantage. */
internal fun Actor.nextAttackHas(modifier: Modifier): Boolean = effects.any { it.what == ActiveEffect.What.Changes(modifier) }

private val NEXT_ATTACK = setOf(
    ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack),
    ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
)
