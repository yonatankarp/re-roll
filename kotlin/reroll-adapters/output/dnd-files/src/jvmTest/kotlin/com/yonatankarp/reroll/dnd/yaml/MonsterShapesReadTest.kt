package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shape-changer starts in the first shape its stat block prints and keeps it: an action printed for some of its shapes
// plays where that one is among them, and is otherwise told by its shapes and left out at its place. A stat block
// printing no shapes plays an action whatever shapes it is printed for.

private const val A_HUMANOID_AND_A_WOLF = "shapes: [{ name: humanoid }, { name: wolf }]"

private fun aClawFor(vararg shapes: String) = A_CLAW.replace("name: Claw,", "name: Claw, shapes: [${shapes.joinToString()}],")

private fun aBiteFor(vararg shapes: String) = A_BITE.replace("name: Bite,", "name: Bite, shapes: [${shapes.joinToString()}],")

private fun playedPlaces(entry: MonsterEntry) = entry.monster.stats().actions.map { (it.id as KnownAction.Id.Printed).index }

class MonsterShapesReadTest {
    @Test
    fun `a shape-changer plays the action printed for its first shape and not the one printed for another`() {
        // Given
        val expected = listOf(1)

        // When
        val actual = playedPlaces(aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor("wolf")}, ${aBiteFor("humanoid")}]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action printed for another shape is told by its shapes and the stat block by its own`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.shapes", "shapes"), NotPlayedYet("shapes", "shapes"))

        // When
        val actual = aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor("wolf")}, ${aBiteFor("humanoid")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action printed for its first shape between others plays`() {
        // Given
        val expected = listOf(0)

        // When
        val actual = playedPlaces(aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor("wolf", "humanoid", "hybrid")}]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing no shapes plays an action printed for one`() {
        // Given
        val expected = listOf(0) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aClawFor("wolf")}]")
        val actual = playedPlaces(read) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack naming an attack of another shape makes the chosen attack in its place`() {
        // Given
        val claw: KnownAction.Id = KnownAction.Id.Printed(0)
        val expected = mapOf(claw to listOf(claw, claw))

        // When
        val actual = aMonsterWith(
            "$A_HUMANOID_AND_A_WOLF, multiattack: 2, actions: [$A_CLAW, ${aBiteFor("wolf")}], " +
                "text: 'Actions Multiattack. The x makes one Claw attack and one Bite attack. Claw. x'",
        ).monster.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape printed with no name is refused`() {
        // Given
        val expected = listOf("0.shapes.1.name: missing, expected text")

        // When
        val actual = toldOfAMonsterWith("shapes: [{ name: humanoid }, { size: large }], actions: [$A_CLAW]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action printed for no shape is refused`() {
        // Given
        val expected = listOf("0.actions.0.shapes: must list at least 1 item")

        // When
        val actual = toldOfAMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor()}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing no shape in its shapes is refused`() {
        // Given
        val expected = listOf("0.shapes: must list at least 1 item")

        // When
        val actual = toldOfAMonsterWith("shapes: [], actions: [$A_CLAW]")

        // Then
        assertEquals(expected, actual)
    }
}
