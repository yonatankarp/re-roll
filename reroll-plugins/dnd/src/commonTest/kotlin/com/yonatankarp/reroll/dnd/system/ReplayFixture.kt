package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// The shipped fights played to their end, as the engine plays them, with the cleric or the fighter pregen.

/** What a replay is played on: the [rules], the shipped fights by their names and the pregens by their names. */
class PlayedOn(val rules: DndSystem, val fights: Map<String, DndEncounter>, val pregens: Map<String, Pregen>)

/** The rules the replays were scripted on, with the shipped fights and the pregens they are tested with. */
val THE_FIXTURES = PlayedOn(
    THE_RULES,
    mapOf("roadside" to ROADSIDE_FIGHT, "rearguard" to REARGUARD_FIGHT),
    mapOf("cleric" to SRD_CLERIC, "fighter" to SRD_FIGHTER, "rogue" to SRD_ROGUE),
)

/**
 * [replay]'s run at its difficulty once its fight has begun on start-0, at the share of damage the fight was weighed at,
 * played [on] the fixtures unless told otherwise.
 */
fun aFightBegun(replay: Replay, on: PlayedOn = THE_FIXTURES): DndState {
    val run = on.rules.createRun(setup(mapOf(DIFFICULTY to Option.Id(replay.difficulty))))
    val chosen = run.after(
        on.rules.runFrame(
            requireNotNull(on.rules.nextDecision(run)).answered(optionFor(on.pregens.getValue(replay.pregen))), run, noDice(),
        ).events,
    )
    return chosen.fighting(on.fights.getValue(replay.encounter), "start-0", on.rules)
}

/** The script's answer: the first attack at a foe on offer, else a Death Saving Throw, else the end of the turn. */
private fun DndState.scripted(decision: Decision<DndFrame, DndResume>): Option.Id {
    val side = actors.getValue(decision.actor).side
    val attack = decision.options.map { it.id }.firstOrNull { option ->
        val target = option.value.substringAfter('|', "")
        target.isNotEmpty() && actors[ActorId(target)]?.let { it.side != side } ?: false
    }
    return attack ?: decision.options.map { it.id }.let { ids ->
        ids.firstOrNull { it.value == "deathSave" } ?: ids.firstOrNull { it.value == "pass" }
            ?: ids.firstOrNull { it.value == "decline" } ?: ids.first()
    }
}

/** Who answers by the rules' policy in a replay: nobody, as the script plays everyone; the monsters; or everyone. */
enum class Playing {
    ByTheScript,
    MonstersByPolicy,
    EveryoneByPolicy,
    ;

    /** Whether [actor] answers by the policy. */
    fun byPolicy(actor: ActorId): Boolean = when (this) {
        ByTheScript -> false
        MonstersByPolicy -> actor != ActorId.PLAYER
        EveryoneByPolicy -> true
    }

    /** Whether the log writes each answer and each move, as it does wherever the policy plays. */
    val logsAnswers: Boolean
        get() = when (this) {
            ByTheScript -> false
            MonstersByPolicy, EveryoneByPolicy -> true
        }
}

/**
 * [replay] played as the engine plays it, and what happened written as the log writes it. Each creature answers by
 * the script or, as [playing] says, by the rules' policy, and where the policy plays the log also writes each answer
 * ("> who: answer", with "(asked)" for a decision a frame asked) and each move.
 */
fun replayed(replay: Replay, playing: Playing, on: PlayedOn = THE_FIXTURES): List<String> =
    replayedRun(replay, playing, on).first

/**
 * [replay] played as [replayed] plays it, [on] the fixtures unless told otherwise, from the share of damage it was
 * recorded at: its log, and the run once it stops.
 */
fun replayedRun(replay: Replay, playing: Playing, on: PlayedOn = THE_FIXTURES): Pair<List<String>, DndState> {
    var state = aFightBegun(replay, on).weighedAt(PartyShare.of(replay.share))
    val dice = seeded(replay.seed)
    val log = mutableListOf<String>()
    val frames = ArrayDeque<DndFrame>()
    fun answer(decision: Decision<DndFrame, DndResume>, asked: Boolean): DndFrame {
        val chosen = if (playing.byPolicy(decision.actor)) {
            on.rules.policy(decision, state, noDice())
        } else {
            state.scripted(decision)
        }
        if (playing.logsAnswers) log += "> ${decision.actor.value}: ${chosen.value}" + if (asked) " (asked)" else ""
        return decision.answered(chosen)
    }
    repeat(MOST_STEPS) {
        if (frames.isEmpty()) {
            frames.addFirst(answer(on.rules.nextDecision(state) ?: return log to state, asked = false))
        }
        val result = on.rules.runFrame(frames.removeFirst(), state, dice)
        log += result.events.mapNotNull { written(it) ?: moved(it).takeIf { playing.logsAnswers } }
        state = state.after(result.events)
        if (result.events.contains(Occurrence.Told(NarrativeEvent.PartyDefeated))) return log to state
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> frames.addFirst(answer(next.decision, asked = true))
            }
        }
        if (state.combat == null && frames.isEmpty()) return log to state
    }
    return log to state
}

/** A move, as the log writes it: who moved, to which square, for how many feet; null for anything else. */
private fun moved(occurrence: Occurrence<DndEvent>): String? {
    if (occurrence !is Occurrence.Own) return null
    val event = occurrence.event
    if (event !is DndEvent.Moved) return null
    return "moved ${event.actor.value} ${event.to.x},${event.to.y} ${event.feet}"
}

private const val MOST_STEPS = 2000

/** One thing that happened, as the replays' log writes it; null for what the log leaves out. */
private fun written(occurrence: Occurrence<DndEvent>): String? = when (occurrence) {
    is Occurrence.Told -> when (val told = occurrence.event) {
        is NarrativeEvent.ActorDowned -> "downed ${told.actor.value}"
        is NarrativeEvent.ActorDefeated -> "defeated ${told.actor.value}"
        NarrativeEvent.PartyDefeated -> "party defeated"
        is NarrativeEvent.EncounterEnded -> "encounter ended ${told.outcome.name.lowercase()}"
        is NarrativeEvent.EncounterStarted, NarrativeEvent.GmOpportunity, is NarrativeEvent.LevelGained -> null
    }
    is Occurrence.Own -> when (val event = occurrence.event) {
        is DndEvent.RollReported -> when (val against = event.against) {
            is DndEvent.RollReported.Against.Attack ->
                "roll ${event.actor.value}->${against.target.value} " +
                    "${event.natural} ${event.total} vs ${against.armorClass} ${if (event.success) "hit" else "miss"}"
            is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save, is DndEvent.RollReported.Against.Object -> null
        }
        is DndEvent.Damaged ->
            "damaged ${event.actor.value} ${event.amount}" +
                (if (event.critical) " critical" else "") + (if (event.massive) " massive" else "")
        is DndEvent.Healed -> "healed ${event.actor.value} ${event.amount}"
        is DndEvent.DeathSaveRolled -> "death save ${event.actor.value} ${event.counts}"
        DndEvent.TurnAdvanced -> "turn passes"
        is DndEvent.InitiativeSwapped -> "swapped ${event.actor.value} ${event.ally.value}"
        DndEvent.CombatEnded -> "fight over"
        is DndEvent.TreasureFound -> "treasure"
        is DndEvent.BudgetSpent -> "spent ${event.actor.value} ${event.part.name.replaceFirstChar(Char::lowercase)}"
        is DndEvent.OncePerTurnUsed -> "once ${event.actor.value} ${event.mark}"
        is DndEvent.DamageShareLowered -> "share ${event.share.fraction}"
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded, is DndEvent.HaltEnded, is DndEvent.EffectExtended,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath, is DndEvent.OrdealChanged, is DndEvent.Revived, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.SpellsPrepared, is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.Moved,
        is DndEvent.SquaresSeen,
        is DndEvent.WeaponThrown, is DndEvent.AttackLost, is DndEvent.DieRolled, is DndEvent.SearchedBlind, is DndEvent.Warded, is DndEvent.ItemPickedUp, is DndEvent.ObjectDamaged, is DndEvent.DoorChanged, is DndEvent.ObjectDestroyed,
        is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.ChargesSpent, is DndEvent.ChargesRegained, is DndEvent.FuelKept, is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.SurpriseSet, is DndEvent.ConditionPending, is DndEvent.ApartChanged,
        is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced,
        is DndEvent.XpAwarded, is DndEvent.Approved, is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted, is DndEvent.LeftFight, is DndEvent.Retreated, is DndEvent.MonstersArrived,
        is DndEvent.ToolMissing, is DndEvent.DiseaseCaught, is DndEvent.DiseaseChanged, is DndEvent.DiseaseCured,
        is DndEvent.TimePassed,
        -> null
    }
}

/** The same fight weighed at its start at [share] of the party's damage. */
fun DndState.weighedAt(share: PartyShare): DndState {
    val combat = checkNotNull(combat)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
            combat.options, combat.loot, combat.calmRounds, emptyMap(), share, combat.dropped, combat.picture,
        ),
    )
}
