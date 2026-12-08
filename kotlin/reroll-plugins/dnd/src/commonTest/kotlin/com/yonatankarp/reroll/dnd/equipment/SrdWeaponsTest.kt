package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

class SrdWeaponsTest {
    @Test
    fun `every srd weapon attacks with its own ability range and damage`() {
        // Given: each weapon in one hand of a fighter with Strength 16 and Dexterity 12
        val table = listOf(
            "battleaxe" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8"),
            "blowgun" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "2:", hit = "2:", range = 100, normalRange = 25,
            ),
            "club" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d4,d4", hit = "4:d4"),
            "dagger" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "8:d4,d4", hit = "4:d4"),
            "dart" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "8:d4,d4", hit = "4:d4"),
            "flail" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "16:d8,d8", hit = "8:d8"),
            "glaive" to AttackRead(
                Ability.Strength, DamageType.Slashing,
                critical = "6:d10,d10", hit = "4:d10", range = 10,
            ),
            "greataxe" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d12,d12", hit = "12:d12"),
            "greatclub" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "16:d8,d8", hit = "8:d8"),
            "greatsword" to AttackRead(
                Ability.Strength, DamageType.Slashing,
                critical = "15:d6,d6,d6,d6", hit = "12:d6,d6",
            ),
            "halberd" to AttackRead(
                Ability.Strength, DamageType.Slashing,
                critical = "6:d10,d10", hit = "4:d10", range = 10,
            ),
            "hand-crossbow" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "6:d6,d6", hit = "4:d6", range = 120, normalRange = 30,
            ),
            "handaxe" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d6,d6", hit = "6:d6"),
            "heavy-crossbow" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "4:d10,d10", hit = "2:d10", range = 400, normalRange = 100,
            ),
            "javelin" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "8:d6,d6", hit = "6:d6"),
            "lance" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "6:d10,d10", hit = "4:d10", range = 10,
            ),
            "light-crossbow" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "14:d8,d8", hit = "6:d8", range = 320, normalRange = 80,
            ),
            "light-hammer" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d4,d4", hit = "4:d4"),
            "longbow" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "14:d8,d8", hit = "6:d8", range = 600, normalRange = 150,
            ),
            "longsword" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "16:d8,d8", hit = "8:d8"),
            "mace" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d6,d6", hit = "6:d6"),
            "maul" to AttackRead(
                Ability.Strength, DamageType.Bludgeoning,
                critical = "15:d6,d6,d6,d6", hit = "12:d6,d6",
            ),
            "morningstar" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8"),
            "musket" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "6:d12,d12", hit = "10:d12", range = 120, normalRange = 40,
            ),
            "pike" to AttackRead(
                Ability.Strength, DamageType.Piercing,
                critical = "6:d10,d10", hit = "4:d10", range = 10,
            ),
            "pistol" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "4:d10,d10", hit = "2:d10", range = 90, normalRange = 30,
            ),
            "quarterstaff" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "8:d6,d6", hit = "6:d6"),
            "rapier" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8"),
            "scimitar" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d6,d6", hit = "6:d6"),
            "shortbow" to AttackRead(
                Ability.Dexterity, DamageType.Piercing,
                critical = "6:d6,d6", hit = "4:d6", range = 320, normalRange = 80,
            ),
            "shortsword" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "8:d6,d6", hit = "6:d6"),
            "sickle" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d4,d4", hit = "4:d4"),
            "sling" to AttackRead(
                Ability.Dexterity, DamageType.Bludgeoning,
                critical = "6:d4,d4", hit = "2:d4", range = 120, normalRange = 30,
            ),
            "spear" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "8:d6,d6", hit = "6:d6"),
            "trident" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8"),
            "war-pick" to AttackRead(Ability.Strength, DamageType.Piercing, critical = "16:d8,d8", hit = "8:d8"),
            "warhammer" to AttackRead(Ability.Strength, DamageType.Bludgeoning, critical = "16:d8,d8", hit = "8:d8"),
            "whip" to AttackRead(Ability.Strength, DamageType.Slashing, critical = "8:d4,d4", hit = "4:d4", range = 10),
        )
        val expected = table.toMap()

        // When
        val actual = SrdEquipment.weapons.mapValues { (_, weapon) ->
            weapon.attack(strongFighter, proficient = true, twoHanded = false).readBy(strongFighter)
        }

        // Then
        assertEquals(expected, actual)
    }
}
