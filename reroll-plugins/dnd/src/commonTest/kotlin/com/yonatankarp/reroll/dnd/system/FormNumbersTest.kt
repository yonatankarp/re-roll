package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.values
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import kotlin.test.Test
import kotlin.test.assertEquals

// A druid's numbers in a form (#238 SH3), as `FormFixture.kt` tells of the druid and its forms.

class FormNumbersTest {
    @Test
    fun `a druid in a wolf's form has the wolf's armor class, not its chain mail and shield's`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = 12

        // When
        val actual = druid.armorClass(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form knows the wolf's bite and none of its weapons`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = listOf(KnownAction.Id.Printed(0) to 4)

        // When
        val actual = druid.knownActions(FORMS_RULEBOOK).map { it.id to it.attack.bonus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a swarm's form at 10 hit points is bloodied by its own maximum and bites with one die`() {
        // Given: the swarm's own maximum is 14, so 10 is not Bloodied by it; the druid's is above 20.
        val druid = theDruidIn(SWARM_FORM, hp = 10)
        val expected = DiceExpression(1, Die.D4)

        // When
        val actual = druid.knownActions(FORMS_RULEBOOK).single().attack.damage.single().amount.diceFor(druid.numbers(FORMS_RULEBOOK))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form walks at the wolf's 40 feet`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = 40

        // When
        val actual = druid.walkingSpeed(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its mind has the wolf's strength, dexterity and constitution and its own mind`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = listOf(14, 15, 12, 10, 16, 10)

        // When
        val actual = druid.numbers(FORMS_RULEBOOK).abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping nothing has the wolf's mind too`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = emptySet())
        val expected = listOf(14, 15, 12, 3, 12, 6)

        // When
        val actual = druid.numbers(FORMS_RULEBOOK).abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form grapples at the wolf's DC`() {
        // Given: 8, the wolf's Strength modifier of 2 and its proficiency bonus of 2.
        val druid = theDruidIn(WOLF_FORM)
        val expected = Dc.of(12)

        // When
        val actual = druid.unarmedDc(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features resists fire by its class feature and not poison by its dwarf traits`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = listOf(true, false)

        // When
        val actual = listOf(DamageType.Fire, DamageType.Poison).map { druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no features resists neither fire nor poison`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = emptySet())
        val expected = listOf(false, false)

        // When
        val actual = listOf(DamageType.Fire, DamageType.Poison).map { druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin immune to the poisoned condition is immune to it`() {
        // Given
        val druid = theDruidIn(POISON_PROOF_FORM)
        val expected = true

        // When
        val actual = druid.immuneTo(Condition.Poisoned, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features sees 30 feet in the dark by its class feature, not 120 by its dwarf traits`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = Senses(30, 0, 0)

        // When
        val actual = druid.senses(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin printing darkvision 60 feet sees that far, beyond its class feature's 30`() {
        // Given
        val druid = theDruidIn(DARK_SEEING_FORM)
        val expected = Senses(60, 0, 0)

        // When
        val actual = druid.senses(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its proficiencies saves on wisdom with its own modifier and proficiency bonus`() {
        // Given: Wisdom 16's 3 and its proficiency bonus of 3, over the wolf's 1.
        val druid = theDruidIn(WOLF_FORM)
        val expected = 6

        // When
        val actual = druid.saveBonus(Ability.Wisdom, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no proficiencies saves on wisdom with its modifier alone`() {
        // Given: its mind kept, Wisdom 16's 3, over the wolf's 1.
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind))
        val expected = 3

        // When
        val actual = druid.saveBonus(Ability.Wisdom, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a dexterity-saving goblin's form saves on dexterity with the goblin's higher bonus`() {
        // Given: the goblin's Dexterity 15's 2 and its proficiency bonus of 2, over the druid's own 2 from that score.
        val druid = theDruidIn(DEXTERITY_SAVING_FORM)
        val expected = 4

        // When
        val actual = druid.saveBonus(Ability.Dexterity, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form checks strength with the wolf's strength`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = 2

        // When
        val actual = druid.checkBonus(Ability.Strength, null, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
