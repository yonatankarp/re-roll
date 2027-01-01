package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rulebook.goblinAmbushRulebook
import com.yonatankarp.reroll.dnd.rulebook.id
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Undead Fortitude plays as printed, sparing Radiant damage alone: one written to spare another type
// is told and gives nothing. The shipped zombie and ogre zombie print it, and the goblin warrior does not.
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
}
