package com.yonatankarp.reroll.dnd.view.cue

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.LEGENDARY_RESISTANCE
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.knownActions
import com.yonatankarp.reroll.dnd.system.legendaryOptionNamed
import com.yonatankarp.reroll.dnd.system.legendaryResistanceLeft
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.line.Lines
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.ofTheParty
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * What the board plays of each thing that happens in a fight, read against the run [before][of] it and after it: an
 * attack, a check or a Death Saving Throw rolled, an attack lost, a save resisted, a use of Legendary Resistance, a Legendary Action, damage taken, a condition gained, Hit Points
 * regained, a fighter down or revived, the fight's start and end, a spell slot spent, the turn passing and a step. Nothing out of
 * a fight, and nothing of a foe the party sees neither before nor after, but for its attack on the party; the [roll]
 * of the dice an event rolled is the journal's.
 */
internal class Cues(
    private val rulebook: Rulebook,
    private val names: Names,
    private val lines: Lines,
    private val roll: (DndEvent, DndState) -> Roll?,
) {
    // shortcut: no Lair cue, as no lair actions play: SRD 5.2.1 prints none and srd52 writes none, only a lair's
    // counts; add one when a 2024 stat block's lair actions are data (#362).
    fun of(occurrence: Occurrence<DndEvent>, before: DndState): Cue? {
        val own = (occurrence as? Occurrence.Own)?.event
        if (before.combat == null && own !is DndEvent.CombatStarted) return null
        val after = own?.let(before::apply) ?: before
        val cue = when (occurrence) {
            is Occurrence.Told -> told(occurrence, before)
            is Occurrence.Own -> own(occurrence, before, after)
        } ?: return null
        val hidden = fighterOf(cue)?.let { unseen(it, before, after) } == true &&
            !(cue is Cue.Rolled && cue.at?.let { before.actors[it]?.ofTheParty } == true)
        return cue.takeUnless { hidden }
    }

    private fun told(occurrence: Occurrence.Told, before: DndState): Cue? = when (val event = occurrence.event) {
        is NarrativeEvent.ActorDowned -> lines.of(occurrence, before)?.let { Cue.Down(event.actor, it) }
        is NarrativeEvent.ActorDefeated -> lines.of(occurrence, before)?.let { Cue.Down(event.actor, it) }
        is NarrativeEvent.EncounterEnded -> Cue.Ended(
            when (event.outcome) {
                Encounter.Outcome.Victory -> Cue.Outcome.Victory
                Encounter.Outcome.Defeat -> Cue.Outcome.Defeat
                Encounter.Outcome.Flee -> Cue.Outcome.Over
            },
        )
        NarrativeEvent.PartyDefeated -> Cue.Ended(Cue.Outcome.Defeat)
        is NarrativeEvent.EncounterStarted, is NarrativeEvent.LevelGained, NarrativeEvent.GmOpportunity -> null
    }

    private fun own(occurrence: Occurrence.Own<DndEvent>, before: DndState, after: DndState): Cue? {
        fun said() = lines.of(occurrence, before)
        return when (val event = occurrence.event) {
            is DndEvent.RollReported -> rolled(event, before)
            is DndEvent.DeathSaveRolled -> roll(event, before)?.let { Cue.Rolled(event.actor, null, it) }
            // shortcut: no dice, since Damaged does not carry the attack's damage dice; add them if it ever does (#238).
            is DndEvent.Damaged -> said()?.let { Cue.Hurt(event.actor, event.amount, it, event.critical, health(event.actor, after)) }
            is DndEvent.Healed -> said()?.let { Cue.Healed(event.actor, event.amount, it, health(event.actor, after)) }
            // Coming back plays as a rising of its own, to the Hit Points it revives with.
            is DndEvent.Revived -> said()?.let { Cue.Rose(event.actor, it, health(event.actor, after)) }
            is DndEvent.AttackLost -> said()?.let { Cue.Lost(event.attacker, it) }
            // Hiding marks its creature hidden, not with the Invisible it also gives, as on the old board.
            is DndEvent.EffectAdded -> (event.effect.what as? ActiveEffect.What.Has)?.takeIf { event.effect.source != HIDING }?.let { has ->
                said()?.let { Cue.Gained(event.actor, has.condition.name, it) }
            }
            is DndEvent.ResourceSpent -> when {
                event.resource is Actor.Resource.SpellSlot -> Cue.Cast(event.actor, said())
                // A save failed with or without a roll and turned into a success: told by the use spent alone.
                event.resource == LEGENDARY_RESISTANCE -> after.actors[event.actor]?.legendaryResistanceLeft(rulebook, after.combat)?.let { left ->
                    said()?.let { Cue.LegendaryResistance(event.actor, left, it) }
                }
                // A Legendary Action plays as the option taken, told by the use of its own pool, spent right after the
                // monster's use of its Legendary Actions.
                else -> before.actors[event.actor]?.legendaryOptionNamed(event.resource, rulebook)?.let { option ->
                    said()?.let { Cue.Legendary(event.actor, option, it) }
                }
            }
            is DndEvent.CombatStarted -> Cue.Began(
                when (before.surprise) {
                    Actor.Side.Party -> Cue.Surprised.Party
                    Actor.Side.Enemy -> Cue.Surprised.Foes
                    null -> null
                },
            )
            DndEvent.TurnAdvanced -> after.combat?.let { Cue.Turned(it.current) }
            is DndEvent.Moved -> Cue.Moved(
                event.actor, Combat.Square(event.to.x, event.to.y), event.path.map { Combat.Square(it.x, it.y) },
            )
            is DndEvent.CharacterChosen, is DndEvent.XpAwarded, is DndEvent.Approved, is DndEvent.Rested, is DndEvent.TempHpGained,
            is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended, is DndEvent.ExhaustionChanged,
            is DndEvent.ExhaustedToDeath, is DndEvent.ConditionRemoved, is DndEvent.ConcentrationStarted,
            is DndEvent.ConcentrationEnded, is DndEvent.Stabilized, is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared,
            is DndEvent.TreasureFound, is DndEvent.ItemUsed, is DndEvent.ChargesSpent, is DndEvent.ChargesRegained, is DndEvent.FuelKept, is DndEvent.GoldSpent, is DndEvent.Traded,
            is DndEvent.GearChanged, is DndEvent.CharacterAdvanced, is DndEvent.BudgetSpent, is DndEvent.ActionRegained,
            is DndEvent.ReactionRegained, is DndEvent.OncePerTurnUsed, is DndEvent.ResourceRestored,
            is DndEvent.RestFinished, is DndEvent.SurpriseSet, is DndEvent.ConditionPending, is DndEvent.InspirationSpent, is DndEvent.SquaresSeen,
            is DndEvent.DamageShareLowered, is DndEvent.WeaponThrown, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded,
            is DndEvent.ItemPickedUp, DndEvent.CombatEnded, is DndEvent.Retreated,
            is DndEvent.InitiativeSwapped, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut,
            is DndEvent.EffectNarrowed, is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted, is DndEvent.ToolMissing,
            is DndEvent.TimePassed, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
            is DndEvent.OrdealChanged, is DndEvent.ApartChanged,
            -> null
            // shortcut: a foe arriving or leaving plays nothing, as no Cue tells either, so the board shows it only once
            // the moment's cues have played; add a cue for each if the board should play them (#348).
            is DndEvent.MonstersArrived, is DndEvent.LeftFight -> null
            // shortcut: an object damaged or destroyed plays nothing, as the board draws no objects yet; add cues with
            // the board's things (#356 S3e).
            is DndEvent.ObjectDamaged, is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged -> null
        }
    }

    /**
     * An attack or a check as the die rolled at its target, the attack by what it was made with; a save only once it
     * succeeds, as resisted, told by the ability it was made with.
     */
    private fun rolled(event: DndEvent.RollReported, before: DndState): Cue? = when (val against = event.against) {
        is DndEvent.RollReported.Against.Attack -> roll(event, before)?.let {
            Cue.Rolled(event.actor, against.target, it, against.action?.let { action -> attack(event.actor, action, before) })
        }
        is DndEvent.RollReported.Against.Check -> roll(event, before)?.let { Cue.Rolled(event.actor, null, it) }
        // shortcut: told by the ability saved with, as RollReported does not name the spell or effect resisted; name
        // it once the event keeps it.
        is DndEvent.RollReported.Against.Save -> if (event.success) {
            val what = "${against.ability.words} save"
            Cue.Resisted(event.actor, what, "${names.of(event.actor, before)} succeeds on the $what.")
        } else {
            null
        }
        // shortcut: an attack on an object plays no roll on the board, which draws no objects yet (#356 S3e).
        is DndEvent.RollReported.Against.Object -> null
    }

    /** An attack by its name, made as a spell, as a throw or by how far the action reaches. */
    private fun attack(by: ActorId, action: KnownAction.Id, before: DndState): Cue.Rolled.Attack {
        val reach = before.actors[by]?.knownActions(rulebook)?.find { it.id == action }?.attack?.range
        val style = when {
            action.isSpell -> Cue.Rolled.Attack.Style.Spell
            action is KnownAction.Id.Thrown || reach?.isMelee == false -> Cue.Rolled.Attack.Style.Ranged
            else -> Cue.Rolled.Attack.Style.Melee
        }
        return Cue.Rolled.Attack(names.actionOf(by, action, before), style)
    }

    private fun health(id: ActorId, after: DndState): Float? =
        after.actors[id]?.let { (it.hp.toFloat() / it.maxHp(rulebook)).coerceIn(0f, 1f) }

    private fun unseen(id: ActorId, before: DndState, after: DndState) = names.unseen(id, before) && names.unseen(id, after)

    /** The fighter [cue] plays on: the one rolling, losing its attack, hurt, healed or risen, under a condition, down, casting, on its turn or stepping. */
    private fun fighterOf(cue: Cue): ActorId? = when (cue) {
        is Cue.Rolled -> cue.by
        is Cue.Hurt -> cue.fighter
        is Cue.Gained -> cue.fighter
        is Cue.Healed -> cue.fighter
        is Cue.Rose -> cue.fighter
        is Cue.Lost -> cue.fighter
        is Cue.Down -> cue.fighter
        is Cue.Cast -> cue.fighter
        is Cue.Turned -> cue.fighter
        is Cue.Moved -> cue.fighter
        is Cue.Resisted -> cue.fighter
        is Cue.Legendary -> cue.fighter
        is Cue.LegendaryResistance -> cue.fighter
        is Cue.Began, is Cue.Ended, is Cue.Lair -> null
    }
}

/** Where the Invisible condition a creature that hid is under comes from. */
private val HIDING = ActiveEffect.Source.ofTactic("hide")
