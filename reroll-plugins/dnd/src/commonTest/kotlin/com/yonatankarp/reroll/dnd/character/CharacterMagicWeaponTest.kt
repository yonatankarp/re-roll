package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Weapon
import kotlin.test.Test
import kotlin.test.assertEquals

// The fighter pregen swings a plain longsword at +5 (`CharacterActionsTest`); a +1 one at a bonus one higher.
private val aLongswordPlusOne = wielded(
    "longsword",
    Weapon(
        Weapon.Category.Martial,
        Weapon.BaseDamage.Rolled(DiceExpression.of("1d8"), DamageType.Slashing),
        setOf(Weapon.Property.Versatile),
        null,
        Weapon.Mastery.Sap,
        magical = true,
        plus = Weapon.Plus(1, 1),
    ),
)

class CharacterMagicWeaponTest {
    @Test
    fun `the fighter swings a plus one longsword at plus six`() {
        // Given
        val expected = 6

        // When
        val actual = actionOf(theFighter(gear = listOf(aLongswordPlusOne)), swing("longsword")).attack.bonus

        // Then
        assertEquals(expected, actual)
    }
}
