package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's condition immunities are read from its passives, one condition each, and its immunity to Exhaustion;
// one held only while the monster is Bloodied is told and left out.
class MonsterConditionImmunityTest {
    @Test
    fun `each condition immunity a stat block prints is read and tells nothing`() {
        // Given
        val expected = setOf(Condition.Poisoned, Condition.Prone) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith(
            "passives: [{ kind: conditionImmunity, condition: poisoned }, { kind: conditionImmunity, condition: prone }]",
        )
        val actual = Condition.entries.filter { read.monster.immuneTo(it) == true }.toSet() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition immunity held only while bloodied is told and left out`() {
        // Given
        val expected = emptySet<Condition>() to listOf(NotPlayedYet("passives.0.bloodied", "bloodied"))

        // When
        val read = aMonsterWith("passives: [{ kind: conditionImmunity, condition: charmed, bloodied: true }]")
        val actual = Condition.entries.filter { read.monster.immuneTo(it) == true }.toSet() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the rules do not know is refused`() {
        // Given
        val expected = listOf(
            "0.passives.0.condition: must be one of \"blinded\", \"charmed\", \"deafened\", \"frightened\", \"grappled\", " +
                "\"incapacitated\", \"invisible\", \"paralyzed\", \"petrified\", \"poisoned\", \"prone\", \"restrained\", " +
                "\"stunned\", \"unconscious\"",
        )

        // When
        val actual = toldOfAMonsterWith("passives: [{ kind: conditionImmunity, condition: exhaustion }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `immunity to exhaustion is read and tells nothing while a stat block without it is not immune`() {
        // Given
        val expected = listOf(true to emptyList<NotPlayedYet>(), false to emptyList())

        // When
        val actual = listOf("passives: [{ kind: noExhaustion }]", "passives: []").map { passives ->
            aMonsterWith(passives).let { it.monster.immuneToExhaustion to it.notPlayed }
        }

        // Then
        assertEquals(expected, actual)
    }
}
