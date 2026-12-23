package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIORS = "monster: 'srd52:monster/goblin-warrior', count: 2"
private const val BOSS = "monster: 'srd52:monster/goblin-boss'"
private val GOBLIN_BOSS = requireNotNull(ContentId.parse("srd52:monster/goblin-boss"))

// A monster an encounter fields may arrive in a later round, flee or surrender once its break is met, and win the
// fight early by falling, each as written on its line; one written to arrive or flee at no point given is left out.
class EncounterPlansTest {
    @Test
    fun `a line reads the round it arrives in and how many of it falling wins the fight`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 2, arrives = 3, endsFight = 1))

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, arrives: { round: 3 }, endsFight: { falls: 1 } }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line flees once bloodied and surrenders at a number of hit points`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Bloodied(), surrenders = Break.AtHp(4)))

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: bloodied, surrenders: { hp: 4 } }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line flees once a monster fielded beside it falls`() {
        // Given
        val expected = listOf(
            DndEncounter.Fielded(GOBLIN_BOSS, 1),
            DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Falls(listOf(GOBLIN_BOSS))),
        )

        // When
        val actual = fighting("{ id: e, monsters: [{ $BOSS }, { $WARRIORS, flees: { falls: 'srd52:monster/goblin-boss' } }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line gives up together once bloodied or at a number of hit points, written as a map with group`() {
        // Given
        val expected = listOf(
            DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Bloodied(group = true), surrenders = Break.AtHp(4, group = true)),
        )

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: { bloodied: true, group: true }, surrenders: { hp: 4, group: true } }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line flees once so many of a monster fielded beside it fall`() {
        // Given
        val expected = listOf(
            DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Falls(listOf(GOBLIN_WARRIOR), count = 2)),
            DndEncounter.Fielded(GOBLIN_BOSS, 1, surrenders = Break.Falls(listOf(GOBLIN_WARRIOR), group = false)),
        )

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $WARRIORS, flees: { falls: 'srd52:monster/goblin-warrior', count: 2 } }, " +
                "{ $BOSS, surrenders: { falls: 'srd52:monster/goblin-warrior', group: false } }] }",
        ).parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line flees once one of each of a list of monsters fielded beside it falls`() {
        // Given
        val expected = listOf(
            DndEncounter.Fielded(GOBLIN_BOSS, 1),
            DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Falls(listOf(GOBLIN_BOSS, GOBLIN_WARRIOR))),
        )

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $BOSS }, { $WARRIORS, flees: { falls: ['srd52:monster/goblin-boss', 'srd52:monster/goblin-warrior'] } }] }",
        ).parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on the fall of each monster listed only where the encounter fields it`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here", "0.monsters.0.flees.falls: must list at least 1 item")

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $WARRIORS, flees: { falls: ['srd52:monster/goblin-warrior', 'srd52:monster/goblin-boss'] } }] }",
        ).told() + fighting("{ id: e, monsters: [{ $WARRIORS, flees: { falls: [] } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on no more of a monster falling than the encounter fields`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: { falls: 'srd52:monster/goblin-warrior', count: 3 } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break counts only monsters falling, and is bloodied only when written true`() {
        // Given
        val expected = listOf(
            "0.monsters.0.flees.count: not written in any way allowed here",
            "0.monsters.0.surrenders.bloodied: not written in any way allowed here",
        )

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: { hp: 3, count: 2 }, surrenders: { bloodied: false } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every key of how a fight goes on is played, so none is told`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $WARRIORS, arrives: { round: 2 }, flees: bloodied, surrenders: { hp: 3 }, " +
                "endsFight: { falls: 2 } }] }",
        ).toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that arrives later or flees unnumbered is told and left out of the fight`() {
        // Given
        val expected = listOf(
            "encounters.yaml 0.monsters.1.arrives: arrives later",
            "encounters.yaml 0.monsters.2.flees: flees unnumbered",
        )

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $BOSS }, { $WARRIORS, arrives: later }, { monster: 'srd52:monster/goblin-warrior', flees: unnumbered }] }",
        ).toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line left out for arriving later leaves only the lines written to fight`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_BOSS, 1))

        // When
        val actual = fighting("{ id: e, monsters: [{ $BOSS }, { $WARRIORS, arrives: later }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter whose every line is left out fields no monster`() {
        // Given
        val expected = listOf("0.monsters: must list at least 1 item")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: unnumbered }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster arrives in round 2 or later`() {
        // Given
        val expected = listOf("0.monsters.0.arrives.round: must be at least 2")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, arrives: { round: 1 } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight is won by no more of a line falling than it fields`() {
        // Given
        val expected = listOf("0.monsters.0.endsFight: must be at most 2")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, endsFight: { falls: 3 } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break is bloodied, a number of hit points, or a monster falling, and only one of them`() {
        // Given
        val expected = listOf(
            "0.monsters.0.flees: must be one of \"bloodied\", \"unnumbered\"",
            "0.monsters.0.surrenders: not written in any way allowed here",
            "0.monsters.1.flees.hp: must be at least 1",
            "0.monsters.1.surrenders: must be \"bloodied\"",
        )

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $WARRIORS, flees: frightened, surrenders: { hp: 3, falls: 'srd52:monster/goblin-boss' } }, " +
                "{ $BOSS, flees: { hp: 0 }, surrenders: unnumbered }] }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break waits on the fall of a monster the encounter fields`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, surrenders: { falls: 'srd52:monster/goblin-boss' } }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line breaking on the fall of a monster left out is told and left out, keeping the rest of the encounter`() {
        // Given
        val expected = listOf(
            "encounters.yaml 0.monsters.0.arrives: arrives later",
            "encounters.yaml 0.monsters.1: a break on a monster left out",
            "encounters.yaml 0.monsters.2: a break on a monster left out",
        ) to listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 1))

        // When
        val read = fighting(
            "{ id: e, monsters: [{ $BOSS, arrives: later }, { $WARRIORS, flees: { falls: 'srd52:monster/goblin-boss' } }, " +
                "{ monster: 'srd52:monster/bugbear-warrior', surrenders: { falls: 'srd52:monster/goblin-warrior', count: 2 } }, " +
                "{ monster: 'srd52:monster/goblin-warrior' }] }",
        )
        val actual = read.toldNotPlayed() to read.parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break written with none of bloodied, hit points or a monster falling is refused`() {
        // Given
        val expected = listOf("0.monsters.0.flees: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, flees: { group: true } }] }").told()

        // Then
        assertEquals(expected, actual)
    }
}
