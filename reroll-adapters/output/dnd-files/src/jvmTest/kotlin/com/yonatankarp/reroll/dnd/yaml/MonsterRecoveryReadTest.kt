package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rulebook.goblinAmbushRulebook
import com.yonatankarp.reroll.dnd.rulebook.id
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Undead Fortitude plays as printed, sparing Radiant damage alone: one written to spare another type
// is told and gives nothing. The shipped zombie and ogre zombie print it, and the goblin warrior does not. Its
// Regeneration plays where nothing stops it: one that damage stops, that ends a condition too or that works only while
// Bloodied is told and gives nothing. The shipped oni and shield guardian regain 10; the troll and its limb, stopped
// by Acid and Fire, regain nothing yet.
class MonsterRecoveryReadTest {
    @Test
    fun `undead fortitude is read untold`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to true

        // When
        val read = aMonsterWith("passives: [{ kind: undeadFortitude }]")
        val actual = read.notPlayed to read.monster.undeadFortitude

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undead fortitude sparing another type is told and gives nothing`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.except", "except")) to false

        // When
        val read = aMonsterWith("passives: [{ kind: undeadFortitude, except: [fire] }]")
        val actual = read.notPlayed to read.monster.undeadFortitude

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped zombie and ogre zombie have undead fortitude and the goblin warrior none`() {
        // Given
        val expected = mapOf("zombie" to true, "ogre-zombie" to true, "goblin-warrior" to false)

        // When
        val actual = expected.keys.associateWith { name ->
            goblinAmbushRulebook.monster(Monster.Id(id("srd52:monster/$name")))?.undeadFortitude
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regeneration that nothing stops is read untold`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to 10

        // When
        val read = aMonsterWith("passives: [{ kind: regeneration, hp: 10, stoppedBy: [] }]")
        val actual = read.notPlayed to read.monster.regeneration

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of regeneration the rules do not play is told and gives nothing`() {
        // Given
        val rows = mapOf(
            "damage that stops it" to ("passives: [{ kind: regeneration, hp: 15, stoppedBy: [acid, fire] }]" to (listOf(NotPlayedYet("passives.0.stoppedBy", "stoppedBy")) to null)),
            "a condition it ends" to ("passives: [{ kind: regeneration, hp: 5, stoppedBy: [], cures: true }]" to (listOf(NotPlayedYet("passives.0.cures", "cures")) to null)),
            "only while bloodied" to ("passives: [{ kind: regeneration, hp: 5, stoppedBy: [], bloodied: true }]" to (listOf(NotPlayedYet("passives.0.bloodied", "bloodied")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aMonsterWith(row.first).let { it.notPlayed to it.monster.regeneration } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `the shipped oni and shield guardian regenerate 10 and the troll and its limb nothing yet`() {
        // Given
        val expected = mapOf("oni" to 10, "shield-guardian" to 10, "troll" to null, "troll-limb" to null)

        // When
        val actual = expected.keys.associateWith { name ->
            requireNotNull(goblinAmbushRulebook.monster(Monster.Id(id("srd52:monster/$name")))).regeneration
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regeneration of no hit points is refused`() {
        // Given
        val expected = listOf("0.passives.0.hp: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("passives: [{ kind: regeneration, hp: 0, stoppedBy: [] }]")

        // Then
        assertEquals(expected, actual)
    }
}
