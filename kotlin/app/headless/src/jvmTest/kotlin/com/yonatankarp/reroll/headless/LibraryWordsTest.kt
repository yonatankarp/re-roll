package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin ambush played under D&D shows each action's small print with the rules text its content prints: a spell's
// after its numbers, and a feature's after its own.
class LibraryWordsTest {
    // The hero's first turn of the fight, the pregen [pregen] chosen and the first way taken at the road. Before this
    // turn the rules also offer Alert's Initiative Swap, which is not played yet and is owed to the Alert slice, so the
    // fight goes straight to the hero's turn here.
    private fun firstTurnOf(pregen: String): Session {
        val started = when (val run = StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), NumberedSeeds("p1"))(PluginId.of("goblin-ambush"), emptyMap())) {
            is Started.Playing -> run.session
            is Started.Refused -> error("Refused: ${run.issues}")
        }
        return listOf("srd52:pregen/$pregen", "0").fold(started) { session, option ->
            when (val answered = session.answer(Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("Refused: ${answered.reason}")
            }
        }
    }

    private fun Session.smallPrintOf(action: String): String? =
        choices.flatMap { it.choices }.first { it.option.value.startsWith("$action|") }.detail

    @Test
    fun `a spell's small print ends in the spell's own text`() {
        // Given
        val cleric = firstTurnOf("cleric")
        val expected = "DC 13 DEX save, 1d8 radiant damage on a failure.\n\nFlame-like radiance descends on a creature " +
            "that you can see within range. The target must succeed on a Dexterity saving throw or take 1d8 Radiant " +
            "damage. The target gains no benefit from Half Cover or Three-Quarters Cover for this save. Cantrip " +
            "Upgrade. The damage increases by 1d8 when you reach levels 5 (2d8), 11 (3d8), and 17 (4d8)."

        // When
        val actual = cleric.smallPrintOf("spell:srd52:spell/sacred-flame")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's small print ends in the feature's own text`() {
        // Given
        val fighter = firstTurnOf("fighter")
        val expected = "No roll needed.\n\nAs a Bonus Action, regain Hit Points equal to 1d10 plus your Fighter level. " +
            "You regain one use on a Short Rest, and all on a Long Rest."

        // When
        val actual = fighter.smallPrintOf("feature:srd52:feature/second-wind:0")

        // Then
        assertEquals(expected, actual)
    }
}
