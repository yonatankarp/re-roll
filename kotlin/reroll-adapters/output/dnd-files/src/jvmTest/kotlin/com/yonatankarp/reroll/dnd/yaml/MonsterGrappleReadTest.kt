package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that grapples its target and does nothing else plays, with the escape DC printed on the action's
// own line of the stat block's text. With no DC printed there, or anything else beside the grapple, the grapple is a
// rider, told, and the attack plays without it, as before.

private const val AT = "actions.0.activation.resolution"

private const val GRAPPLED = "{ kind: applyCondition, condition: grappled, duration: { minutes: 1 }, repeatSave: false, " +
    "endsOnDamage: false, maxSize: large }"

private const val PRINTED = "Bite. The target has the Grappled condition (escape DC 13).\nClaw. Escape DC 9 does not belong to the bite."

private val TOLD = listOf(NotPlayedYet("$AT.onHit", "onHit"))

/** A bite whose hit leaves [effects], on a stat block printing [text]. */
private fun aBiteGrappling(effects: String = GRAPPLED, text: String = PRINTED) = aMonsterWith(
    "actions: [${anAttack("Bite", clawResolvedBy(A_BITE_ATTACK.dropLast(2) + ", onHit: [$effects] }"))}], " +
        "text: \"${text.replace("\n", "\\n")}\"",
)

/** What is told of the bite, and the escape DC of each action that plays. */
private fun read(effects: String = GRAPPLED, text: String = PRINTED): Pair<List<NotPlayedYet>, List<Dc?>> =
    aBiteGrappling(effects, text).let { entry -> entry.notPlayed to entry.monster.actions.map { it.grapple?.escape } }

class MonsterGrappleReadTest {
    @Test
    fun `a hit that only grapples plays with the escape DC printed on its own line`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(13))

        // When
        val actual = read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple with no escape DC printed on its line is told and the attack plays without it`() {
        // Given
        val expected = TOLD to listOf<Dc?>(null)

        // When
        val actual = read(text = "Bite. The target has the Grappled condition.\nClaw. The target has the Grappled condition (escape DC 9).")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line naming the action after a parenthesis is its own`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(15))

        // When
        val actual = read(text = "Bite (Recharge 5-6). The target has the Grappled condition (Escape DC 15).")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple written with only its kind and condition plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Dc.of(13))

        // When
        val actual = read("{ kind: applyCondition, condition: grappled, casterIncapacitated: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple written to stay on one creature at a time holds one, and one written without holds any`() {
        // Given
        val bite = { oneTarget: String ->
            "{ name: Bite, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }$oneTarget, " +
                "resolution: ${A_BITE_ATTACK.dropLast(2)}, onHit: [$GRAPPLED] } } }"
        }
        val expected = listOf(Monster.Action.Grapple(Dc.of(13), oneAtATime = true), Monster.Action.Grapple(Dc.of(13)))

        // When
        val actual = listOf(", oneTarget: true", "").map { written ->
            aMonsterWith("actions: [${bite(written)}], text: \"${PRINTED.replace("\n", "\\n")}\"").monster.actions.single().grapple
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple with anything else to it is told and the attack plays without it`() {
        // Given
        val written = mapOf(
            "a restrained rider" to "$GRAPPLED, { kind: applyCondition, condition: restrained }",
            "a Small size limit" to "{ kind: applyCondition, condition: grappled, maxSize: small }",
            "a time in rounds" to "{ kind: applyCondition, condition: grappled, duration: { rounds: 1 } }",
            "a repeated save" to "{ kind: applyCondition, condition: grappled, repeatSave: true }",
            "an end on damage" to "{ kind: applyCondition, condition: grappled, endsOnDamage: true }",
            "another piece" to "{ kind: applyCondition, condition: grappled, escape: { ability: str } }",
            "another condition" to "{ kind: applyCondition, condition: restrained }",
        )
        val expected = written.mapValues { TOLD to listOf<Dc?>(null) }

        // When
        val actual = written.mapValues { (_, effects) -> read(effects) }

        // Then
        assertEquals(expected, actual)
    }
}

// The bite's resolution: +5 to hit for 2d4 Piercing damage.
private const val A_BITE_ATTACK = "{ kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] }"
