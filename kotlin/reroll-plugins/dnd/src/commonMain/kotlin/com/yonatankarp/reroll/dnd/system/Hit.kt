package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * [attacker]'s hit with its [action] on [target], dealt: every damage die rolled twice over on a Critical Hit. A stat
 * block's dice for a roll with Advantage, or a rogue's Sneak Attack dice, are rolled first and added to the first
 * damage, and so is what the attacker's effects add to a weapon attack's ([damageBonus]), as Rage Damage, never doubled.
 * Once a turn, Savage Attacker rolls a weapon's first damage twice and keeps the higher. An attack
 * [withoutModifier] deals none of the weapon's ability modifier above 0 with its first damage. The damage of each type,
 * at least 0, is then dealt type by type in the order the attack lists them, as [dealt] does. A levelled spell deals
 * the damage of the [slot] it was cast with. Each mark the attacker left on the target ([marksBy]) rolls its dice, twice
 * over on a Critical Hit, after the attack's own and deals them after it. The spell then leaves its rider on the target,
 * as [riderOf] says.
 */
internal fun DndState.hit(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    critical: Boolean,
    edge: Edge,
    withoutModifier: Boolean,
    slot: Spell.Level?,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val hitting = actors.getValue(attacker)
    val known = hitting.knownActions(rulebook).single { it.id == action }.attack.damage
    // A levelled spell deals the damage of the slot it was cast with.
    val damages = slot?.let { listOf(checkNotNull(hitting.spellOf(action)) { "$action casts no spell" }.damageWith(it)) }
        ?: known
    val numbers = hitting.numbers(rulebook)
    val times = if (critical) CRITICAL else 1
    val advantageDamage = hitting.monster?.let { statBlock -> rulebook.monster(statBlock)?.advantageDamage }
    val sneak = sneakAttack(hitting, action, actors.getValue(target), edge, rulebook)
    val extra = (advantageDamage?.takeIf { edge == Edge.Advantage }?.roll(dice, times) ?: 0) +
        (sneak?.dice?.roll(numbers, dice, times) ?: 0)
    // A weapon's damage, not a spell's.
    val savage = !action.isSpell && hitting.build?.passives.orEmpty().contains(Passive.SavageAttacker) &&
        SAVAGE_ATTACKER !in hitting.usedThisTurn
    val events = mutableListOf<Occurrence<DndEvent>>()
    if (sneak != null) events += Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, SNEAK_ATTACK))
    if (savage) events += Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, SAVAGE_ATTACKER))
    // An attack without its modifier deals none of the weapon's ability modifier above 0.
    val unmodified = if (withoutModifier) maxOf(0, hitting.weaponModifier(action, rulebook)) else 0
    val bonus = hitting.damageBonus(action, rulebook)
    val byType = linkedMapOf<DamageType, Int>()
    damages.forEachIndexed { index, damage ->
        val roll = { damage.amount.roll(numbers, dice, times) }
        val first = if (index == 0) extra + bonus - unmodified else 0
        val rolled = (if (savage && index == 0) maxOf(roll(), roll()) else roll()) + first
        byType[damage.type] = (byType[damage.type] ?: 0) + maxOf(0, rolled)
    }
    // The marks the attacker left on the target, each rolled after the attack's own damage and dealt after it.
    val marks = actors.getValue(target).marksBy(attacker).map { mapOf(it.type to it.dice.roll(dice, times)) }
    val rider = riderOf(hitting, action, target, slot).map { Occurrence.Own(it) }
    return (listOf(byType) + marks).fold(events.toList()) { so, hits -> so + after(so).dealt(target, hits, critical, rulebook, dice) } + rider
}

/**
 * [hits] of damage by type dealt to [target] one after another, each on the creature as the last left it: what its
 * defences make of each, a party member's share of what hurts it, and what that does; then, once they hurt it, the
 * saves damage gives it again ([savedOnDamage]).
 */
internal fun DndState.dealt(
    target: ActorId,
    hits: Map<DamageType, Int>,
    critical: Boolean,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    var state = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    for ((type, amount) in hits) {
        val now = state.actors.getValue(target)
        val dealt = when (val taken = now.damageResponse(rulebook).taken(amount, type)) {
            is DamageTaken.Healed -> healedBy(now, taken.amount, rulebook)
            is DamageTaken.Hurt -> hurtBy(now, state.partyShare(now, taken.amount), type, critical, rulebook)
        }
        events += dealt
        state = state.after(dealt)
    }
    if (events.damageTo(target) <= 0) return events
    return events + state.savedOnDamage(state.actors.getValue(target), rulebook, dice).map { Occurrence.Own(it) }
}

/** Damage absorbed heals instead, up to the maximum, and not at all while the creature can't heal. */
private fun healedBy(target: Actor, amount: Int, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val healed = if (target.cannotHeal) 0 else minOf(amount, target.maxHp(rulebook) - target.hp)
    return if (healed > 0) listOf(Occurrence.Own(DndEvent.Healed(target.id, healed))) else emptyList()
}

/**
 * [amount] damage of [type] taken. What is left over once Temporary Hit Points and Hit Points are gone kills a party member
 * outright when it is at least the maximum; otherwise one dropping to 0 is downed, and an enemy dropping to 0 is
 * defeated.
 */
private fun hurtBy(
    target: Actor,
    amount: Int,
    type: DamageType,
    critical: Boolean,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    if (amount <= 0) return emptyList()
    val remaining = amount - target.tempHp - target.hp
    val party = target.side == Actor.Side.Party
    val massive = party && remaining >= target.maxHp(rulebook)
    val damaged = Occurrence.Own(DndEvent.Damaged(target.id, amount, critical, massive, type))
    val dropped = target.hp > 0 && remaining >= 0
    val told = when {
        !party && dropped -> NarrativeEvent.ActorDefeated(target.id)
        massive -> NarrativeEvent.ActorDefeated(target.id)
        dropped -> NarrativeEvent.ActorDowned(target.id)
        else -> null
    }
    return listOfNotNull(damaged, told?.let { Occurrence.Told(it) })
}

/** A party member's share of [amount] damage: the fight's, or the difficulty's. Anyone else takes it all. */
private fun DndState.partyShare(target: Actor, amount: Int): Int =
    if (target.side == Actor.Side.Party) (combat?.partyShare ?: difficulty.share).of(amount) else amount

/** The damage these events deal [target], all told. */
internal fun List<Occurrence<DndEvent>>.damageTo(target: ActorId): Int = sumOf { occurrence ->
    when (occurrence) {
        is Occurrence.Own -> occurrence.event.damageTo(target)
        is Occurrence.Told -> 0
    }
}

/** The damage this event deals [target]: a hurt's amount, and nothing for any other event. */
private fun DndEvent.damageTo(target: ActorId): Int = when (this) {
    is DndEvent.Damaged -> if (actor == target) amount else 0
    is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped,
    DndEvent.CombatEnded, is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed,
    is DndEvent.DamageShareLowered, is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded,
    is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended, is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged,
    is DndEvent.ExhaustedToDeath,
    is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent, is DndEvent.ResourceRestored,
    is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen, is DndEvent.InspirationGranted,
    is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.Moved, is DndEvent.SquaresSeen,
    is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp, is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.Rested,
    is DndEvent.RestFinished, is DndEvent.SurpriseSet, is DndEvent.ConcentrationStarted,
    is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced, is DndEvent.XpAwarded,
    -> 0
}

/** The state after the rules' own [events]. */
private fun DndState.after(events: List<Occurrence<DndEvent>>): DndState = events.fold(this) { state, occurrence ->
    when (occurrence) {
        is Occurrence.Own -> state.apply(occurrence.event)
        is Occurrence.Told -> state
    }
}

private val SAVAGE_ATTACKER = Actor.TurnMark.of("savage-attacker")

private const val CRITICAL = 2
