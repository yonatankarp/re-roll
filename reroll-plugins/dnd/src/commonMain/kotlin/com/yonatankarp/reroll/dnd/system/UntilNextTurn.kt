package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState

// What a feature decided at the first attack roll of a turn changes until its user's next turn starts, as Reckless
// Attack. The user's marks for its turn hold it, since they too are gone as its next turn starts, one passed over while
// it is Stable among them.

/** The mark of a turn on which its creature, one with a feature decided at the first attack roll, has made an attack roll. */
internal val ATTACK_ROLLED: Actor.TurnMark = Actor.TurnMark.of("attack-rolled")

/** The mark of a turn that ended with a feature decided on and no attack roll made, so that it changes nothing. */
private val LAPSED: Actor.TurnMark = Actor.TurnMark.of("first-attack-lapsed")

/** The mark of the feature used as [use] until its user's next turn starts. */
internal val TurnChoice.UseFeature.untilNextTurnMark: Actor.TurnMark get() = Actor.TurnMark.of(source.toString())

/**
 * Whether [this] creature may still decide on a feature that lasts until its next turn starts: before its first attack
 * roll of the turn, with an action or a Bonus Action left to make one with.
 */
// shortcut: it is decided before the attack is chosen, not as its roll is made, weaker than printed: the player commits
// to it knowing neither the target nor what else changes before the roll. Upgrade when a roll can ask before it is made.
internal val Actor.hasItsFirstAttackRollAhead: Boolean
    get() = ATTACK_ROLLED !in usedThisTurn && (budget.action || budget.bonusAction)

/** The mark [this] creature's attack roll leaves on its own turn, its first of the turn, where a feature is decided by then. */
internal fun Actor.firstAttackRollMark(state: DndState): DndEvent.OncePerTurnUsed? {
    if (state.combat?.current != id || ATTACK_ROLLED in usedThisTurn || untilNextTurnUses().isEmpty()) return null
    return DndEvent.OncePerTurnUsed(id, ATTACK_ROLLED)
}

/**
 * The mark [this] creature's turn leaves as it ends with such a feature decided on and no attack roll made: the first
 * attack roll of the turn never came, so one made after it, as a Reaction to a Legendary Action, decides nothing.
 */
internal fun Actor.lapseAsItsTurnEnds(): DndEvent.OncePerTurnUsed? =
    DndEvent.OncePerTurnUsed(id, LAPSED).takeIf { ATTACK_ROLLED !in usedThisTurn && changedUntilNextTurn().isNotEmpty() }

// shortcut: a Finesse weapon always goes by the better of its two abilities, so a barbarian of higher Dexterity has no
// Advantage with one, weaker than printed: it can't choose Strength for it. Upgrade when that ability can be chosen.

/**
 * Whether [this] creature's attack rolls with the ability its [action] uses in [state] have Advantage from
 * such a feature: from the attack roll that decides it on, so on another's turn only once one was made on its own.
 */
internal fun Actor.attacksRecklessly(action: KnownAction.Id, state: DndState, rulebook: Rulebook): Boolean {
    if (state.combat?.current != id && ATTACK_ROLLED !in usedThisTurn) return false
    val ability = attackAbility(action, rulebook) ?: return false
    return Feature.Activation.Effect.Lasting.Change.AdvantageOnAttacks(ability) in changedUntilNextTurn()
}

/** Whether attack rolls against [this] creature have Advantage from such a feature, once it made the attack roll that decides it. */
internal val Actor.isOpenSinceItsAttack: Boolean
    get() = ATTACK_ROLLED in usedThisTurn && Feature.Activation.Effect.Lasting.Change.OpenToAttacks in changedUntilNextTurn()

/** Whether [mark] is the one [this] creature's decision to attack recklessly leaves on its turn. */
fun Actor.attacksRecklesslyBy(mark: Actor.TurnMark): Boolean = untilNextTurnUses().any { (use, _) -> use.untilNextTurnMark == mark }

/** What the features [this] creature decided on since its last turn started change. */
private fun Actor.changedUntilNextTurn(): List<Feature.Activation.Effect.Lasting.Change> =
    if (LAPSED in usedThisTurn) {
        emptyList()
    } else {
        untilNextTurnUses().filter { (use, _) -> use.untilNextTurnMark in usedThisTurn }.flatMap { (_, effect) -> effect.changes }
    }

/** The ways of using [this] creature's features that last until its next turn starts, with what each changes. */
private fun Actor.untilNextTurnUses(): List<Pair<TurnChoice.UseFeature, Feature.Activation.Effect.Lasting>> =
    build?.features.orEmpty().flatMap { feature ->
        feature.activations.mapIndexedNotNull { index, activation ->
            (activation.effect as? Feature.Activation.Effect.Lasting)?.takeIf { it.untilNextTurn }
                ?.let { TurnChoice.UseFeature(id, feature.id, index, feature.name) to it }
        }
    }
