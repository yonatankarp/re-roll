package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that forces a save on the creature that set it off: set off by a creature starting its turn
// near the monster (`turnStart`) or dealing it damage from near it (`damaged`), each within some feet, at one foe. Any
// other piece beside it is told, and the action is left out at its place.

/** A save Reaction set off as [trigger], at [targeting], costing [cost], with [keys] before its activation. */
private fun aSaveReaction(
    trigger: String = "{ turnStart: true, within: 30 }",
    targeting: String = "{ creatures: 1, range: 30, side: enemy, seen: true }",
    cost: String = "[reaction]",
    keys: String = "",
) = "{ name: Gaze, $keys activation: { cost: $cost, trigger: $trigger, targeting: $targeting, " +
    "resolution: { kind: save, ability: wis, dc: { base: 15, add: [] }, damage: [], onSuccessDamage: none, " +
    "onFail: [{ kind: applyCondition, condition: frightened, duration: { until: turnEnd } }], onSuccess: [] } } }"

// What a read save Reaction plays, as a test compares it: what sets it off, how far it reaches, whether only at one seen,
// and the condition its failure gives with how long it lasts.
private fun Monster.SaveAction.played() =
    listOf(reaction, feet, seen, save.afflicts.map { it.condition to it.lasts })

private fun reactionsOf(keys: String) = aMonsterWith("actions: [$A_CLAW, $keys]").let { read ->
    read.monster.saveReactions.mapValues { (_, it) -> it.played() } to read.notPlayed.map { it.piece }
}

class MonsterSaveReactionReadTest {
    @Test
    fun `a gaze set off by a creature starting its turn within 30 feet is read at its place and tells nothing`() {
        // Given
        val expected = mapOf(
            1 to listOf(Monster.SaveAction.Reaction.TurnStart(30), 30, true, listOf(Condition.Frightened to Monster.Lasting.UntilTheTurnEnds)),
        ) to emptyList<String>()

        // When
        val actual = reactionsOf(aSaveReaction())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save reaction set off by damage from within 5 feet is read with the use it spends`() {
        // Given
        val expected = Monster.SaveAction.Reaction.Damaged(5) to Pool.of("day:spite")

        // When
        val read = aMonsterWith(
            "actions: [$A_CLAW, ${aSaveReaction("{ damaged: true, within: 5 }", cost = "[reaction, { resource: 'day:spite' }]", keys = "perDay: 1,")}]",
        )
        val reaction = read.monster.saveReactions.getValue(1)
        val actual = reaction.reaction to (reaction.uses as? Monster.Action.Uses.PerDay)?.pool

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save reaction is no save action taken on the monster's turn`() {
        // Given
        val expected = emptyMap<Int, Monster.SaveAction>()

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, ${aSaveReaction()}]").monster.saveActions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger both of a turn starting and of damage is told whole`() {
        // Given
        val expected = emptyMap<Int, List<Any?>>() to listOf("trigger")

        // When
        val actual = reactionsOf(aSaveReaction("{ turnStart: true, damaged: true, within: 30 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger within no feet is told whole`() {
        // Given
        val expected = emptyMap<Int, List<Any?>>() to listOf("trigger")

        // When
        val actual = reactionsOf(aSaveReaction("{ damaged: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage only from a melee attack is told by its melee`() {
        // Given
        val expected = emptyMap<Int, List<Any?>>() to listOf("melee")

        // When
        val actual = reactionsOf(aSaveReaction("{ damaged: true, melee: true, within: 5 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save reaction at two creatures is told by its targeting`() {
        // Given
        val expected = emptyMap<Int, List<Any?>>() to listOf("targeting")

        // When
        val actual = reactionsOf(aSaveReaction(targeting = "{ creatures: 2, range: 30, side: enemy }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save reaction spending two pools is told by its cost`() {
        // Given
        val expected = emptyMap<Int, List<Any?>>() to listOf("cost")

        // When
        val actual = reactionsOf(aSaveReaction(cost = "[reaction, { resource: 'day:a' }, { resource: 'day:b' }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped chain devil's unnerving gaze plays and tells nothing`() {
        // Given
        val expected = listOf(
            Monster.SaveAction.Reaction.TurnStart(30), 30, true, listOf(Condition.Frightened to Monster.Lasting.UntilTheTurnEnds),
        ) to emptyList<NotPlayedYet>()

        // When
        val devil = shipped<MonsterEntry>("srd52:monster/chain-devil")
        val (place, gaze) = devil.monster.saveReactions.entries.single()
        val actual = gaze.played() to devil.notPlayed.filter { it.at.startsWith("actions.$place.") }

        // Then
        assertEquals(expected, actual)
    }
}
