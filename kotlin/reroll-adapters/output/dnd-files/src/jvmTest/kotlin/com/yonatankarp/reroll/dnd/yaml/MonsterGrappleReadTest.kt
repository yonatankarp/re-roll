package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that grapples its target and does nothing else plays, at the escape DC written beside the
// condition (`escapeDc`). Without it, or with anything else beside the grapple, the grapple is a rider, told, and the
// attack plays without it, as before. The stat block's text is never read for the DC.

private const val AT = "actions.0.activation.resolution"

private const val GRAPPLED = "{ kind: applyCondition, condition: grappled, escapeDc: 13, duration: { minutes: 1 }, " +
    "repeatSave: false, endsOnDamage: false, maxSize: large }"

private val TOLD = listOf(NotPlayedYet("$AT.onHit", "onHit"))

/** A bite whose hit leaves [effects], on a stat block printing [text] where one is given. */
private fun aBiteGrappling(effects: String, text: String?) = aMonsterWith(
    "actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", onHit: [$effects] }"))}]" +
        (text?.let { ", text: \"$it\"" } ?: ""),
)

/** What is told of the bite, and the escape DC of each action that plays. */
private fun read(effects: String = GRAPPLED, text: String? = null): Pair<List<NotPlayedYet>, List<Dc?>> =
    aBiteGrappling(effects, text).let { entry -> entry.notPlayed to entry.monster.actions.map { it.grapple?.escape } }

class MonsterGrappleReadTest {
    @Test
    fun `a hit that only grapples plays at the escape DC written beside it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(13))

        // When
        val actual = read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple with no escape DC written is told and the attack plays without it, whatever the text prints`() {
        // Given
        val expected = TOLD to listOf<Dc?>(null)

        // When
        val actual = read(
            "{ kind: applyCondition, condition: grappled, maxSize: large }",
            text = "Bite. The target has the Grappled condition (escape DC 13).",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple keeps the size limit written beside it, any of the six, and none where none is written`() {
        // Given
        val written = listOf("tiny", "small", "medium", "large", "huge", "gargantuan")
        val expected = Size.entries.map { listOf(Monster.Action.Grapple(Dc.of(13), it)) } + listOf(listOf(Monster.Action.Grapple(Dc.of(13))))

        // When
        val actual = (written.map { "maxSize: $it" } + "duration: { minutes: 1 }").map { piece ->
            aBiteGrappling("{ kind: applyCondition, condition: grappled, escapeDc: 13, $piece }", null).monster.actions.map { it.grapple }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the written escape DC wins over one the text prints`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(13))

        // When
        val actual = read(text = "Bite. The target has the Grappled condition (escape DC 9).")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape DC below 1 is a mistake the author is told of, and the stat block is refused`() {
        // Given
        val effects = "{ kind: applyCondition, condition: grappled, escapeDc: 0 }"

        // When
        val actual = toldOfAMonsterWith("actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", onHit: [$effects] }"))}]")

        // Then
        assertEquals(true, actual.any { "onHit.0.escapeDc: must be at least 1" in it }, "told: $actual")
    }

    @Test
    fun `a grapple written with only its kind, condition and escape DC plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(15))

        // When
        val actual = read("{ kind: applyCondition, condition: grappled, escapeDc: 15, casterIncapacitated: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple plays whether or not it is written to stay on one creature at a time`() {
        // Given
        val bite = { oneTarget: String ->
            "{ name: Bite, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }$oneTarget, " +
                "resolution: ${A_BITE_ATTACK.dropLast(2)}, onHit: [$GRAPPLED] } } }"
        }
        val expected = listOf(Monster.Action.Grapple(Dc.of(13), Size.Large), Monster.Action.Grapple(Dc.of(13), Size.Large))

        // When
        val actual = listOf(", oneTarget: true", "").map { written -> aMonsterWith("actions: [${bite(written)}]").monster.actions.single().grapple }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's save that grapples on a failure, its escape DC written, is told by its grapple and refuses nothing`() {
        // Given
        val constrict = "{ name: Constrict, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, " +
            "resolution: { kind: save, ability: str, dc: { base: 14 }, onFail: [{ kind: applyCondition, condition: grappled, " +
            "escapeDc: 14 }], onSuccess: [] } } }"
        val expected = listOf(NotPlayedYet("actions.1.activation.resolution.onFail.0", "applyCondition"))

        // When
        val actual = aMonsterWith("actions: [$A_BITE_PLAIN, $constrict]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's save that grapples on a failure tells its escape DC at its place`() {
        // Given
        val expected = NotPlayedYet("activation.resolution.onFail.0.escapeDc", "escapeDc")

        // When
        val actual = aSpellWith(
            "level: 1, duration: { minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 30, side: enemy }, " +
                "resolution: { kind: save, ability: str, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, " +
                "condition: grappled, duration: { minutes: 1 }, escapeDc: 14 }], onSuccess: [] } }",
        ).notPlayed

        // Then
        assertEquals(true, expected in actual, "told: $actual")
    }

    @Test
    fun `a grapple with anything else to it is told and the attack plays without it`() {
        // Given
        val written = mapOf(
            "a restrained rider" to "$GRAPPLED, { kind: applyCondition, condition: restrained }",
            "a size limit that is no size" to "{ kind: applyCondition, condition: grappled, escapeDc: 13, maxSize: big }",
            "a time in rounds" to "{ kind: applyCondition, condition: grappled, escapeDc: 13, duration: { rounds: 1 } }",
            "a repeated save" to "{ kind: applyCondition, condition: grappled, escapeDc: 13, repeatSave: true }",
            "an end on damage" to "{ kind: applyCondition, condition: grappled, escapeDc: 13, endsOnDamage: true }",
            "another piece" to "{ kind: applyCondition, condition: grappled, escapeDc: 13, escape: { ability: str } }",
            "an escape DC written as words" to "{ kind: applyCondition, condition: grappled, escapeDc: thirteen }",
            "another condition" to "{ kind: applyCondition, condition: restrained, escapeDc: 13 }",
        )
        val expected = written.mapValues { TOLD to listOf<Dc?>(null) }

        // When
        val actual = written.mapValues { (_, effects) -> read(effects) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect of another kind written with a grapple's keys never grapples`() {
        // Given
        val effects = "{ kind: stabilize, condition: grappled, escapeDc: 13 }"

        // When
        val actual = read(effects).second

        // Then
        assertEquals(emptyList(), actual.filterNotNull())
    }
}

// A bite with nothing on its hit.
private val A_BITE_PLAIN = anAttack("Bite", clawResolvedBy(A_BITE_ATTACK))

// The bite's resolution: +5 to hit for 2d4 Piercing damage.
private const val A_BITE_ATTACK = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"
