package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action that fills an area, as SRD 5.2.1 prints a breath weapon ("Dexterity Saving Throw: DC 13,
// each creature in a 15-foot Cone. Failure: 7 (2d6) Fire damage. Success: Half damage."), plays when the area is a cone
// or a line from the monster, an emanation from it, or a sphere or a cube round a point within its range. The made-up
// Breath below, after a Claw at place 0.

private fun aBreath(targeting: String) =
    "{ name: Breath, activation: { cost: [action], targeting: $targeting, resolution: { kind: save, ability: dex, " +
        "dc: { base: 13, add: [] }, damage: [{ amount: { dice: 2d6 }, type: fire }], onSuccessDamage: half, onFail: [], onSuccess: [] } } }"

private fun readWith(breath: String) = aMonsterWith("actions: [$A_CLAW, $breath]")

private fun at(key: String) = "actions.1.activation.targeting.$key"

class MonsterAreaSaveReadTest {
    @Test
    fun `each area that plays is read with the feet it reaches a foe aimed at`() {
        // Given
        val table = listOf(
            "{ area: { shape: cone, radius: 15 }, range: self, side: enemy }" to (15 to Monster.SaveAction.Area.Cone(15)),
            "{ area: { shape: line, radius: 30 }, range: self, side: enemy }" to (30 to Monster.SaveAction.Area.Line(30, 5)),
            "{ area: { shape: line, radius: 90, width: 10 }, range: self, side: enemy }" to (90 to Monster.SaveAction.Area.Line(90, 10)),
            "{ area: { shape: emanation, radius: 20 }, range: self, side: enemy }" to (20 to Monster.SaveAction.Area.Emanation(20)),
            "{ area: { shape: sphere, radius: 20 }, range: 150, side: enemy }" to (150 to Monster.SaveAction.Area.Sphere(20)),
            "{ area: { shape: cube, radius: 10 }, range: 30, side: enemy }" to (30 to Monster.SaveAction.Area.Cube(10)),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (targeting, _) ->
            val breath = readWith(aBreath(targeting)).monster.saveActions.getValue(1)
            breath.feet to breath.area
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area that plays is told of nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readWith(aBreath("{ area: { shape: cone, radius: 15 }, range: self, side: enemy }")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save at one foe fills no area`() {
        // Given
        val expected: Monster.SaveAction.Area? = null

        // When
        val actual = readWith(aBreath("{ creatures: 1, range: 60, side: enemy }")).monster.saveActions.getValue(1).area

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of an area the rules do not play is told at its place and leaves the save out`() {
        // Given
        val expected = listOf(
            listOf(NotPlayedYet(at("area.shape"), "ring")),
            listOf(NotPlayedYet(at("area.shape"), "wall")),
            listOf(NotPlayedYet(at("range"), "range")),
            listOf(NotPlayedYet(at("range"), "self")),
            listOf(NotPlayedYet(at("range"), "range")),
            listOf(NotPlayedYet(at("choice"), "choice")),
            listOf(NotPlayedYet(at("side"), "ally")),
            listOf(NotPlayedYet(at("area.radius"), "radius")),
            listOf(NotPlayedYet(at("area.width"), "width")),
            listOf(NotPlayedYet(at("creatureTypes"), "creatureTypes")),
            listOf(NotPlayedYet("actions.1.activation.targeting", "area")),
        )

        // When
        val actual = listOf(
            "{ area: { shape: ring, radius: 15 }, range: 60, side: enemy }",
            "{ area: { shape: wall, radius: 15 }, range: 60, side: enemy }",
            "{ area: { shape: emanation, radius: 15 }, range: 30, side: enemy }",
            "{ area: { shape: cube, radius: 15 }, range: self, side: enemy }",
            "{ area: { shape: cone, radius: 15 }, range: 30, side: enemy }",
            "{ area: { shape: sphere, radius: 5 }, range: 60, side: enemy, choice: true }",
            "{ area: { shape: cone, radius: 15 }, range: self, side: ally }",
            "{ area: { shape: cone, radius: 12 }, range: self, side: enemy }",
            "{ area: { shape: sphere, radius: 10, width: 10 }, range: 60, side: enemy }",
            "{ area: { shape: cone, radius: 15 }, range: self, side: enemy, creatureTypes: [humanoid] }",
            "{ area: { shape: cone, radius: 15 }, range: self, side: enemy, origin: far }",
        ).map { targeting ->
            val read = readWith(aBreath(targeting))
            read.notPlayed.also { told -> check(read.monster.saveActions.isEmpty()) { "$targeting played with $told" } }
        }

        // Then
        assertEquals(expected, actual)
    }
}
