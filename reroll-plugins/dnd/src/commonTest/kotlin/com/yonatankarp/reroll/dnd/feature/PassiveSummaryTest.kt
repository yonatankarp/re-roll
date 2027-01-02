package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What each passive adds to the numbers a character's passives fold together. One test for each kind that adds to
// one, and one for every kind that adds to none, whose own rule is read by its kind.

private val A_FORMULA = Formula(2, emptyList(), null)
private val A_POOL = Pool.of("a-pool")

private val ADDING_NOTHING = listOf(
    Passive.UnarmoredDefense(10, listOf(Ability.Dexterity, Ability.Constitution), withShield = true),
    Passive.SavageAttacker,
    Passive.InspirationAfterRest(Rest.Long),
    Passive.TwoWeaponFighting,
    Passive.HitPointPerLevel,
    Passive.InitiativeAdvantage,
    Passive.InitiativeSwap,
    Passive.AdvantageOnChecks(Skill.Athletics),
    Passive.RescuedCheck(DiceExpression.of("1d10"), A_POOL),
    Passive.SneakAttack(Amount.Rolled(DiceExpression.of("1d6"), ScalingKey.of("sneakAttackD6"))),
    Passive.JumpsByDexterity,
    Passive.ClimbSpeed,
    Passive.SlotRecovery(A_FORMULA, A_POOL),
    Passive.PotentCantrip,
    Passive.CantripRider(requireNotNull(ContentId.parse("srd52:class/warlock")), A_FORMULA, A_FORMULA),
    Passive.CheckBonus(Skill.Arcana, A_FORMULA),
    Passive.MartialTraining,
    Passive.SlotHealing(A_FORMULA),
    Passive.FreeCasts(A_POOL, setOf(BLESS.id)),
    Passive.RerollsAOne,
    Passive.HalfProficiency,
    Passive.CheckFloor(D20Face.of(10)),
)

class PassiveSummaryTest {
    @Test
    fun `Armor Class in armour adds its bonus while armour is worn`() {
        // Given
        val expected = PassiveSummary(armorClassInArmor = 1)

        // When
        val actual = Passive.ArmorClassInArmor(1).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `proficiency to Initiative adds the proficiency bonus to Initiative`() {
        // Given
        val expected = PassiveSummary(proficiencyToInitiative = true)

        // When
        val actual = Passive.ProficiencyToInitiative.summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a speed bonus adds its feet to the speed`() {
        // Given
        val expected = PassiveSummary(speed = 5)

        // When
        val actual = Passive.SpeedBonus(5).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Darkvision adds its reach`() {
        // Given
        val expected = PassiveSummary(darkvision = 60)

        // When
        val actual = Passive.Darkvision(60).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Resistance adds the damage type it resists`() {
        // Given
        val expected = PassiveSummary(resists = DamageType.Poison)

        // When
        val actual = Passive.Resistance(DamageType.Poison).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical range adds the lowest d20 that lands a Critical Hit`() {
        // Given
        val expected = PassiveSummary(criticalFrom = face(19))

        // When
        val actual = Passive.CriticalRange(face(19)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `prepared spells add the spells always prepared`() {
        // Given
        val expected = PassiveSummary(preparedSpells = listOf(BLESS, CURE_WOUNDS))

        // When
        val actual = Passive.PreparedSpells(listOf(BLESS, CURE_WOUNDS)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour training adds the armour types it trains with`() {
        // Given
        val expected = PassiveSummary(armorTraining = setOf(Armor.Type.Heavy))

        // When
        val actual = Passive.ArmorTraining(setOf(Armor.Type.Heavy)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bonus tactics add the tactics taken with the Bonus Action`() {
        // Given
        val expected = PassiveSummary(bonusTactics = setOf(Tactic.Dash, Tactic.Disengage, Tactic.Hide))

        // When
        val actual = Passive.BonusTactics(setOf(Tactic.Dash, Tactic.Disengage, Tactic.Hide)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every other passive adds to none of the numbers`() {
        // Given
        val expected = List(ADDING_NOTHING.size) { PassiveSummary() }

        // When
        val actual = ADDING_NOTHING.map { it.summary }

        // Then
        assertEquals(expected, actual)
    }
}
