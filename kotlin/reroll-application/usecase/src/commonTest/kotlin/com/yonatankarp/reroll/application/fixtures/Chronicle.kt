package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A view of d6 that has words for what happens: luck changing, read from the luck had before, a fight beginning and
 * ending and a foe falling; nothing for a chance for the director, nor for what d6 never tells (a creature downed, a
 * level gained). It lists a story's options plainly and gathers the cost of winning through under a heading, with the
 * luck there is to spend; it shows the hero's luck on a sheet, marked unlucky below none, and the hero dead then, and
 * after the hero's sheet the hound's, which never changes. Each change of luck is a roll in the journal, read from the
 * luck had before: a success when luck is gained, a failure when it is spent. Its tally counts the foes that fell,
 * those that fell while the hero was unlucky apart.
 */
internal object Chronicle : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> {
    override fun line(occurrence: Occurrence<LuckChanged>, before: D6State): String? = when (occurrence) {
        is Occurrence.Own -> {
            val had = before.luckOf(occurrence.event.actor)
            "Luck goes from $had to ${had + occurrence.event.by}"
        }
        is Occurrence.Told -> when (val event = occurrence.event) {
            is NarrativeEvent.EncounterStarted -> "The fight at ${event.encounter} begins"
            is NarrativeEvent.ActorDefeated -> "${event.actor.value} falls"
            is NarrativeEvent.EncounterEnded -> "The fight at ${event.encounter} is over"
            NarrativeEvent.PartyDefeated -> "The party falls"
            NarrativeEvent.GmOpportunity, is NarrativeEvent.ActorDowned, is NarrativeEvent.LevelGained -> null
        }
    }

    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> = when (pending) {
        is Pending.OfStory -> listOf(ChoiceGroup(null, pending.decision.options.map { plain(it) }))
        is Pending.OfSystem -> listOf(
            ChoiceGroup(
                "Cost",
                pending.decision.options.map {
                    if (it.id == Cost.SpendLuck.option) plain(it, "You have ${state.luckOf(ActorId.PLAYER)} luck") else plain(it)
                },
                "Once a scene",
            ),
        )
    }

    override fun party(state: D6State): List<Sheet> {
        val luck = state.luckOf(ActorId.PLAYER)
        val hero = Sheet(ActorId.PLAYER, "The hero", null, listOf(Sheet.Row("Luck", "$luck")), if (luck < 0) listOf("Unlucky") else emptyList())
        return listOf(hero, HOUND)
    }

    override fun playerDied(state: D6State): Boolean = state.luckOf(ActorId.PLAYER) < 0

    override fun roll(event: LuckChanged, before: D6State): Roll {
        val had = before.luckOf(event.actor)
        val outcome = if (event.by > 0) Roll.Outcome.Success else Roll.Outcome.Failure
        return Roll(event.actor.value, "Luck", "$had to ${had + event.by}", outcome)
    }

    // Counted against the luck had before each foe fell, so a fall while unlucky is told apart.
    override fun tally(said: List<Telling.Said<D6State, LuckChanged>>): List<String> {
        val falls = said.mapNotNull { telling ->
            when (val occurrence = telling.occurrence) {
                is Occurrence.Own -> null
                is Occurrence.Told -> when (occurrence.event) {
                    is NarrativeEvent.ActorDefeated -> telling.before.luckOf(ActorId.PLAYER) < 0
                    is NarrativeEvent.EncounterStarted, is NarrativeEvent.EncounterEnded, NarrativeEvent.PartyDefeated,
                    NarrativeEvent.GmOpportunity, is NarrativeEvent.ActorDowned, is NarrativeEvent.LevelGained,
                    -> null
                }
            }
        }
        return listOfNotNull(
            falls.count { !it }.takeIf { it > 0 }?.let { "$it fell" },
            falls.count { it }.takeIf { it > 0 }?.let { "$it fell to an unlucky hero" },
        )
    }

    private fun D6State.luckOf(actor: ActorId): Long = luck[actor] ?: 0L

    private fun plain(option: Option, detail: String? = null) = ChoiceGroup.Choice(option.id, option.label, detail)
}

/** The hound at the hero's heel, as the chronicle shows it. */
internal val HOUND = Sheet(ActorId("hound"), "The hound", "At the hero's heel", emptyList(), emptyList())
