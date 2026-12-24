package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save whose success leaves the creature immune to it for some hours, as a banshee's Horrify or the Chilling Gaze of
// all yetis, carries an areaImmunity on its success. The rules play no immunity after a save yet, so the action is told
// by it, and left out, and the stat block plays its attacks without it.
class MonsterImmuneAfterSaveTest {
    private fun MonsterEntry.playedPlaces() = monster.stats().actions.map { it.id }

    private val immunity = "{ kind: modifier, modifier: { kind: areaImmunity, kin: true }, duration: { minutes: 60 } }"

    private fun gaze(onFail: String, damage: String = "") = "{ name: Gaze, activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { base: 13 }, $damage" +
        "onFail: [$onFail], onSuccess: [$immunity] } } }"

    private val frightened = "{ kind: applyCondition, condition: frightened, duration: { until: itsNextTurnStart } }"

    @Test
    fun `a save action leaving immunity on a success is told by its condition and its immunity and the attack before it plays`() {
        // Given
        val expected = listOf(
            NotPlayedYet("actions.1.activation.resolution.onFail.0", "applyCondition"),
            NotPlayedYet("actions.1.activation.resolution.onSuccess.0", "areaImmunity"),
        ) to listOf(KnownAction.Id.Printed(0))

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${gaze(frightened)}]")
        val actual = read.notPlayed to read.playedPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action dealing damage alone but for the immunity on a success is told by the immunity and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onSuccess.0", "areaImmunity")) to emptyMap<Int, Any>()

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${gaze(onFail = "", damage = "damage: [{ amount: { dice: 2d6 }, type: cold }], ")}]")
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }
}
