// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.test.Test
import kotlin.test.assertEquals

// For the start and each answer in turn, the events a save of this session writes of each [kind].
internal fun Session.eventsOf(kind: String): List<List<Any?>> =
    Load().loadOne(saved().text).at("log").items().map { entry -> entry.at("events").items().filter { it.at("kind") == kind } }

/** For the start and each answer in turn, the dice rolled as a save of this session writes them: `below:value` a die, `/` between rolls. */
internal fun Session.dndDiceRolled(): List<String> = eventsOf("diceRolled").map { events ->
    events.joinToString(" / ") { event -> event.at("rolls").items().joinToString(" ") { "${it.at("below")}:${it.at("value")}" } }
}

/** The feats each character advanced in this session took, by its actor, in the order advanced. */
private fun Session.featsTaken(): List<Pair<Any?, List<Any?>>> = eventsOf("dnd5.5e:characterAdvanced").flatten().map { event ->
    event.at("actor") to event.at("entry").at("answers").items().filter { it.at("is") == "feats" }.flatMap { it.at("feats").items() }
}

// The goblin ambush under D&D from the seed u8a, wired as the headless game wires it: the wizard pregen through its
// first fight, its companions' and its own picks for level 2, the camp's short rest and the camp's shop. Every die each answer rolls, seen in
// what the run would save, is the one recorded for the same seed and answers, the companions' level-up picks among them.
class DiceRolledOnDndTest {
    // Each answer in turn, and the dice it rolls as recorded.
    private val recorded = listOf(
        "srd52:pregen/wizard" to "",
        "0" to "20:10",
        "done" to "",
        "0" to "20:0 20:18 20:17 20:1 20:4 20:3",
        "decline" to "20:18 / 6:2 6:4 6:3 6:0 / 20:4 / 20:11",
        "throw:srd52:item/dagger|rearguard:chief-1" to "20:13 20:7 4:3",
        // From the reroll on, the dice this game rolls: one d20 rerolled beside the one kept, Bless's d4 kept, so the
        // recording's two d20s and d4 (20:19 20:12 4:1 / 4:1) and every die after it moved, and the fight ends in the
        // first round, its shortbow shot at the chief no longer offered (dnd-slices.md, #359).
        "reroll" to "20:19 / 4:0",
        "pass" to "20:9 4:1 / 6:0 6:2 6:5 6:0 / 20:13 20:16 4:1 / 8:7 8:2",
        // A paladin's spell, its Fighting Style's variant and that variant's feat; a cleric's spell; a ranger's
        // Expertise, spell, variant and feat.
        "done" to "10:3 1:0 4:1 10:4 5:4 10:7 1:0 4:0",
        "arcana" to "",
        "srd52:spell/burning-hands" to "",
        "srd52:spell/charm-person" to "",
        // The spell the wizard prepares of the two, the one its book prepared by default before it chose (#312 W2).
        "srd52:spell/burning-hands" to "",
        // The camp's short rest, at full health: the gear changed in it, the ring attuned, and the rest finished.
        "rest:short" to "",
        "gear" to "",
        "attune:srd52:item/ring-of-protection" to "",
        "done" to "",
        "finish" to "",
        "2" to "",
        "buy:srd52:item/dagger" to "",
        "leave" to "",
    )

    private fun played(): Session = sessions().last()

    // The session after the start and after each answer in turn.
    private fun sessions(): List<Session> {
        val start = when (val started = StartRunService(theDndAdventures(), OneSeed("u8a"), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
            is Started.Playing -> started.session
            is Started.Refused -> error("Refused: ${started.issues}")
        }
        return recorded.runningFold(start) { session, (option, _) ->
            when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("Refused $option at ${session.pending?.id}: ${answered.reason.said}")
            }
        }
    }

    @Test
    fun `every die the run rolls answer by answer is the one recorded for the seed`() {
        // Given
        val expected = listOf("") + recorded.map { (_, dice) -> dice }

        // When
        val actual = played().dndDiceRolled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the paladin and ranger companions take the fighting style feat their variant asks for as they reach level 2`() {
        // Given
        // The variants as this game's dice draw them after the reroll, one d20 rerolled where the recording rolled two
        val expected = listOf(
            "companion-1" to listOf("srd52:feat/defense"), "companion-2" to emptyList(),
            "companion-3" to listOf("srd52:feat/archery"), "player" to emptyList(),
        )

        // When
        val actual = played().featsTaken()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp's rest asks what was recorded, answer by answer, in the words recorded, and offers what was recorded`() {
        // Given: the recording also kept the Potion of Healing's Drink among the camp's options, hidden at full health,
        // which is never offered here (dnd-slices.md, U10's settled "Drink at full health"); and Corin's Mage Armor cast
        // between the camp's choices, which the recording never offers (dnd-slices.md, #312 D43a); the gear's question is
        // numbered one later than recorded, as the hero sets out with one item more, its Arcane Focus (#238)
        val camp = "With the goblins scattered, you make camp in the pines and tend your wounds. A peddler's mule is tethered by the fire."
        val resting = "You rest with 14 of 14 HP and 2 Hit Dice left."
        val expected = listOf(
            Triple(
                "scene:camp", camp,
                listOf(
                    "0", "1", "2", "4", "rest:short", "rest:long", "stow:srd52:item/shortbow",
                    "attune:srd52:item/ring-of-protection", MAGE_ARMOR_BETWEEN_FIGHTS,
                ),
            ),
            Triple("dnd5.5e:shortRest:2", resting, listOf("finish", "gear")),
            Triple(
                "dnd5.5e:gear:6:0", "Change your gear. You are attuned to 0 of 3 items.",
                listOf("stow:srd52:item/shortbow", "attune:srd52:item/ring-of-protection", "done"),
            ),
            Triple(
                "dnd5.5e:gear:6:1", "Change your gear. You are attuned to 1 of 3 items.",
                listOf("stow:srd52:item/shortbow", "unattune:srd52:item/ring-of-protection", "done"),
            ),
            Triple("dnd5.5e:shortRest:2", resting, listOf("finish", "gear")),
            Triple(
                "scene:camp", camp,
                listOf(
                    "0", "1", "2", "4", "stow:srd52:item/shortbow", "unattune:srd52:item/ring-of-protection",
                    MAGE_ARMOR_BETWEEN_FIGHTS,
                ),
            ),
        )

        // When
        val actual = sessions().drop(CAMP).take(expected.size).map { session ->
            Triple(session.pending?.id.orEmpty(), session.pending?.prompt.orEmpty(), session.pending?.options.orEmpty().map { it.id.value })
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp's rest writes the events recorded, answer by answer`() {
        // Given
        val rested = "dnd5.5e:rested"
        val expected = listOf(
            listOf("restTaken"), emptyList(), listOf("dnd5.5e:gearChanged"), emptyList(),
            listOf(rested, rested, rested, rested, "dnd5.5e:restFinished"),
        )

        // When
        val actual = Load().loadOne(played().saved().text).at("log").items().drop(CAMP + 1).take(expected.size)
            .map { entry -> entry.at("events").items().map { it.at("kind") }.filter { it !in ENGINE_KINDS } }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** How many answers are given before the camp's own decision is first waited on. */
        const val CAMP = 13

        /** What the engine writes of its own as it runs, which the recorded trace leaves out. */
        val ENGINE_KINDS = setOf("diceRolled", "framePushed", "framePopped")
    }
}
