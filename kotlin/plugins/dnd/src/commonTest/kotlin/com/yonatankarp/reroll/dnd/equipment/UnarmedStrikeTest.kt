package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class UnarmedStrikeTest {
    @Test
    fun `the unarmed strike deals one plus the strength modifier however nimble the creature`() {
        // Given: by Strength score, with Dexterity 18
        val table = listOf(
            1 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "-4:", hit = "-4:"),
            8 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "0:", hit = "0:"),
            9 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "0:", hit = "0:"),
            10 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "1:", hit = "1:"),
            11 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "1:", hit = "1:"),
            16 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "4:", hit = "4:"),
            20 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "6:", hit = "6:"),
            30 to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "11:", hit = "11:"),
        )
        val expected = table.map { (_, attack) -> attack }

        // When
        val actual = table.map { (strength, _) ->
            val abilities = abilityScores(strength = strength, dexterity = 18)
            Weapon.unarmedStrike(abilities).readBy(abilities)
        }

        // Then
        assertEquals(expected, actual)
    }
}
