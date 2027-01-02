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
 * - Sap gives a target still up Disadvantage on its next attack, until the attacker's next turn; not again while one is
 *   still unused. Vex, when the hit dealt damage, gives the attacker Advantage on its next attack against the target,
 *   until the end of its next turn, by marking the target ([Modifier.Vexed]); not again while the attacker's is unused.
 * - Slow, when the hit dealt damage, takes 10 feet off a target's speed while it is up and not Slowed already, until the
 *   attacker's next turn.
 * - Topple: a target still up and not Prone makes a Constitution save against the attacker's mastery DC or falls Prone,
 *   unless it is immune to being Prone.
 * - Push pushes a target still up and Large or smaller 10 feet straight away from the attacker.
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
        Weapon.Mastery.Vex -> if (dealt > 0 && hit.effects.none { it.source == source && it.caster == attacker }) {
            effect(target, ActiveEffect.What.Changes(Modifier.Vexed), ActiveEffect.Lasts.UntilCastersNextTurnEnds)
        } else {
            NOTHING
        }
        Weapon.Mastery.Slow -> if (!hit.isDown && dealt > 0 && hit.effects.none { it.what == SLOWED }) {
            effect(target, SLOWED, ActiveEffect.Lasts.UntilCastersNextTurn)
        } else {
            NOTHING
        }
        Weapon.Mastery.Topple -> if (!hit.isDown && !hit.has(Condition.Prone)) {
            val immune = hit.immuneTo(Condition.Prone, rulebook)
            val stakes = if (immune) Stakes.Harmless else Stakes.Lasting
            val save = hit.rollSave(Ability.Constitution, hitting.masteryDc(action, rulebook), this, rulebook, dice, stakes = stakes)
            val toppled = if (save.saved || immune) {
                emptyList()
            } else {
                listOf(
                    DndEvent.EffectAdded(
                        target, ActiveEffect(source, attacker, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded),
                    ),
                )
            }
            MasteryPlayed(save.events + toppled, emptyList())
        } else {
            NOTHING
        }
        Weapon.Mastery.Push -> {
            val pushable = !hit.isDown && hit.noLargerThan(Size.Large, rulebook)
            val path = if (pushable) pushedAlong(combat.placement.positions[attacker], hit, PUSH) else null
            if (path == null) NOTHING else MasteryPlayed(listOf(DndEvent.Moved(target, path.last(), 0, path)), emptyList())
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
    return dealt(target, attacker, mapOf(type to amount), critical = false, rulebook, dice, nonmagicalAttack = missing.attacksNonmagically(action, rulebook))
}

/** The modifier of the ability [this] character uses its weapon for [action] with; 0 for an action with no weapon. */
internal fun Actor.weaponModifier(action: KnownAction.Id, rulebook: Rulebook): Int {
    val build = build ?: return 0
    val weapon = weaponOf(action)?.let(rulebook::weapon) ?: return 0
    return build.abilities[attackAbility(action, rulebook) ?: weapon.abilityFor(build.abilities)].modifier
}

/** [this] character's mastery DC with its weapon for [action]: 8, the ability's modifier and the proficiency bonus. */
private fun Actor.masteryDc(action: KnownAction.Id, rulebook: Rulebook): Dc =
    Dc.of(MASTERY_DC_BASE + weaponModifier(action, rulebook) + (build?.proficiency ?: 0))

/** The weapon behind [action], by its content; null for an action no weapon makes. */
internal fun weaponOf(action: KnownAction.Id): ContentId? = when (action) {
    is KnownAction.Id.Wielded -> action.weapon
    is KnownAction.Id.Thrown -> action.weapon
    is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

private val SLOWED = ActiveEffect.What.Changes(Modifier.Slowed)

private val CLEAVED = Actor.TurnMark.of("mastery:cleave")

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
