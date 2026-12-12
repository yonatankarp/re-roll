package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The rolls of the dice the journal lists, each told against the run before it: a check, an attack, a saving throw and
 * a Death Saving Throw with the d20, what was added and what it had to reach, and damage taken with its amount and type;
 * nothing for any other event.
 */
internal class Rolls(private val names: Names) {
    fun of(event: DndEvent, before: DndState): Roll? = when (event) {
        is DndEvent.RollReported -> reported(event, before)
        is DndEvent.DeathSaveRolled -> Roll(
            names.of(event.actor, before), "Death save", "${event.total} vs $DEATH_SAVE_DC", saved(event).outcome,
        )
        is DndEvent.Damaged -> Roll(
            names.of(event.actor, before), "Damage taken",
            listOfNotNull("${event.amount}", event.type?.words).joinToString(" ") +
                if (event.critical) ", critical hit" else "",
            Roll.Outcome.None,
        )
        is DndEvent.CharacterChosen, is DndEvent.XpAwarded, is DndEvent.Rested, is DndEvent.ResourceSpent,
        is DndEvent.Healed, is DndEvent.TempHpGained, is DndEvent.EffectAdded, is DndEvent.EffectEnded, is DndEvent.HaltEnded,
        is DndEvent.EffectExtended, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath,
        is DndEvent.ConditionRemoved, is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded,
        is DndEvent.Stabilized, is DndEvent.InspirationGranted, is DndEvent.TreasureFound, is DndEvent.ItemUsed,
        is DndEvent.GoldSpent, is DndEvent.Traded, is DndEvent.GearChanged, is DndEvent.CharacterAdvanced,
        is DndEvent.BudgetSpent, is DndEvent.ActionRegained, is DndEvent.ReactionRegained,
        is DndEvent.OncePerTurnUsed, is DndEvent.ResourceRestored, is DndEvent.RestFinished, is DndEvent.SurpriseSet,
        is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.SquaresSeen,
        is DndEvent.DamageShareLowered, is DndEvent.Moved, is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp,
        DndEvent.CombatEnded, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped,
        -> null
    }

    private fun reported(event: DndEvent.RollReported, before: DndState): Roll {
        val actor = names.of(event.actor, before)
        val outcome = event.success.outcome
        return when (val against = event.against) {
            is DndEvent.RollReported.Against.Check -> Roll(
                actor, against.made?.let { "${madeWith(it)} check" } ?: "Check",
                math(event.natural, event.total, "DC ${against.dc.value}"), outcome,
            )
            is DndEvent.RollReported.Against.Save -> Roll(
                actor, "${against.ability.words} save", math(event.natural, event.total, "DC ${against.dc.value}"),
                outcome,
            )
            is DndEvent.RollReported.Against.Attack -> {
                val with = against.action?.let { names.actionOf(event.actor, it, before) } ?: "Attack"
                // A natural 1 or 20 decides an attack whatever the total, so the math says why.
                val natural = event.natural.takeIf { it == D20Face.ONE || it == D20Face.TWENTY }?.let { ", natural $it" }
                Roll(
                    actor, "$with → ${names.of(against.target, before)}",
                    math(event.natural, event.total, "AC ${against.armorClass}") + natural.orEmpty(), outcome,
                )
            }
        }
    }

    /** What a check was made with: its skill, or its ability for a plain one. */
    private fun madeWith(made: DndEvent.RollReported.Against.Check.Made): String = when (made) {
        is DndEvent.RollReported.Against.Check.Made.WithSkill -> made.skill.words
        is DndEvent.RollReported.Against.Check.Made.OfAbility -> made.ability.words
        is DndEvent.RollReported.Against.Check.Made.ToEscape -> made.skill.words
        is DndEvent.RollReported.Against.Check.Made.ToStudy -> made.skill.words
    }

    /** Whether a Death Saving Throw succeeded: a natural 20 always, a natural 1 never, else a total of 10 or more. */
    private fun saved(event: DndEvent.DeathSaveRolled): Boolean = when (event.counts) {
        D20Face.TWENTY -> true
        D20Face.ONE -> false
        else -> event.total >= DEATH_SAVE_DC
    }

    private val Boolean.outcome: Roll.Outcome get() = if (this) Roll.Outcome.Success else Roll.Outcome.Failure

    private companion object {
        const val DEATH_SAVE_DC = 10
    }
}

/** "14 + 5 = 19 vs AC 15": the die, what was added to it, unless nothing was, and what it had to reach. */
private fun math(natural: D20Face, total: Int, against: String): String {
    val bonus = total - natural.value
    val added = when {
        bonus == 0 -> "$natural"
        bonus > 0 -> "$natural + $bonus = $total"
        else -> "$natural − ${-bonus} = $total"
    }
    return "$added vs $against"
}
