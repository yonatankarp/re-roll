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
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights played to their end by the script of ShippedFightReplays, with the cleric and the fighter pregens.

private val FIGHTS = mapOf("roadside" to ROADSIDE_FIGHT, "rearguard" to REARGUARD_FIGHT)

private val PREGENS = mapOf("cleric" to SRD_CLERIC, "fighter" to SRD_FIGHTER)

/** [pregen]'s run at [difficulty] once [encounter] has begun on start-0, at the fight's weighed [share]. */
private fun aFightBegun(encounter: DndEncounter, pregen: Pregen, difficulty: String, share: Double): DndState {
    val run = THE_RULES.createRun(setup(mapOf(DIFFICULTY to Option.Id(difficulty))))
    val chosen = run.after(
        THE_RULES.runFrame(requireNotNull(THE_RULES.nextDecision(run)).answered(optionFor(pregen)), run, noDice()).events,
    )
    val begun = chosen.fighting(encounter, "start-0")
    val combat = checkNotNull(begun.combat)
    return DndState(
        begun.actors.values.toList(), begun.gold, begun.difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
            combat.options, combat.loot, combat.calmRounds, emptyMap(), PartyShare.of(share),
            combat.dropped,
        ),
    )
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

/** [replay] played as the engine plays it, and what happened written as the log writes it. */
private fun played(replay: Replay): List<String> {
    var state = aFightBegun(FIGHTS.getValue(replay.encounter), PREGENS.getValue(replay.pregen), replay.difficulty, replay.share)
    val dice = seeded(replay.seed)
    val log = mutableListOf<String>()
    val frames = ArrayDeque<DndFrame>()
    repeat(MOST_STEPS) {
        if (frames.isEmpty()) {
            val decision = THE_RULES.nextDecision(state) ?: return log
            frames.addFirst(decision.answered(state.scripted(decision)))
        }
        val result = THE_RULES.runFrame(frames.removeFirst(), state, dice)
        log += result.events.mapNotNull(::written)
        state = state.after(result.events)
        if (result.events.contains(Occurrence.Told(NarrativeEvent.PartyDefeated))) return log
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> frames.addFirst(next.decision.answered(state.scripted(next.decision)))
            }
        }
        if (state.combat == null && frames.isEmpty()) return log
    }
    return log
}

private const val MOST_STEPS = 2000

/** One thing that happened, as the replays' log writes it; null for what the log leaves out. */
private fun written(occurrence: Occurrence<DndEvent>): String? = when (occurrence) {
    is Occurrence.Told -> when (val told = occurrence.event) {
        is NarrativeEvent.ActorDowned -> "downed ${told.actor.value}"
        is NarrativeEvent.ActorDefeated -> "defeated ${told.actor.value}"
        NarrativeEvent.PartyDefeated -> "party defeated"
        is NarrativeEvent.EncounterEnded -> "encounter ended ${told.outcome.name.lowercase()}"
        is NarrativeEvent.EncounterStarted, NarrativeEvent.GmOpportunity -> null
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
        is DndEvent.TempHpGained, is DndEvent.Stabilized, is DndEvent.EffectAdded, is DndEvent.EffectEnded,
        is DndEvent.ConditionRemoved, is DndEvent.ExhaustionChanged, is DndEvent.ExhaustedToDeath,
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained, is DndEvent.ResourceSpent,
        is DndEvent.ResourceRestored, is DndEvent.GearChanged, is DndEvent.GoldSpent, is DndEvent.CharacterChosen,
        is DndEvent.InspirationGranted, is DndEvent.InspirationSpent, is DndEvent.CombatStarted, is DndEvent.Moved,
        is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp,
        is DndEvent.Traded, is DndEvent.ItemUsed, is DndEvent.Rested, is DndEvent.RestFinished,
        -> null
    }
}

class ShippedFightReplayTest {
    @Test
    fun `the roadside fight on normal plays as it always has until the cleric is downed`() {
        // Given
        val expected = ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = played(ROADSIDE_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal plays as it always has until the cleric wins`() {
        // Given
        val expected = REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = played(REARGUARD_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays as it always has`() {
        // Given
        val expected = ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = played(ROADSIDE_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard plays as it always has`() {
        // Given
        val expected = REARGUARD_ON_HARD.log.toList()

        // When
        val actual = played(REARGUARD_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on normal plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_REARGUARD_ON_HARD.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }
}
