// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush under D&D taken through the camp's rests, from seeds recorded with these
// answers: the hurt wizard of s10f spends its Hit Dice in a short rest taken from the camp, whose card says what each
// member healed and spent, then takes the camp's own hour's rest; played again, it sleeps through a long rest taken from
// the camp instead. Every die, decision and event is the one recorded, but for the familiars it found in the rest, which
// are not played here (D37), and the potion it never offers at full health (dnd-slices.md, U10's settled "Drink at full
// health").
class RestedOnDndTest {
    private val hurt by lazy {
        played(
            "s10f",
            listOf(
                "srd52:pregen/wizard", "0", "done", "0", "decline", "weapon:srd52:item/dagger|rearguard:chief-1", "pass",
                "weapon:srd52:item/dagger|rearguard:chief-1", "pass", "deathSave", "done", "arcana", "srd52:spell/burning-hands",
                "srd52:spell/charm-person", PREPARED, "rest:short", "spend", "spend", "finish", "0",
            ),
        )
    }

    private val sleeping by lazy {
        played(
            "s10f",
            listOf(
                "srd52:pregen/wizard", "0", "done", "0", "decline", "weapon:srd52:item/dagger|rearguard:chief-1", "pass",
                "weapon:srd52:item/dagger|rearguard:chief-1", "pass", "deathSave", "done", "arcana", "srd52:spell/burning-hands",
                "srd52:spell/charm-person", PREPARED, "rest:long", KEEP, "0",
            ),
        )
    }

    @Test
    fun `every die of the run through the camp's short rest is the one recorded, its hit dice among them`() {
        // Given
        val expected = listOf(
            "", "", "20:12", "", "20:8 20:13 20:12 20:0 20:19 20:11", "20:0 / 20:3 / 20:11 / 20:18 / 6:4", "20:16 / 4:3",
            "20:6 / 20:15 / 6:1 / 20:18 / 4:0 4:2 / 20:3 / 20:15 / 6:1", "20:18 / 4:3",
            "20:10 / 20:5 / 20:11 / 4:2 4:1 / 20:0 / 20:19 / 6:4 6:2",
            "20:15 / 20:14 / 20:13 / 6:5 / 20:9 / 20:14 / 8:7 / 20:19 / 10:4 10:5", "13:10 12:1 9:7 13:9", "", "", "",
            "", "", "6:2", "6:1", "8:4 8:0", "",
        )

        // When
        val actual = hurt.last.dndDiceRolled()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the short rest asks as the hit dice are spent and the camp offers no second rest in the same visit`() {
        // Given
        val camp = listOf(
            "0", "1", "2", "4", "stow:srd52:item/dagger", "stow:srd52:item/shortbow", "attune:srd52:item/ring-of-protection",
            "drink:srd52:item/potion-of-healing",
        )
        val expected = listOf(
            Triple("dnd5.5e:shortRest:2", "You rest with 7 of 14 HP and 2 Hit Dice left.", listOf("spend", "finish", "gear")),
            Triple("dnd5.5e:shortRest:1", "You rest with 12 of 14 HP and 1 Hit Dice left.", listOf("spend", "finish", "gear")),
            Triple("dnd5.5e:shortRest:0", "You rest with 14 of 14 HP and 0 Hit Dice left.", listOf("finish", "gear")),
            Triple("scene:camp", CAMP_TEXT, camp.filter { !it.startsWith("drink:") } + MAGE_ARMOR_BETWEEN_FIGHTS),
            Triple("dnd5.5e:shortRest:0", "You rest with 14 of 14 HP and 0 Hit Dice left.", listOf("finish", "gear")),
        )

        // When
        val actual = hurt.sessions.takeLast(expected.size).map { session ->
            val pending = requireNotNull(session.pending)
            Triple(pending.id, pending.prompt, pending.options.map { it.id.value })
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `finishing the short rest spends the companions' hit dice then rests every member as recorded`() {
        // Given
        val rested = "dnd5.5e:rested"
        val expected = listOf(
            "dnd5.5e:resourceSpent", "dnd5.5e:healed", "dnd5.5e:resourceSpent", "dnd5.5e:healed", rested, rested, rested, rested,
            "dnd5.5e:restFinished",
        )

        // When
        val actual = hurt.last.ownKinds()[FINISHED]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the short rest's card says what each member healed and the hit dice it spent, as the recorded rolls gave them`() {
        // Given: the hero healed from 7 to 14 HP on its two d6 Hit Dice, and Bram rolled his two d8 Hit Dice as the rest ended
        val expected = Card.of(
            "Short rest", Card.Icon.ShortRest, "1 hour",
            listOf(
                Card.Member("Corin Vale", "Corin Vale", "14 of 14 HP", 7, "2 Hit Dice spent (d6), none left", null),
                Card.Member("Sera", "Sera", "19 of 19 HP", null, "2 of 2 Hit Dice left (d8)", null),
                Card.Member("Bram", "Bram", "17 of 17 HP", 8, "2 Hit Dice spent (d8), none left", null),
                Card.Member("Oren", "Oren", "20 of 20 HP", null, "2 of 2 Hit Dice left (d10)", null),
            ),
        )

        // When
        val actual = hurt.sessions[FINISHED].card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest taken from the camp is taken at once and tells what was recorded`() {
        // Given
        val rested = "dnd5.5e:rested"
        val inspired = "dnd5.5e:inspirationGranted"
        val expected = listOf("restTaken", rested, rested, rested, rested, inspired, "dnd5.5e:restFinished") to listOf(
            "Corin Vale finishes a long rest.", "Sera finishes a long rest.", "Bram finishes a long rest.",
            "Oren finishes a long rest.",
            "Corin Vale gains Heroic Inspiration.",
        )

        // When
        val afterTheRest = sleeping.sessions[SLEPT]
        val actual = afterTheRest.ownKinds()[SLEPT] to afterTheRest.lines.map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the long rest the camp offers no rest and its own hour's rest asks with the hero at full health`() {
        // Given
        val expected = listOf(
            "scene:camp" to listOf(
                "0", "1", "2", "4", "stow:srd52:item/dagger", "stow:srd52:item/shortbow", "attune:srd52:item/ring-of-protection",
                MAGE_ARMOR_BETWEEN_FIGHTS,
            ),
            "dnd5.5e:shortRest:2" to listOf("finish", "gear"),
        )

        // When
        val actual = sleeping.sessions.takeLast(expected.size).map { session ->
            val pending = requireNotNull(session.pending)
            pending.id to pending.options.map { it.id.value }
        }

        // Then
        assertEquals(expected, actual)
    }

    /** For the start and each answer in turn, the kinds of the events this session's save writes, but the engine's own. */
    private fun Session.ownKinds(): List<List<Any?>> =
        Load().loadOne(saved().text).at("log").items()
            .map { entry -> entry.at("events").items().map { it.at("kind") }.filter { it !in ENGINE_KINDS } }

    private companion object {
        const val CAMP_TEXT = "With the goblins scattered, you make camp in the pines and tend your wounds. A peddler's mule is tethered by the fire."

        /** The answer that finishes s10f's short rest. */
        const val FINISHED = 19

        /** The answer that takes the long rest. */
        const val SLEPT = 16

        /** The spell the wizard prepares at level 2, the one its book prepared by default before it chose (#312 W2). */
        const val PREPARED = "srd52:spell/burning-hands"

        /** After the long rest, the wizard keeps the spells it has prepared (#312 W2). */
        const val KEEP = "keep"

        /** What the engine writes of its own as it runs, which the recorded trace leaves out. */
        val ENGINE_KINDS = setOf("diceRolled", "framePushed", "framePopped")
    }
}
