package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save whose success leaves the creature immune to it for a while, as the mummy's Dreadful Glare for 24 hours or the
// Chilling Gaze of all yetis, carries an areaImmunity on its success: it plays with its minutes, and with `kin`, against
// every creature of the stat block. The made-up Gaze below, after a Claw at place 0.
class MonsterImmuneAfterSaveTest {
    private fun immunity(modifier: String = "kin: true", duration: String = "duration: { minutes: 60 }") =
        "{ kind: modifier, modifier: { kind: areaImmunity, $modifier }, $duration }"

    private fun gaze(onSuccess: String = immunity(), onFail: String = "") = "{ name: Gaze, activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { base: 13 }, damage: [{ amount: { dice: 2d6 }, type: cold }], " +
        "onFail: [$onFail], onSuccess: [$onSuccess] } } }"

    private fun readWith(gaze: String) = aMonsterWith("actions: [$A_CLAW, $gaze]")

    @Test
    fun `an immunity of every creature of the stat block plays with its minutes, nothing told`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Monster.Immunity(60, kin = true)

        // When
        val read = readWith(gaze())
        val actual = read.notPlayed to read.monster.saveActions[1]?.save?.immunity

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity without kin is the giver's alone`() {
        // Given
        val expected = Monster.Immunity(1440)

        // When
        val actual = readWith(gaze(immunity(modifier = "", duration = "duration: { minutes: 1440 }"))).monster.saveActions[1]?.save?.immunity

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity for no time, part of a minute or a moment, or two of them, is told and leaves the save out`() {
        // Given
        val expected = listOf(
            listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess.0.duration", "duration")),
            listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess.0.duration", "duration")),
            listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess.0.duration", "duration")),
            listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess", "onSuccess")),
        )

        // When
        val actual = listOf(
            gaze(immunity(duration = "")),
            gaze(immunity(duration = "duration: { minutes: 1.5 }")),
            gaze(immunity(duration = "duration: { until: yourNextTurnEnd }")),
            gaze("${immunity()}, ${immunity(modifier = "")}"),
        ).map { gaze -> readWith(gaze).also { check(it.monster.saveActions.isEmpty()) { "$gaze played" } }.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity written as its own kind, with no modifier, is told and leaves the save out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess.0.kind", "areaImmunity")) to emptyMap<Int, Any>()

        // When
        val read = readWith(gaze(onSuccess = "{ kind: areaImmunity, duration: { minutes: 1440 } }"))
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity a failure leaves is told by it and leaves the save out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onFail.0", "areaImmunity")) to emptyMap<Int, Any>()

        // When
        val read = readWith(gaze(onSuccess = "", onFail = immunity()))
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }
}
