package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// The shipped fights played to their end, as the engine plays them, with the cleric or the fighter pregen.

private val FIGHTS = mapOf("roadside" to ROADSIDE_FIGHT, "rearguard" to REARGUARD_FIGHT)

private val PREGENS = mapOf("cleric" to SRD_CLERIC, "fighter" to SRD_FIGHTER, "rogue" to SRD_ROGUE)

/** [replay]'s run at its difficulty once its fight has begun on start-0, at the share of damage the fight was weighed at. */
fun aFightBegun(replay: Replay): DndState {
    val run = THE_RULES.createRun(setup(mapOf(DIFFICULTY to Option.Id(replay.difficulty))))
    val chosen = run.after(
        THE_RULES.runFrame(
            requireNotNull(THE_RULES.nextDecision(run)).answered(optionFor(PREGENS.getValue(replay.pregen))), run, noDice(),
        ).events,
    )
    return chosen.fighting(FIGHTS.getValue(replay.encounter), "start-0")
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
fun replayed(replay: Replay, playing: Playing): List<String> = replayedRun(replay, playing).first

/** [replay] played as [replayed] plays it: its log, and the run once the play stops. */
fun replayedRun(replay: Replay, playing: Playing): Pair<List<String>, DndState> {
    var state = aFightBegun(replay)
    val dice = seeded(replay.seed)
    val log = mutableListOf<String>()
    val frames = ArrayDeque<DndFrame>()
    fun answer(decision: Decision<DndFrame, DndResume>, asked: Boolean): DndFrame {
        val chosen = if (playing.byPolicy(decision.actor)) {
            THE_RULES.decidePolicy(decision, state, noDice())
        } else {
            state.scripted(decision)
        }
        if (playing.logsAnswers) log += "> ${decision.actor.value}: ${chosen.value}" + if (asked) " (asked)" else ""
        return decision.answered(chosen)
    }
    repeat(MOST_STEPS) {
        if (frames.isEmpty()) {
            frames.addFirst(answer(THE_RULES.nextDecision(state) ?: return log to state, asked = false))
        }
        val result = THE_RULES.runFrame(frames.removeFirst(), state, dice)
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
            is DndEvent.RollReported.Against.Attack -> "roll ${event.actor.value}->${against.target.value} " +
                "${event.natural} ${event.total} vs ${against.armorClass} ${if (event.success) "hit" else "miss"}"
            is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save -> null
        }
        is DndEvent.Damaged -> "damaged ${event.actor.value} ${event.amount}" +
            (if (event.critical) " critical" else "") + (if (event.massive) " massive" else "")
        is DndEvent.Healed -> "healed ${event.actor.value} ${event.amount}"
        is DndEvent.DeathSaveRolled -> "death save ${event.actor.value} ${event.counts}"
        DndEvent.TurnAdvanced -> "turn passes"
        DndEvent.CombatEnded -> "fight over"
        is DndEvent.TreasureFound -> "treasure"
        is DndEvent.BudgetSpent -> "spent ${event.actor.value} ${event.part.name.replaceFirstChar(Char::lowercase)}"
        is DndEvent.OncePerTurnUsed -> "once ${event.actor.value} ${event.mark}"
        is DndEvent.DamageShareLowered -> "share ${event.share.fraction}"
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.Moved,
        is DndEvent.SquaresSeen,
        is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp,
        is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.Rested, is DndEvent.RestFinished, is DndEvent.SurpriseSet,
        is DndEvent.ConcentrationStarted, is DndEvent.ConcentrationEnded, is DndEvent.CharacterAdvanced,
        is DndEvent.XpAwarded,
        -> null
    }
}
