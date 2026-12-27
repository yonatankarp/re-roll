package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import kotlin.test.Test
import kotlin.test.assertEquals

// Martial Arts on a level 1 monk (SRD 5.2.1 Monk, Martial Arts): while it wears no armour, holds no Shield and wields
// only Monk weapons (Simple Melee weapons, Martial Melee weapons with Light), its Unarmed Strike and Monk weapons use
// Dexterity when greater and at least the d6 of its level; otherwise its Unarmed Strike is 1 plus Strength. The monk has
// Strength 10 and Dexterity 16 unless a test says otherwise, so +2 proficiency and +3 Dexterity.

/** A level 1 monk of Strength 10 and Dexterity 16 (or [strength] and [dexterity]), in [gear]. */
private fun theMonk(vararg gear: Character.Equipped, strength: Int = 10, dexterity: Int = 14, characterClass: CharacterClass = MONK_WITH_MARTIAL_ARTS) =
    Character(monkPregen(strength, dexterity, characterClass).built(), gear.toList())

/** [id]'s attack as "+bonus dice+modifier", or "+bonus total" for flat damage. */
private fun strikeOf(monk: Character, id: KnownAction.Id = KnownAction.Id.UnarmedStrike): String {
    val attack = actionOf(monk, id).attack
    val amount = attack.damage.single().amount
    val dice = amount.diceFor(monk)?.let { "${it.count}d${it.die.sides}+" }.orEmpty()
    return "+${attack.bonus} $dice${amount.bonusFor(monk)}"
}

private val PLAIN_STRIKE = "+2 1"

class CharacterMartialArtsTest {
    @Test
    fun `a monk's unarmed strike deals the martial arts die plus dexterity`() {
        // Given
        val expected = "+5 1d6+3"

        // When
        val actual = strikeOf(theMonk())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk's unarmed strike uses strength when it is higher`() {
        // Given: Strength 18 and Dexterity 12
        val expected = "+6 1d6+4"

        // When
        val actual = strikeOf(theMonk(strength = 18, dexterity = 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk in armour makes a plain unarmed strike`() {
        // Given
        val expected = PLAIN_STRIKE

        // When
        val actual = strikeOf(theMonk(leather))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with a shield makes a plain unarmed strike`() {
        // Given
        val expected = PLAIN_STRIKE

        // When
        val actual = strikeOf(theMonk(shield))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk holding a martial weapon without light gets no martial arts, even bare-handed`() {
        // Given: the strict reading of wielding only Monk weapons
        val expected = listOf(PLAIN_STRIKE, PLAIN_STRIKE)

        // When
        val actual = listOf(theMonk(longsword), theMonk(rapier, dagger)).map { strikeOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart in hand counts as a ranged weapon and bars martial arts`() {
        // Given
        val expected = PLAIN_STRIKE

        // When
        val actual = strikeOf(theMonk(wielded("dart", SrdEquipment.dart)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bow or a crossbow in hand fires ammunition and bars martial arts`() {
        // Given
        val expected = listOf(PLAIN_STRIKE, PLAIN_STRIKE)

        // When
        val actual = listOf(wielded("shortbow", SrdEquipment.shortbow), wielded("light-crossbow", SrdEquipment.lightCrossbow))
            .map { strikeOf(theMonk(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a simple or a light martial weapon keeps martial arts and swings with it`() {
        // Given: the dagger's d4 and the shortsword's d6 rise to or stay at the d6, the spear in both hands keeps its d8
        val expected = listOf("+5 1d6+3", "+5 1d6+3", "+5 1d8+3", "+5 1d6+3")

        // When
        val monk = theMonk(dagger, shortsword, spear)
        val actual = listOf(swing("dagger"), swing("shortsword"), swing("spear"), KnownAction.Id.UnarmedStrike).map { strikeOf(monk, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown monk weapon is made with martial arts too`() {
        // Given
        val expected = "+5 1d6+3"

        // When
        val actual = strikeOf(theMonk(dagger), throwOf("dagger"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character without martial arts makes a plain unarmed strike unarmoured`() {
        // Given
        val expected = PLAIN_STRIKE

        // When
        val actual = strikeOf(theMonk(characterClass = characterClass("srd52:class/monk")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk's handaxe, no finesse weapon, counts as swung with dexterity`() {
        // Given: so Rage's damage, which wants Strength, does not add to it
        val expected = Dexterity

        // When
        val actual = theMonk(wielded("handaxe", SrdEquipment.handaxe)).attackAbility(swing("handaxe"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk's grapple and its unarmed strike count as made with dexterity, in armour with strength`() {
        // Given
        val expected = listOf(Dexterity, Dexterity, Strength)

        // When
        val actual = listOf<Ability?>(theMonk().unarmedAbility, theMonk().attackAbility(KnownAction.Id.UnarmedStrike), theMonk(leather).unarmedAbility)

        // Then
        assertEquals(expected, actual)
    }
}
