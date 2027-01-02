package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shape-changer keeps every action with the shapes it is printed for, and its shapes: it starts in the first, and an
// action printed for some of its shapes plays while it is in one of them, left out at its place otherwise. A shape's
// size, speeds and Multiattack are read, its passives told; a Shape-Shift into a shape it prints is read. A stat block
// printing no shapes plays an action whatever shapes it is printed for.

private const val A_HUMANOID_AND_A_WOLF = "shapes: [{ name: humanoid }, { name: wolf }]"

private fun aClawFor(vararg shapes: String) = A_CLAW.replace("name: Claw,", "name: Claw, shapes: [${shapes.joinToString()}],")

private fun aBiteFor(vararg shapes: String) = A_BITE.replace("name: Bite,", "name: Bite, shapes: [${shapes.joinToString()}],")

private fun playedPlaces(monster: Monster?) = monster?.stats()?.actions?.map { (it.id as KnownAction.Id.Printed).index }

private fun playedPlaces(entry: MonsterEntry) = playedPlaces(entry.monster)

/** A Shape-Shift into the shape [shape], costing [cost]. */
private fun aShiftInto(shape: String, cost: String = "bonusAction") = "{ name: Shift, activation: { cost: [$cost], targeting: { self: true }, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: shapeShift, shape: $shape }] } } }"

private fun shippedMonster(name: String) = shipped<MonsterEntry>("srd52:monster/$name").monster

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
    fun `in its other shape a shape-changer plays the action printed for that one and not the first's`() {
        // Given
        val expected = listOf(0)

        // When
        val actual = playedPlaces(aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor("wolf")}, ${aBiteFor("humanoid")}]").monster.inShape("wolf"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action printed for another shape and the shapes themselves are told no more`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [${aClawFor("wolf")}, ${aBiteFor("humanoid")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape printing passives has them told`() {
        // Given
        val expected = listOf(NotPlayedYet("shapes.1.passives", "passives"))

        // When
        val actual = aMonsterWith("shapes: [{ name: humanoid, passives: [] }, { name: wolf, passives: [{ kind: packTactics }] }], actions: [$A_CLAW]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped werewolf is large as a hybrid and walks 40 feet as a wolf`() {
        // Given
        val expected = Size.Large to 40

        // When
        val werewolf = shippedMonster("werewolf")
        val actual = werewolf.inShape("hybrid")?.size to werewolf.inShape("wolf")?.speed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped vampire as a bat makes one attack and no multiattack routine`() {
        // Given
        val expected = 1 to null

        // When
        val bat = shippedMonster("vampire").inShape("bat")?.stats()
        val actual = bat?.multiattack to bat?.routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape-shift with the bonus action into a shape its stat block prints is read as a shift`() {
        // Given
        val expected = Monster.SureAction.Does.ShapeShift("wolf") to true

        // When
        val shift = aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [$A_CLAW, ${aShiftInto("wolf")}]").monster.sureAction(1)
        val actual = shift?.does to shift?.bonusAction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape-shift with the action is read as one taking the action`() {
        // Given
        val expected = false

        // When
        val actual = aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [$A_CLAW, ${aShiftInto("wolf", cost = "action")}]").monster.sureAction(1)?.bonusAction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape-shift into a shape its stat block does not print is told by its shape and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.effects.0.shape", "shapeShift")) to null

        // When
        val read = aMonsterWith("$A_HUMANOID_AND_A_WOLF, actions: [$A_CLAW, ${aShiftInto("bat")}]")
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped werewolf shifts into each of its three shapes with its bonus action`() {
        // Given
        val expected = listOf("humanoid", "hybrid", "wolf").map { Monster.SureAction.Does.ShapeShift(it) to true }

        // When
        val actual = shippedMonster("werewolf").sureActions.values.map { it.does to it.bonusAction }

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
    fun `a multiattack naming an attack of another shape skips it`() {
        // Given
        val claw: KnownAction.Id = KnownAction.Id.Printed(0)
        val expected = mapOf(claw to listOf(claw))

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
