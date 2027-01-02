package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.view.words.BLOW
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The rolls of the dice the journal lists, each told against the run before it, and whether a foe of the party rolled
 * it (for damage, took it): a check, an attack, a saving throw and a Death Saving Throw with the d20 that counted and
 * what was added, never what it had to reach, which stays behind the DM's screen; an attack, on a creature or an object on the map, as a hit or a miss; damage taken,
 * by a creature with its amount and type, by an object with its amount; a Hit Die rolled, its die and what was added;
 * nothing for any other event. A roll of a die that counted tells what was added to it, and is told as the DM tells it
 * ([told]).
 */
internal class Rolls(private val names: Names) {
    fun of(event: DndEvent, before: DndState): Roll? = when (event) {
        is DndEvent.RollReported -> reported(event, before)
        is DndEvent.ObjectDamaged -> Roll(
            names.objectOf(event.thing, before).replaceFirstChar(Char::uppercaseChar), "Damage taken", "${event.amount}",
            Roll.Outcome.None,
        )
        is DndEvent.DeathSaveRolled -> Roll(
            names.of(event.actor, before), "Death save", "${event.total}", event.saved.outcome,
            Roll.Kept(Die.D20.sides, event.counts.value), foe(event.actor, before), bonus = event.total - event.counts.value,
        ).told(names.shortOf(event.actor, before))
        is DndEvent.Damaged -> Roll(
            names.of(event.actor, before), "Damage taken",
            listOfNotNull("${event.amount}", event.type?.words).joinToString(" ") +
                if (event.critical) ", critical hit" else "",
            Roll.Outcome.None, foe = foe(event.actor, before),
        )
        is DndEvent.DieRolled -> Roll(
            names.of(event.actor, before), "Hit Die", sum(event.face, event.total), Roll.Outcome.None,
            Roll.Kept(event.sides, event.face), foe(event.actor, before), bonus = event.bonus,
        ).told(names.shortOf(event.actor, before))
        is DndEvent.CharacterChosen, is DndEvent.XpAwarded, is DndEvent.Approved, is DndEvent.Rested, is DndEvent.ResourceSpent,
        is DndEvent.Healed, is DndEvent.TempHpGained, is DndEvent.EffectAdded, is DndEvent.EffectEnded, is DndEvent.HaltEnded,
        is DndEvent.EffectExtended, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath, is DndEvent.OrdealChanged, is DndEvent.ApartChanged, is DndEvent.Revived,
        is DndEvent.ConditionRemoved, is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded,
        is DndEvent.Stabilized, is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared, is DndEvent.TreasureFound, is DndEvent.ItemUsed, is DndEvent.FuelKept,
        is DndEvent.GoldSpent, is DndEvent.Traded, is DndEvent.GearChanged, is DndEvent.CharacterAdvanced,
        is DndEvent.BudgetSpent, is DndEvent.ActionRegained, is DndEvent.ReactionRegained,
        is DndEvent.OncePerTurnUsed, is DndEvent.ResourceRestored, is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet, is DndEvent.ConditionPending,
        is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.SquaresSeen,
        is DndEvent.DamageShareLowered, is DndEvent.Moved, is DndEvent.WeaponThrown, is DndEvent.AttackLost, is DndEvent.SearchedBlind, is DndEvent.Warded, is DndEvent.ItemPickedUp,
        DndEvent.CombatEnded, is DndEvent.Retreated, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
        is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted, is DndEvent.LeftFight, is DndEvent.MonstersArrived,
        is DndEvent.ToolMissing, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
        is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged,
        -> null
    }

    private fun reported(event: DndEvent.RollReported, before: DndState): Roll? {
        val actor = names.of(event.actor, before)
        val outcome = event.success.outcome
        val kept = Roll.Kept(Die.D20.sides, event.natural.value)
        val foe = foe(event.actor, before)
        // shortcut: a die that counts as more than it shows is thrown with no sum beside it, as the table sums from the
        // face shown; upgrade when a shown roll carries the face it counts as.
        val bonus = if (event.counted == null) event.total - event.natural.value else null
        return when (val against = event.against) {
            is DndEvent.RollReported.Against.Check -> Roll(
                actor, against.made?.let { "${madeWith(it)} check" } ?: "Check",
                sum(event.natural.value, event.total, event.counted?.value), outcome, kept, foe, bonus = bonus,
            ).told(names.shortOf(event.actor, before))
            is DndEvent.RollReported.Against.Save -> Roll(
                actor, "${against.ability.words} save", sum(event.natural.value, event.total),
                outcome, kept, foe, bonus = bonus,
            ).told(names.shortOf(event.actor, before))
            is DndEvent.RollReported.Against.Object -> {
                val natural = event.natural.takeIf { it == D20Face.ONE || it == D20Face.TWENTY }?.let { ", natural $it" }
                val with = names.actionOf(event.actor, against.action, before)
                val at = names.objectOf(against.thing, before)
                Roll(
                    actor, "$with → $at",
                    sum(event.natural.value, event.total) + natural.orEmpty(),
                    if (event.success) Roll.Outcome.Hit else Roll.Outcome.Miss, kept, foe,
                    bonus = bonus,
                ).told(names.shortOf(event.actor, before), against.outcome.critical, names.nounOf(event.actor, against.action, before), at)
            }
            is DndEvent.RollReported.Against.Attack -> {
                val with = against.action?.let { names.actionOf(event.actor, it, before) } ?: "Attack"
                val at = names.of(against.target, before)
                // A natural 1 or 20 decides an attack whatever the total, so the math says why.
                val natural = event.natural.takeIf { it == D20Face.ONE || it == D20Face.TWENTY }?.let { ", natural $it" }
                Roll(
                    actor, "$with → $at",
                    sum(event.natural.value, event.total) + natural.orEmpty(),
                    if (event.success) Roll.Outcome.Hit else Roll.Outcome.Miss, kept, foe,
                    bonus = bonus,
                ).told(
                    names.shortOf(event.actor, before), against.outcome.critical,
                    against.action?.let { names.nounOf(event.actor, it, before) } ?: BLOW, names.shortOf(against.target, before),
                )
            }
        }
    }

    /** What a check was made with: its skill, its tool with the skill beside it, or its ability for a plain one. */
    private fun madeWith(made: DndEvent.RollReported.Against.Check.Made): String = when (made) {
        is DndEvent.RollReported.Against.Check.Made.WithSkill -> made.skill.words
        is DndEvent.RollReported.Against.Check.Made.OfAbility -> made.ability.words
        is DndEvent.RollReported.Against.Check.Made.WithTool ->
            names.nameOf(made.tool) + made.skill?.let { " (${it.words})" }.orEmpty()
        is DndEvent.RollReported.Against.Check.Made.ToEscape -> made.skill.words
        is DndEvent.RollReported.Against.Check.Made.ToStudy -> made.skill.words
    }

    /** Whether [actor] stood against the party just before it rolled. */
    private fun foe(actor: ActorId, before: DndState): Boolean = before.actors[actor]?.side == Actor.Side.Enemy

    private val Boolean.outcome: Roll.Outcome get() = if (this) Roll.Outcome.Success else Roll.Outcome.Failure

    /** Whether an attack with this outcome landed a Critical Hit. */
    private val AttackOutcome.critical: Boolean get() = when (this) {
        AttackOutcome.Miss -> false
        is AttackOutcome.Hit -> critical
    }
}

/** What a Death Saving Throw has to reach. */
private const val DEATH_SAVE_DC = 10

/** Whether a Death Saving Throw succeeded: a natural 20 always, a natural 1 never, else a total of 10 or more. */
internal val DndEvent.DeathSaveRolled.saved: Boolean
    get() = when (counts) {
        D20Face.TWENTY -> true
        D20Face.ONE -> false
        else -> total >= DEATH_SAVE_DC
    }

/**
 * "5 + 2 = 7": the die and what was added to it, unless nothing was; where the die [counted] as more than it shows,
 * "4 (counts as 10) + 7 = 17".
 */
private fun sum(face: Int, total: Int, counted: Int? = null): String {
    val counts = counted ?: face
    val die = if (counted == null) "$face" else "$face (counts as $counted)"
    return when {
        total == counts -> die
        total > counts -> "$die + ${total - counts} = $total"
        else -> "$die − ${counts - total} = $total"
    }
}
