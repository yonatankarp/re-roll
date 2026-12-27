package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that leaves effects besides its damage plays them where every effect of its `onHit` plays, in the
// order written: knocked Prone (`applyCondition: prone`), with its size limit (`maxSize`) where written. A list holding
// any effect the rules do not play, or one written otherwise, is told whole by `onHit` and the attack plays without any
// of it, as before.

private const val AT = "actions.0.activation.resolution"

private const val A_BITE_ATTACK = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"

private val TOLD_WHOLE = listOf(NotPlayedYet("$AT.onHit", "onHit"))

/** A bite whose hit leaves [effects]: what is told of it, and what each of its actions that play leaves on a hit. */
private fun aBiteLeaving(effects: String): Pair<List<NotPlayedYet>, List<List<OnHit>>> =
    aMonsterWith("actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", onHit: [$effects] }"))}]")
        .let { entry -> entry.notPlayed to entry.monster.actions.map { it.onHit } }

/** What the shipped stat block [id] leaves with its action named [action] on a hit, where that action plays. */
private fun shippedHit(id: String, action: String): List<OnHit>? =
    shipped<MonsterEntry>("srd52:monster/$id").monster.actions.singleOrNull { it.name == action }?.onHit

class MonsterOnHitReadTest {
    @Test
    fun `the srd wolf's bite knocks a medium or smaller target prone`() {
        // Given
        val expected = listOf(OnHit.KnockedProne(Size.Medium))

        // When
        val actual = shippedHit("wolf", "Bite")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd tarrasque's tail knocks a huge or smaller target prone`() {
        // Given
        val expected = listOf(OnHit.KnockedProne(Size.Huge))

        // When
        val actual = shippedHit("tarrasque", "Tail")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd balor's flame whip, which pulls as well, is told whole and leaves nothing`() {
        // Given
        val expected = emptyList<OnHit>()

        // When
        val actual = shippedHit("balor", "Flame Whip")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone with no size limit knocks any target prone and tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(OnHit.KnockedProne()))

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone kept a minute, as the srd writes it, is kept until its target stands`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(listOf(OnHit.KnockedProne(Size.Large)))

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, maxSize: large, duration: { minutes: 1 }, repeatSave: false, endsOnDamage: false }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone saved against again is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, repeatSave: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone kept until a moment of the fight is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone, duration: { until: yourNextTurnStart } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone beside a pull, which the rules do not play, is told whole, so neither plays`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: prone }, { kind: forcedMove, feet: 15, direction: toward }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition but prone is told whole and the bite plays without it`() {
        // Given
        val expected = TOLD_WHOLE to listOf(emptyList<OnHit>())

        // When
        val actual = aBiteLeaving("{ kind: applyCondition, condition: stunned, duration: { minutes: 1 } }")

        // Then
        assertEquals(expected, actual)
    }
}
