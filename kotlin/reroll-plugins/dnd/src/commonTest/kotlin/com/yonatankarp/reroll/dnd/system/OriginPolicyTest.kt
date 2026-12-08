package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import kotlin.test.Test
import kotlin.test.assertEquals

// Which ability a companion casts its species' spells with: its highest of Intelligence, Wisdom and Charisma, the first
// listed of equals, its background's increase counted.
class OriginPolicyTest {
    private val mentalSpellcasting = OriginChoice.SpellAbility("spellcasting", listOf(Intelligence, Wisdom, Charisma))

    /** The ability a companion elf fighter picks with these base scores, background and increase. */
    private fun thePickedAbility(
        intelligence: Int,
        wisdom: Int,
        charisma: Int,
        background: Background = SOLDIER,
        increase: Map<Ability, Int> = mapOf(Strength to 2, Constitution to 1),
    ): OriginPick {
        val elf = buildOf(
            abilityScores(intelligence = intelligence, wisdom = wisdom, charisma = charisma), background, increase,
            listOf(level(FIGHTER)), ELF,
        ).built()
        val ahead = Walked.Ahead(mentalSpellcasting, 0, elf.offered(mentalSpellcasting), elf)
        return originPolicyPick(ahead, seeded("spell ability"))
    }

    @Test
    fun `a companion casts with Intelligence when it is the highest, listed first`() {
        // Given
        val expected = OriginPick.SpellAbility(Intelligence)

        // When
        val actual = thePickedAbility(intelligence = 15, wisdom = 12, charisma = 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion casts with Wisdom when it is the highest, listed in the middle`() {
        // Given
        val expected = OriginPick.SpellAbility(Wisdom)

        // When
        val actual = thePickedAbility(intelligence = 12, wisdom = 15, charisma = 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion casts with Charisma when it is the highest, listed last`() {
        // Given
        val expected = OriginPick.SpellAbility(Charisma)

        // When
        val actual = thePickedAbility(intelligence = 8, wisdom = 12, charisma = 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of Intelligence and Wisdom as high as each other, a companion casts with Intelligence, listed first`() {
        // Given
        val expected = OriginPick.SpellAbility(Intelligence)

        // When
        val actual = thePickedAbility(intelligence = 13, wisdom = 13, charisma = 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of Wisdom and Charisma as high as each other, a companion casts with Wisdom, listed first`() {
        // Given
        val expected = OriginPick.SpellAbility(Wisdom)

        // When
        val actual = thePickedAbility(intelligence = 8, wisdom = 13, charisma = 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of all three as high as each other, a companion casts with Intelligence`() {
        // Given
        val expected = OriginPick.SpellAbility(Intelligence)

        // When
        val actual = thePickedAbility(intelligence = 12, wisdom = 12, charisma = 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion counts its background's increase, which lifts its Wisdom past its Intelligence`() {
        // Given
        val expected = OriginPick.SpellAbility(Wisdom)

        // When
        val actual = thePickedAbility(
            intelligence = 14, wisdom = 13, charisma = 8, background = ACOLYTE, increase = mapOf(Wisdom to 2, Charisma to 1),
        )

        // Then
        assertEquals(expected, actual)
    }
}
