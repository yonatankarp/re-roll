package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// The actions anyone can take in a fight besides attacking: standing up, and the tactics.

/**
 * What this creature can do on its turn besides attacking and moving, in the order offered: standing up from Prone
 * when it has half its speed left to spend (or no square to spend it on), an off-hand attack, the tactics its Bonus
 * Action allows, and with its action still to spend, Dash, Dodge, shaking an ally beside it out of what holds it,
 * making a dying ally beside it Stable, searching for the foes that hid, and escaping a grapple. The player alone may
 * also Disengage, Hide, Study, Help, Grapple and Shove with its action: every other creature is played by the rules'
 * policy, which never takes them. A creature down or Incapacitated can do none of it.
 */
internal fun Actor.tactics(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val combat = state.combat ?: return emptyList()
    if (isDown || isIncapacitated) return emptyList()
    val half = (walkingSpeed(rulebook) + HALF_ROUNDING) / TEN_FEET * SQUARE
    val speed = walkSpeed(rulebook)
    val canStand = has(Condition.Prone) && half > 0 &&
        (combat.placement.positions[id] == null || feetLeft(state, rulebook) >= half)
    val canDash = speed > 0 && !has(Condition.Grappled) && !has(Condition.Restrained)
    val choices = mutableListOf<TurnChoice>()
    if (canStand) choices += TurnChoice.StandUp(half)
    choices += offHandAttacks(state, rulebook)
    if (budget.bonusAction) {
        val bonus = TurnChoice.Spending.BonusAction
        val allowed = bonusTactics(rulebook)
        // Each tactic its Bonus Action allows, in the order the rules list them.
        Tactic.entries.filter { it in allowed }.forEach { tactic ->
            when (tactic) {
                Tactic.Dash -> if (canDash) choices += TurnChoice.Dash(speed, bonus)
                Tactic.Disengage -> if (took(Tactic.Disengage) == 0) choices += TurnChoice.Disengage(bonus)
                Tactic.Dodge -> if (took(Tactic.Dodge) == 0) choices += TurnChoice.Dodge(bonus)
                Tactic.Hide -> if (mayHide(state, rulebook)) choices += TurnChoice.Hide(bonus)
            }
        }
    }
    if (!budget.action) return choices
    val action = TurnChoice.Spending.Action
    if (canDash) choices += TurnChoice.Dash(speed, action)
    choices += TurnChoice.Dodge(action)
    choices += shakeable(state)
    choices += dyingBeside(state)
    if (maySearch(state, rulebook)) choices += TurnChoice.Search
    choices += escaping(state, rulebook)
    if (id != ActorId.PLAYER) return choices
    choices += TurnChoice.Disengage(action)
    if (mayHide(state, rulebook)) choices += TurnChoice.Hide(action)
    return choices + studying(state, rulebook) + helping(state, rulebook) + grapplingAndShoving(state, rulebook)
}

/**
 * [actor] stands up from Prone: no longer Prone, having spent half its speed, rounded up to the square, on the square
 * it stands on (with no square, nothing is spent).
 */
internal fun DndState.standUp(actor: ActorId, feet: Int): List<Occurrence<DndEvent>> {
    val stood = Occurrence.Own(DndEvent.ConditionRemoved(actor, Condition.Prone))
    val square = combat?.placement?.positions?.get(actor) ?: return listOf(stood)
    return listOf(stood, Occurrence.Own(DndEvent.Moved(actor, square, feet)))
}

/** [actor] takes [tactic] with [spending]: it spends that part of its turn and is marked until its next turn. */
internal fun took(actor: ActorId, tactic: Tactic, spending: TurnChoice.Spending) = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(actor, spending.part)),
    Occurrence.Own(
        DndEvent.EffectAdded(
            actor,
            ActiveEffect(
                ActiveEffect.Source.ofTactic(spending.word(tactic)),
                actor,
                ActiveEffect.What.Took(tactic),
                ActiveEffect.Lasts.UntilCastersNextTurn,
            ),
        ),
    ),
)

/**
 * Whether [this] creature is Dodging: it took the Dodge and is neither Grappled, Restrained nor Incapacitated, and has
 * a speed to move with.
 */
internal fun Actor.dodging(rulebook: Rulebook): Boolean = took(Tactic.Dodge) > 0 && !has(Condition.Grappled) &&
    !has(Condition.Restrained) && !isIncapacitated && walkSpeed(rulebook) > 0

/** The tactics this creature can take with its Bonus Action: its stat block's, or its features', as Cunning Action's. */
internal fun Actor.bonusTactics(rulebook: Rulebook): Set<Tactic> = build?.let { build ->
    build.passives.flatMap { it.bonusTactics }.toSet()
} ?: statBlock(rulebook).bonusTactics

private const val SQUARE = 5

private const val TEN_FEET = 10

/** Added before dividing by ten feet, so that half a speed rounds up to the square. */
private const val HALF_ROUNDING = 9

/** The tactics this feature lets it take with its Bonus Action: none for any other feature. */
private val Passive.bonusTactics: Set<Tactic>
    get() = when (this) {
        is Passive.BonusTactics -> tactics
        is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, is Passive.InspirationAfterRest, is Passive.CriticalRange, is Passive.Darkvision,
        is Passive.Resistance, is Passive.SpeedBonus, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
        is Passive.SneakAttack, is Passive.SlotRecovery, is Passive.CheckBonus, is Passive.SlotHealing,
        is Passive.PreparedSpells, is Passive.FreeCasts, is Passive.ArmorTraining, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
        Passive.TwoWeaponFighting, Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, Passive.JumpsByDexterity,
        Passive.ClimbSpeed, Passive.PotentCantrip, is Passive.CantripRider, Passive.MartialTraining,
        -> emptySet()
    }
