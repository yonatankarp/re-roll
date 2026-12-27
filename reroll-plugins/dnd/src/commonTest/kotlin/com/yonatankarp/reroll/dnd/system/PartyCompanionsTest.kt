package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.RunSetup
import kotlin.test.Test
import kotlin.test.assertEquals

// A party setting out with companions: each made in the party's order, with a class no companion before it took while
// one is left, and the player still choosing a character.
class PartyCompanionsTest {
    private val five = (1..5).map { aCompanionSettingOut(ActorId("a$it")) }.toTypedArray()

    @Test
    fun `each companion goes by the name its party gave it`() {
        // Given
        val named = listOf("Tobin", "Bram", "Oren").mapIndexed { place, name ->
            RunSetup.Member(ActorId("companion-${place + 1}"), name, RunSetup.Member.Role.Companion)
        }
        val expected = listOf("Tobin", "Bram", "Oren")

        // When
        val party = aPartySetOut("u8a", *named.toTypedArray()).first
        val actual = named.map { party.getValue(it.id).name }

        // Then
        assertEquals(expected, actual)
    }

    // The party draws the names before the rules make anyone, so a companion is made alike under any name.
    @Test
    fun `a companion's name draws no dice of its own`() {
        // Given
        val expected = drawsMakingTheAllyOn("comp-0")

        // When
        val actual = aPartySetOut("comp-0", RunSetup.Member(THE_NEW_ALLY, "Sera", RunSetup.Member.Role.Companion)).second.rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `five companions take each class once before the fifth draws among them all`() {
        // Given
        val expected = listOf(CLERIC, WIZARD, FIGHTER, ROGUE, ROGUE).map { it.id }

        // When
        val party = aPartySetOut("five", *five).first
        val actual = five.map { member -> party.getValue(member.id).build?.classes?.first()?.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player sets out among the companions with no character yet`() {
        // Given
        val expected = aPlayerWithNoCharacter()

        // When
        val actual = aPartySetOut("five", *five).first.getValue(THE_PLAYER.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion listed before the player is made all the same`() {
        // Given
        val expected = CLERIC.id
        val setup = RunSetup(emptyMap(), listOf(aCompanionSettingOut(), THE_PLAYER), seeded("first"))

        // When
        val actual = THE_RULES_WITH_COMPANIONS.createRun(setup).actors.getValue(THE_NEW_ALLY).build?.classes?.first()?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party keeps the order it was given`() {
        // Given
        val setup = RunSetup(emptyMap(), listOf(aCompanionSettingOut(), THE_PLAYER), seeded("first"))
        val expected = listOf(THE_NEW_ALLY, THE_PLAYER.id)

        // When
        val actual = THE_RULES_WITH_COMPANIONS.createRun(setup).actors.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party of the player alone draws no dice`() {
        // Given
        val expected = emptyList<Dice.Roll>()

        // When
        val actual = aPartySetOut("solo").second.rolls

        // Then
        assertEquals(expected, actual)
    }
}
