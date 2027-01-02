package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test

// What hampers a creature a stat block's save failed, and what outlines one a spell's save failed, written in a shape the
// rules do not know: told whole as a piece not played yet, never refused, and the action or the spell left out.

private const val ITS_NEXT_TURN = "{ until: itsNextTurnEnd }"
private const val CONCENTRATING = "{ concentration: true, minutes: 1 }"

private fun aModifier(modifier: String, duration: String) = "{ kind: modifier, modifier: $modifier, duration: $duration }"

private fun aBreath(onFail: String) = aMonsterWith(
    "actions: [$A_CLAW, { name: Breath, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { base: 13, add: [] }, damage: [], onSuccessDamage: none, onFail: [$onFail], onSuccess: [] } } }]",
)

private fun aFire(modifier: String) = aSpellWith(
    "level: 1, duration: $CONCENTRATING, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [${aModifier(modifier, CONCENTRATING)}] } }",
)

class HamperAndOutlineMisreadTest {
    @Test
    fun `a limit on a stat block's target in a shape the rules do not know is told, and its action left out`() {
        // Given
        val rows = mapOf(
            "an unknown key" to aModifier("{ kind: actionLimit, noReactions: true, sluggish: true }", ITS_NEXT_TURN),
            "an unknown key beside it" to "{ kind: modifier, modifier: { kind: actionLimit, noReactions: true }, duration: $ITS_NEXT_TURN, spreads: true }",
            "a speed that is a number" to aModifier("{ kind: actionLimit, speed: 7 }", ITS_NEXT_TURN),
            "no reactions by a word" to aModifier("{ kind: actionLimit, noReactions: often }", ITS_NEXT_TURN),
            "a time with no moment" to aModifier("{ kind: actionLimit, noReactions: true }", "{}"),
            "a number for a time" to aModifier("{ kind: actionLimit, noReactions: true }", "7"),
        )
        val expected = rows.mapValues { true to true }

        // When
        val actual = rows.eachRead { onFail ->
            val read = aBreath(onFail)
            (NotPlayedYet("actions.1.activation.resolution.onFail.0", "actionLimit") in read.notPlayed) to read.monster.saveActions.isEmpty()
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a piece of an outline in a shape the rules do not know is told by its kind, and the spell left out`() {
        // Given
        val rows = mapOf(
            "advantage with an unknown key" to ("{ kind: advantage, on: attacksAgainst, atNight: true }" to "advantage"),
            "advantage on nothing" to ("{ kind: advantage }" to "advantage"),
            "advantage on a number" to ("{ kind: advantage, on: 7 }" to "advantage"),
            "an outline with an unknown key" to ("{ kind: outlined, color: blue }" to "outlined"),
            "light with no feet" to ("{ kind: sheds, light: dim }" to "sheds"),
            "light whose feet are a word" to ("{ kind: sheds, light: dim, feet: ten }" to "sheds"),
            "light that is a number" to ("{ kind: sheds, light: 7, feet: 10 }" to "sheds"),
        )
        val expected = rows.mapValues { (_, row) -> listOf(NotPlayedYet("activation.resolution.onFail.0.modifier", row.second)) to true }

        // When
        val actual = rows.eachRead { (modifier, _) ->
            aFire(modifier).let { read -> read.notPlayed.filter { it.at.endsWith("modifier") } to (read.spell == null) }
        }

        // Then
        assertRows(expected, actual)
    }
}
