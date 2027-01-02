package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import kotlin.test.Test
import kotlin.test.assertEquals

// A +N weapon adds N to its attack rolls and its damage rolls. The plain weapons' reads on the same seeds are those the
// other weapon tests pin: a longsword's "16:d8,d8" and "8:d8" for the strong fighter, a javelin thrown "8:d6,d6" and
// "6:d6", a blowgun's flat "4:" for the nimble rogue.
private fun aLongsword(plus: Weapon.Plus) = Weapon(
    Weapon.Category.Martial,
    Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
    setOf(Weapon.Property.Versatile),
    null,
    Weapon.Mastery.Sap,
    magical = true,
    plus = plus,
)

private val aJavelinPlusTwo = Weapon(
    Weapon.Category.Simple,
    Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
    setOf(Weapon.Property.Thrown),
    Weapon.Range(30, 120),
    Weapon.Mastery.Slow,
    magical = true,
    plus = Weapon.Plus(2, 2),
)

private val aBlowgunPlusOne = Weapon(
    Weapon.Category.Martial,
    Weapon.BaseDamage.Flat(1, DamageType.Piercing),
    setOf(Weapon.Property.Ammunition, Weapon.Property.Loading),
    Weapon.Range(25, 100),
    Weapon.Mastery.Vex,
    magical = true,
    plus = Weapon.Plus(1, 1),
)

class WeaponMagicTest {
    @Test
    fun `a plus one longsword deals one more than a plain one on a hit and on a critical hit`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "17:d8,d8", hit = "9:d8")

        // When
        val actual = aLongsword(Weapon.Plus(1, 1)).attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus one longsword adds one to its attack roll`() {
        // Given
        val expected = 1

        // When
        val actual = aLongsword(Weapon.Plus(1, 1)).attack(strongFighter, proficient = true, twoHanded = false).plus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to the attack roll alone leaves the damage a plain longswords`() {
        // Given
        val expected = AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8")

        // When
        val actual = aLongsword(Weapon.Plus(1, 0)).attack(strongFighter, proficient = true, twoHanded = false)
            .readBy(strongFighter)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to damage alone adds nothing to the attack roll`() {
        // Given
        val expected = 0

        // When
        val actual = aLongsword(Weapon.Plus(0, 1)).attack(strongFighter, proficient = true, twoHanded = false).plus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus two javelin thrown adds two to its attack and to its damage`() {
        // Given
        val expected = 2 to AttackRead(
            Ability.Strength, DamageType.Piercing,
            critical = "10:d6,d6", hit = "8:d6", range = 120, normalRange = 30,
        )

        // When
        val actual = aJavelinPlusTwo.thrown(strongFighter, proficient = true)?.let { it.plus to it.readBy(strongFighter) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus one blowgun adds one to its attack roll`() {
        // Given
        val expected = 1

        // When
        val actual = aBlowgunPlusOne.attack(nimbleRogue, proficient = true, twoHanded = false).plus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus one blowgun adds one to its flat damage`() {
        // Given
        val expected = AttackRead(
            Ability.Dexterity, DamageType.Piercing, critical = "5:", hit = "5:", range = 100, normalRange = 25,
        )

        // When
        val actual = aBlowgunPlusOne.attack(nimbleRogue, proficient = true, twoHanded = false).readBy(nimbleRogue)

        // Then
        assertEquals(expected, actual)
    }
}
