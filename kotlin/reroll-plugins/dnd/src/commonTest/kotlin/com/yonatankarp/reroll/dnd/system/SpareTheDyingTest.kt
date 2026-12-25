package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Spare the Dying cast by the cleric: a dying ally within reach becomes Stable with no check, its reach doubling with the
// cleric's level, and a companion casting it at the dying player rather than Help.

/** What casting Spare the Dying at [target] in [fight] makes Stable. */
private fun stabilizedBy(fight: DndState, target: ActorId): List<DndEvent.Stabilized> {
    val cast = requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("$SPARE_THE_DYING_KEY|${target.value}"))
    return ARENA_RULES.runFrame(cast, fight, noDice()).events.mapNotNull { (it as? Occurrence.Own)?.event }.filterIsInstance<DndEvent.Stabilized>()
}

class SpareTheDyingTest {
    @Test
    fun `a dying ally 15 feet away becomes stable with no check`() {
        // Given
        val fight = theClericSparing(anAlly(hp = 0, failures = 2), Square(8, 5))
        val expected = listOf(DndEvent.Stabilized(ALLY))

        // When
        val actual = stabilizedBy(fight, ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 25 feet away is out of range at level 1`() {
        // Given
        val fight = theClericSparing(anAlly(hp = 0), Square(10, 5))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(SPARE_THE_DYING_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 25 feet away is in range at level 5`() {
        // Given
        val fight = theClericSparing(anAlly(hp = 0), Square(10, 5), level = 5)
        val expected = listOf("$SPARE_THE_DYING_KEY|${ALLY.value}")

        // When
        val actual = fight.castingOffered(SPARE_THE_DYING_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable, dead or standing ally is no target`() {
        // Given
        val allies = mapOf(
            "stable" to anAlly(hp = 0).copy(deathSaves = Actor.DeathSaves(3, 0)),
            "dead" to anAlly(hp = 0, failures = 3),
            "standing" to anAlly(),
        )
        val expected = allies.mapValues { emptyList<Option>() }

        // When
        val actual = allies.mapValues { (_, ally) -> theClericSparing(ally, Square(6, 5)).castingOffered(SPARE_THE_DYING_KEY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion casts it at the dying player rather than help`() {
        // Given
        val cleric = aCompanion(pregen = SRD_CLERIC, build = clericPregen(1, cantrips = listOf(SACRED_FLAME, SPARE_THE_DYING)).built())
        val fight = theCompanionAmong(cleric, aGoblin() to Square(25, 25), playerAt = Square(5, 6), playerHp = 0)
        val expected = Option.Id("$SPARE_THE_DYING_KEY|${ActorId.PLAYER.value}")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
