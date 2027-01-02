package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.fogged
import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.fog.seenFrom
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// What the party sees for the first time as a step of the rules lands, in a fight fogged or starting.

/**
 * [result] with what the party sees for the first time once its events land, as one more event: what it sees then, and
 * for each party member that walked, what it saw from each square of the way. Then, if the party now sees a foe it
 * did not, the fight's share of damage weighed again on the foes it sees, kept only if lower. Nothing is added to a
 * step with no events, nor in a fight with no fog.
 */
internal fun DndState.revealing(result: Stepped, rulebook: Rulebook): Stepped {
    val events = result.events
    val starts = events.any { it.own?.startsAFight == true }
    if (events.isEmpty() || (!fogged && !starts)) return result
    val after = events.fold(this) { state, it -> it.own?.let(state::apply) ?: state }
    val picture = after.combat?.picture ?: return result
    val seen = after.partySight(rulebook).squares.toMutableSet()
    for (occurrence in events) {
        val moved = occurrence.own?.moved ?: continue
        val walker = actors[moved.actor] ?: continue
        val walked = after.actors[moved.actor] ?: continue
        if (walker.side != Actor.Side.Party || moved.feet <= 0) continue
        val path = moved.path.drop(1).ifEmpty { walker.squaresToMove(this, rulebook).find { it.reach.square == moved.to }?.reach?.path.orEmpty() }
        path.forEach { seen += after.seenFrom(walked, it, rulebook) }
    }
    val known = after.revealed[picture.id].orEmpty()
    val cells = seen.map { Square(it.x + picture.corner.x, it.y + picture.corner.y) }
        .filterTo(mutableSetOf()) { it !in known }
    val added = listOfNotNull(
        cells.takeIf { it.isNotEmpty() }?.let { Occurrence.Own(DndEvent.SquaresSeen(picture.id, it)) },
        reweighed(after, rulebook)?.let { Occurrence.Own(it) },
    )
    return if (added.isEmpty()) result else SystemResult(events + added, result.next)
}

/**
 * The fight's share of damage weighed again when the party in [after] sees a foe it did not see here: weighed at the
 * difficulty's own share on all the foes it sees then, and kept only if lower than the fight's.
 */
internal fun DndState.reweighed(after: DndState, rulebook: Rulebook): DndEvent.DamageShareLowered? {
    val combat = after.combat ?: return null
    val earlier = if (this.combat != null) partySight(rulebook).foes else emptySet()
    if (after.partySight(rulebook).foes.none { it !in earlier }) return null
    val current = combat.partyShare?.fraction ?: after.difficulty.share.fraction
    val share = after.unweighed().weighedShare(rulebook) ?: return null
    return if (share.fraction < current - LEEWAY) DndEvent.DamageShareLowered(share) else null
}

/** How much less a share must be to count as lower, so that the same share weighed twice is never lower. */
private const val LEEWAY = 1e-9

/** The rules' own event this occurrence holds; null for a narrative one. */
private val Occurrence<DndEvent>.own: DndEvent?
    get() = when (this) {
        is Occurrence.Own -> event
        is Occurrence.Told -> null
    }

/** Whether this event starts a fight. */
private val DndEvent.startsAFight: Boolean
    get() = when (this) {
        is DndEvent.CombatStarted -> true
        is DndEvent.Damaged, is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled,
        is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed, is DndEvent.DamageShareLowered,
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath, is DndEvent.OrdealChanged, is DndEvent.Revived, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared, is DndEvent.InspirationSpent, is DndEvent.Moved, is DndEvent.SquaresSeen,
        is DndEvent.WeaponThrown, is DndEvent.AttackLost, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded, is DndEvent.ItemPickedUp, is DndEvent.ObjectDamaged, is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged, is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.ChargesSpent, is DndEvent.ChargesRegained, is DndEvent.FuelKept,
        is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet, is DndEvent.ConditionPending, is DndEvent.ApartChanged, is DndEvent.ConcentrationStarted,
        is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced, is DndEvent.XpAwarded, is DndEvent.Approved, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped,
        DndEvent.CombatEnded, is DndEvent.Retreated, is DndEvent.LeftFight, is DndEvent.MonstersArrived, is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted,
        is DndEvent.ToolMissing, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
        -> false
    }

/** This event when it is a move; null for any other. */
private val DndEvent.moved: DndEvent.Moved?
    get() = when (this) {
        is DndEvent.Moved -> this
        is DndEvent.Damaged, is DndEvent.RollReported, is DndEvent.Healed, is DndEvent.DeathSaveRolled,
        is DndEvent.TreasureFound, is DndEvent.BudgetSpent, is DndEvent.OncePerTurnUsed, is DndEvent.DamageShareLowered,
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath, is DndEvent.OrdealChanged, is DndEvent.Revived, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared, is DndEvent.InspirationSpent, is DndEvent.CombatStarted,
        is DndEvent.SquaresSeen, is DndEvent.WeaponThrown, is DndEvent.AttackLost, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded, is DndEvent.ItemPickedUp, is DndEvent.ObjectDamaged, is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged, is DndEvent.Traded,
        is DndEvent.ItemUsed, is DndEvent.ChargesSpent, is DndEvent.ChargesRegained, is DndEvent.FuelKept, is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet, is DndEvent.ConditionPending, is DndEvent.ApartChanged,
        is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced,
        is DndEvent.XpAwarded, is DndEvent.Approved, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped, DndEvent.CombatEnded, is DndEvent.Retreated, is DndEvent.LeftFight, is DndEvent.MonstersArrived,
        is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted, is DndEvent.ToolMissing, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
        -> null
    }
