package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save whose success leaves the creature immune to it for some hours, as a banshee's Horrify or the Chilling Gaze of
// all yetis, carries an areaImmunity on its success. The rules play no save action yet, so the action is told as before
// and left out, and the stat block plays its attacks without it.
class MonsterImmuneAfterSaveTest {
    private fun MonsterEntry.playedPlaces() = monster?.stats()?.actions?.map { it.id }

    private val immunity = "{ kind: modifier, modifier: { kind: areaImmunity, kin: true }, duration: { minutes: 60 } }"

    private val gaze = "{ name: Gaze, activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { base: 13 }, " +
        "onFail: [{ kind: applyCondition, condition: frightened, duration: { until: itsNextTurnStart } }], onSuccess: [$immunity] } } }"

    @Test
    fun `a save action leaving immunity on a success is told as a save and the attack before it plays`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution", "save")) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $gaze]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action leaving immunity is told no differently from one leaving none`() {
        // Given
        val expected = aMonsterWith("actions: [$A_CLAW, $A_ROAR]").notPlayed

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, $gaze]").notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
