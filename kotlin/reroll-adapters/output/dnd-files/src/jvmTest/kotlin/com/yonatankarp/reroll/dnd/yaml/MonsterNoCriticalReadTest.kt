package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack written `noCritical: true` (a Kotlin-only key) lands no Critical Hit, as a stat block's automatic hit played
// as a roll; any other attack can.

/** A claw attack, +4 to hit, with [more] keys in its attack roll. */
private fun aClaw(more: String) = A_CLAW.replace("flatBonus: 4", "flatBonus: 4$more")

class MonsterNoCriticalReadTest {
    @Test
    fun `an attack written noCritical lands no critical hit, telling nothing`() {
        // Given
        val expected = listOf(false) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aClaw(", noCritical: true")}]")
        val actual = read.monster.stats().actions.map { it.attack.canCrit } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack written noCritical lands none either with the damage it deals while its monster is not Bloodied`() {
        // Given
        val more = ", noCritical: true }, damage: [{ amount: { dice: 1d6, bonus: { base: 2 } }, type: slashing }], " +
            "altDamage: { when: notBloodied, damage: [{ amount: { dice: 2d6 }, type: slashing }] } } } }"
        val claw = A_CLAW.substringBefore(" }, damage:") + more
        val expected = listOf(false)

        // When
        val actual = aMonsterWith("actions: [$claw]").monster.actionsAt(current = 1000).map { it.attack.canCrit }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack writing no noCritical can land a critical hit`() {
        // Given
        val expected = listOf(true)

        // When
        val actual = aMonsterWith("actions: [$A_CLAW]").monster.stats().actions.map { it.attack.canCrit }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's avatar of death's reaping scythe lands no critical hit`() {
        // Given
        val expected = listOf(false)

        // When
        val actual = shipped<MonsterEntry>("srd52:monster/avatar-of-death").monster.stats().actions.map { it.attack.canCrit }

        // Then
        assertEquals(expected, actual)
    }
}
