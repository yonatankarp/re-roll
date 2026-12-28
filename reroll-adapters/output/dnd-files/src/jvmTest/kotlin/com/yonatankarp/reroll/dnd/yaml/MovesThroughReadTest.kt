package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a moveThrough passive reads as, of a species' trait and of a stat block: the creatures it passes, and each piece
// the rules do not play told, the passive left out whole.

private val MOVING_PIECES = setOf("moveThrough", "walls", "costly", "squeeze", "open", "terrain")

class MovesThroughReadTest {
    @Test
    fun `halfling nimbleness as the srd ships it passes larger creatures and tells nothing`() {
        // Given
        val expected = listOf<Passive>(Passive.MovesThrough(Passage(Passage.Creatures.Larger))) to emptyList<NotPlayedYet>()

        // When
        val read = shipped<FeatureEntry>("srd52:feature/halfling-halfling-nimbleness")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that passes any creature reads it`() {
        // Given
        val expected = Passage(Passage.Creatures.Any) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("passives: [{ kind: moveThrough, creatures: any }]")
        val actual = read.monster.passage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `letting others into its space is told and the passage left out whole`() {
        // Given
        val expected = null to listOf(NotPlayedYet("passives.0.open", "open"))

        // When
        val read = aMonsterWith("passives: [{ kind: moveThrough, creatures: any, open: true }]")
        val actual = read.monster.passage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `crossing difficult terrain freely is told and the passage left out whole`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.terrain", "terrain"))

        // When
        val read = aFeatureWithPassives("{ kind: moveThrough, creatures: larger, terrain: true }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a passage held only while something is so is told and left out whole`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.while", "while"), NotPlayedYet("passives.0.whileAspect", "whileAspect"))

        // When
        val read = aFeatureWithPassives("{ kind: moveThrough, creatures: any, walls: true, costly: true, while: hidden, whileAspect: shadow }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the srd's stat blocks twelve pass or squeeze and eleven tell their passage`() {
        // Given: the four incorporeal, the air, fire and water elementals and the stalker, and the three oozes and the
        // shadow pass; the seven swarms let others in, and the four burrowers pass walls without passing creatures
        val expected = 12 to 11

        // When
        val read = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val actual = read.count { it.monster.passage != null } to read.count { entry -> entry.notPlayed.any { it.piece in MOVING_PIECES } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `incorporeal movement as the srd ships it passes creatures and walls as difficult terrain`() {
        // Given
        val expected = Passage(Passage.Creatures.Any, walls = true, costly = true)

        // When
        val actual = shipped<MonsterEntry>("srd52:monster/ghost").monster.passage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `passing walls without passing creatures is a burrower's and told`() {
        // Given
        val expected = null to listOf(NotPlayedYet("passives.0.walls", "walls"))

        // When
        val read = aMonsterWith("passives: [{ kind: moveThrough, walls: true, costly: true }]")
        val actual = read.monster.passage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `amorphous as the srd ships it squeezes through narrow gaps and passes no creature`() {
        // Given
        val expected = Passage(null, squeeze = true)

        // When
        val actual = shipped<MonsterEntry>("srd52:monster/ochre-jelly").monster.passage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a passage that does nothing is told whole`() {
        // Given
        val expected = null to listOf(NotPlayedYet("passives.0", "moveThrough"))

        // When
        val read = aMonsterWith("passives: [{ kind: moveThrough, squeeze: false }]")
        val actual = read.monster.passage to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
