package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d6.ts (weaponActivation, thrownActivation,
// unarmedStrike, rollAmount, and deriveStats for the pregens). An attack is written as "ability | proficient | range |
// normal range | damage type | its damage rolled twice over on the seed roll-0, as the total:the dice drawn | rolled
// once on roll-1".
class WeaponTest {
    private val str16dex12 = abilityScores(strength = 16, dexterity = 12)
    private val str10dex16 = abilityScores(strength = 10, dexterity = 16)
    private val str14dex15 = abilityScores(strength = 14, dexterity = 15)
    private val str8dex8 = abilityScores(strength = 8, dexterity = 8)
    private val fighter = SrdTraining.fighterWeapons
    private val rogue = SrdTraining.rogueWeapons
    private val cleric = SrdTraining.clericWeapons
    private val wizard = SrdTraining.wizardWeapons

    private class Row(val weapon: String, val abilities: AbilityScores, val expected: List<String>)

    private enum class How { Swing, Throw, Unarmed }

    private class Pregen(
        val label: String,
        val weapon: Weapon?,
        val how: How,
        val abilities: AbilityScores,
        val training: WeaponTraining,
        val shield: Boolean,
        val expected: String,
    )

    private fun described(attack: Weapon.Attack?, abilities: AbilityScores): String? {
        if (attack == null) return null
        val numbers = FakeNumbers(abilities = abilities)
        fun rolled(seed: String, times: Int): String {
            val dice = SeededDice(RngState.fromSeed(seed))
            val total = attack.damage.amount.roll(numbers, dice, times)
            return "$total:" + dice.rolls.joinToString(",") { "d${it.below}" }
        }
        return listOf(
            attack.ability, attack.proficient, attack.range, attack.normalRange, attack.damage.type,
            rolled("roll-0", 2), rolled("roll-1", 1),
        ).joinToString(" | ")
    }

    @Test
    fun everySrdWeaponAttacksAsTheTypeScriptGameSays() {
        // Given: for each weapon and scores, proficient in one hand, proficient in both, not proficient in one hand
        val table = listOf(
            Row("battleaxe", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | false | 5 | null | Slashing | 16:d8,d8 | 8:d8",
            )),
            Row("battleaxe", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | false | 5 | null | Slashing | 13:d8,d8 | 5:d8",
            )),
            Row("battleaxe", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | false | 5 | null | Slashing | 15:d8,d8 | 7:d8",
            )),
            Row("battleaxe", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | false | 5 | null | Slashing | 12:d8,d8 | 4:d8",
            )),
            Row("blowgun", str16dex12, listOf(
                "Dexterity | true | 100 | 25 | Piercing | 2: | 2:",
                "Dexterity | true | 100 | 25 | Piercing | 2: | 2:",
                "Dexterity | false | 100 | 25 | Piercing | 2: | 2:",
            )),
            Row("blowgun", str10dex16, listOf(
                "Dexterity | true | 100 | 25 | Piercing | 4: | 4:",
                "Dexterity | true | 100 | 25 | Piercing | 4: | 4:",
                "Dexterity | false | 100 | 25 | Piercing | 4: | 4:",
            )),
            Row("blowgun", str14dex15, listOf(
                "Dexterity | true | 100 | 25 | Piercing | 3: | 3:",
                "Dexterity | true | 100 | 25 | Piercing | 3: | 3:",
                "Dexterity | false | 100 | 25 | Piercing | 3: | 3:",
            )),
            Row("blowgun", str8dex8, listOf(
                "Dexterity | true | 100 | 25 | Piercing | 0: | 0:",
                "Dexterity | true | 100 | 25 | Piercing | 0: | 0:",
                "Dexterity | false | 100 | 25 | Piercing | 0: | 0:",
            )),
            Row("club", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
                "Strength | true | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
                "Strength | false | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
            )),
            Row("club", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
                "Strength | true | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
                "Strength | false | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
            )),
            Row("club", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
                "Strength | true | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
                "Strength | false | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
            )),
            Row("club", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
                "Strength | true | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
                "Strength | false | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
            )),
            Row("dagger", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Strength | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Strength | false | 5 | null | Piercing | 8:d4,d4 | 4:d4",
            )),
            Row("dagger", str10dex16, listOf(
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | false | 5 | null | Piercing | 8:d4,d4 | 4:d4",
            )),
            Row("dagger", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 7:d4,d4 | 3:d4",
                "Strength | true | 5 | null | Piercing | 7:d4,d4 | 3:d4",
                "Strength | false | 5 | null | Piercing | 7:d4,d4 | 3:d4",
            )),
            Row("dagger", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 4:d4,d4 | 0:d4",
                "Strength | true | 5 | null | Piercing | 4:d4,d4 | 0:d4",
                "Strength | false | 5 | null | Piercing | 4:d4,d4 | 0:d4",
            )),
            Row("dart", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Strength | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Strength | false | 5 | null | Piercing | 8:d4,d4 | 4:d4",
            )),
            Row("dart", str10dex16, listOf(
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | false | 5 | null | Piercing | 8:d4,d4 | 4:d4",
            )),
            Row("dart", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 7:d4,d4 | 3:d4",
                "Strength | true | 5 | null | Piercing | 7:d4,d4 | 3:d4",
                "Strength | false | 5 | null | Piercing | 7:d4,d4 | 3:d4",
            )),
            Row("dart", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 4:d4,d4 | 0:d4",
                "Strength | true | 5 | null | Piercing | 4:d4,d4 | 0:d4",
                "Strength | false | 5 | null | Piercing | 4:d4,d4 | 0:d4",
            )),
            Row("flail", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
            )),
            Row("flail", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | false | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
            )),
            Row("flail", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
            )),
            Row("flail", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
            )),
            Row("glaive", str16dex12, listOf(
                "Strength | true | 10 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | true | 10 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | false | 10 | null | Slashing | 6:d10,d10 | 4:d10",
            )),
            Row("glaive", str10dex16, listOf(
                "Strength | true | 10 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | true | 10 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | false | 10 | null | Slashing | 3:d10,d10 | 1:d10",
            )),
            Row("glaive", str14dex15, listOf(
                "Strength | true | 10 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | true | 10 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | false | 10 | null | Slashing | 5:d10,d10 | 3:d10",
            )),
            Row("glaive", str8dex8, listOf(
                "Strength | true | 10 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | true | 10 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | false | 10 | null | Slashing | 2:d10,d10 | 0:d10",
            )),
            Row("greataxe", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 8:d12,d12 | 12:d12",
                "Strength | true | 5 | null | Slashing | 8:d12,d12 | 12:d12",
                "Strength | false | 5 | null | Slashing | 8:d12,d12 | 12:d12",
            )),
            Row("greataxe", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 5:d12,d12 | 9:d12",
                "Strength | true | 5 | null | Slashing | 5:d12,d12 | 9:d12",
                "Strength | false | 5 | null | Slashing | 5:d12,d12 | 9:d12",
            )),
            Row("greataxe", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 7:d12,d12 | 11:d12",
                "Strength | true | 5 | null | Slashing | 7:d12,d12 | 11:d12",
                "Strength | false | 5 | null | Slashing | 7:d12,d12 | 11:d12",
            )),
            Row("greataxe", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 4:d12,d12 | 8:d12",
                "Strength | true | 5 | null | Slashing | 4:d12,d12 | 8:d12",
                "Strength | false | 5 | null | Slashing | 4:d12,d12 | 8:d12",
            )),
            Row("greatclub", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
            )),
            Row("greatclub", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | false | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
            )),
            Row("greatclub", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
            )),
            Row("greatclub", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
            )),
            Row("greatsword", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 15:d6,d6,d6,d6 | 12:d6,d6",
                "Strength | true | 5 | null | Slashing | 15:d6,d6,d6,d6 | 12:d6,d6",
                "Strength | false | 5 | null | Slashing | 15:d6,d6,d6,d6 | 12:d6,d6",
            )),
            Row("greatsword", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 12:d6,d6,d6,d6 | 9:d6,d6",
                "Strength | true | 5 | null | Slashing | 12:d6,d6,d6,d6 | 9:d6,d6",
                "Strength | false | 5 | null | Slashing | 12:d6,d6,d6,d6 | 9:d6,d6",
            )),
            Row("greatsword", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 14:d6,d6,d6,d6 | 11:d6,d6",
                "Strength | true | 5 | null | Slashing | 14:d6,d6,d6,d6 | 11:d6,d6",
                "Strength | false | 5 | null | Slashing | 14:d6,d6,d6,d6 | 11:d6,d6",
            )),
            Row("greatsword", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 11:d6,d6,d6,d6 | 8:d6,d6",
                "Strength | true | 5 | null | Slashing | 11:d6,d6,d6,d6 | 8:d6,d6",
                "Strength | false | 5 | null | Slashing | 11:d6,d6,d6,d6 | 8:d6,d6",
            )),
            Row("halberd", str16dex12, listOf(
                "Strength | true | 10 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | true | 10 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | false | 10 | null | Slashing | 6:d10,d10 | 4:d10",
            )),
            Row("halberd", str10dex16, listOf(
                "Strength | true | 10 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | true | 10 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | false | 10 | null | Slashing | 3:d10,d10 | 1:d10",
            )),
            Row("halberd", str14dex15, listOf(
                "Strength | true | 10 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | true | 10 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | false | 10 | null | Slashing | 5:d10,d10 | 3:d10",
            )),
            Row("halberd", str8dex8, listOf(
                "Strength | true | 10 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | true | 10 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | false | 10 | null | Slashing | 2:d10,d10 | 0:d10",
            )),
            Row("hand-crossbow", str16dex12, listOf(
                "Dexterity | true | 120 | 30 | Piercing | 6:d6,d6 | 4:d6",
                "Dexterity | true | 120 | 30 | Piercing | 6:d6,d6 | 4:d6",
                "Dexterity | false | 120 | 30 | Piercing | 6:d6,d6 | 4:d6",
            )),
            Row("hand-crossbow", str10dex16, listOf(
                "Dexterity | true | 120 | 30 | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 120 | 30 | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | false | 120 | 30 | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("hand-crossbow", str14dex15, listOf(
                "Dexterity | true | 120 | 30 | Piercing | 7:d6,d6 | 5:d6",
                "Dexterity | true | 120 | 30 | Piercing | 7:d6,d6 | 5:d6",
                "Dexterity | false | 120 | 30 | Piercing | 7:d6,d6 | 5:d6",
            )),
            Row("hand-crossbow", str8dex8, listOf(
                "Dexterity | true | 120 | 30 | Piercing | 4:d6,d6 | 2:d6",
                "Dexterity | true | 120 | 30 | Piercing | 4:d6,d6 | 2:d6",
                "Dexterity | false | 120 | 30 | Piercing | 4:d6,d6 | 2:d6",
            )),
            Row("handaxe", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Strength | false | 5 | null | Slashing | 8:d6,d6 | 6:d6",
            )),
            Row("handaxe", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 5:d6,d6 | 3:d6",
                "Strength | true | 5 | null | Slashing | 5:d6,d6 | 3:d6",
                "Strength | false | 5 | null | Slashing | 5:d6,d6 | 3:d6",
            )),
            Row("handaxe", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Slashing | 7:d6,d6 | 5:d6",
                "Strength | false | 5 | null | Slashing | 7:d6,d6 | 5:d6",
            )),
            Row("handaxe", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Slashing | 4:d6,d6 | 2:d6",
                "Strength | false | 5 | null | Slashing | 4:d6,d6 | 2:d6",
            )),
            Row("heavy-crossbow", str16dex12, listOf(
                "Dexterity | true | 400 | 100 | Piercing | 4:d10,d10 | 2:d10",
                "Dexterity | true | 400 | 100 | Piercing | 4:d10,d10 | 2:d10",
                "Dexterity | false | 400 | 100 | Piercing | 4:d10,d10 | 2:d10",
            )),
            Row("heavy-crossbow", str10dex16, listOf(
                "Dexterity | true | 400 | 100 | Piercing | 6:d10,d10 | 4:d10",
                "Dexterity | true | 400 | 100 | Piercing | 6:d10,d10 | 4:d10",
                "Dexterity | false | 400 | 100 | Piercing | 6:d10,d10 | 4:d10",
            )),
            Row("heavy-crossbow", str14dex15, listOf(
                "Dexterity | true | 400 | 100 | Piercing | 5:d10,d10 | 3:d10",
                "Dexterity | true | 400 | 100 | Piercing | 5:d10,d10 | 3:d10",
                "Dexterity | false | 400 | 100 | Piercing | 5:d10,d10 | 3:d10",
            )),
            Row("heavy-crossbow", str8dex8, listOf(
                "Dexterity | true | 400 | 100 | Piercing | 2:d10,d10 | 0:d10",
                "Dexterity | true | 400 | 100 | Piercing | 2:d10,d10 | 0:d10",
                "Dexterity | false | 400 | 100 | Piercing | 2:d10,d10 | 0:d10",
            )),
            Row("javelin", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Strength | false | 5 | null | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("javelin", str10dex16, listOf(
                "Strength | true | 5 | null | Piercing | 5:d6,d6 | 3:d6",
                "Strength | true | 5 | null | Piercing | 5:d6,d6 | 3:d6",
                "Strength | false | 5 | null | Piercing | 5:d6,d6 | 3:d6",
            )),
            Row("javelin", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Piercing | 7:d6,d6 | 5:d6",
                "Strength | false | 5 | null | Piercing | 7:d6,d6 | 5:d6",
            )),
            Row("javelin", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Piercing | 4:d6,d6 | 2:d6",
                "Strength | false | 5 | null | Piercing | 4:d6,d6 | 2:d6",
            )),
            Row("lance", str16dex12, listOf(
                "Strength | true | 10 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | true | 10 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | false | 10 | null | Piercing | 6:d10,d10 | 4:d10",
            )),
            Row("lance", str10dex16, listOf(
                "Strength | true | 10 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | true | 10 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | false | 10 | null | Piercing | 3:d10,d10 | 1:d10",
            )),
            Row("lance", str14dex15, listOf(
                "Strength | true | 10 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | true | 10 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | false | 10 | null | Piercing | 5:d10,d10 | 3:d10",
            )),
            Row("lance", str8dex8, listOf(
                "Strength | true | 10 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | true | 10 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | false | 10 | null | Piercing | 2:d10,d10 | 0:d10",
            )),
            Row("light-crossbow", str16dex12, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 14:d8,d8 | 6:d8",
                "Dexterity | true | 320 | 80 | Piercing | 14:d8,d8 | 6:d8",
                "Dexterity | false | 320 | 80 | Piercing | 14:d8,d8 | 6:d8",
            )),
            Row("light-crossbow", str10dex16, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | true | 320 | 80 | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | false | 320 | 80 | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("light-crossbow", str14dex15, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 15:d8,d8 | 7:d8",
                "Dexterity | true | 320 | 80 | Piercing | 15:d8,d8 | 7:d8",
                "Dexterity | false | 320 | 80 | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("light-crossbow", str8dex8, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 12:d8,d8 | 4:d8",
                "Dexterity | true | 320 | 80 | Piercing | 12:d8,d8 | 4:d8",
                "Dexterity | false | 320 | 80 | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("light-hammer", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
                "Strength | true | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
                "Strength | false | 5 | null | Bludgeoning | 8:d4,d4 | 4:d4",
            )),
            Row("light-hammer", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
                "Strength | true | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
                "Strength | false | 5 | null | Bludgeoning | 5:d4,d4 | 1:d4",
            )),
            Row("light-hammer", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
                "Strength | true | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
                "Strength | false | 5 | null | Bludgeoning | 7:d4,d4 | 3:d4",
            )),
            Row("light-hammer", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
                "Strength | true | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
                "Strength | false | 5 | null | Bludgeoning | 4:d4,d4 | 0:d4",
            )),
            Row("longbow", str16dex12, listOf(
                "Dexterity | true | 600 | 150 | Piercing | 14:d8,d8 | 6:d8",
                "Dexterity | true | 600 | 150 | Piercing | 14:d8,d8 | 6:d8",
                "Dexterity | false | 600 | 150 | Piercing | 14:d8,d8 | 6:d8",
            )),
            Row("longbow", str10dex16, listOf(
                "Dexterity | true | 600 | 150 | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | true | 600 | 150 | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | false | 600 | 150 | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("longbow", str14dex15, listOf(
                "Dexterity | true | 600 | 150 | Piercing | 15:d8,d8 | 7:d8",
                "Dexterity | true | 600 | 150 | Piercing | 15:d8,d8 | 7:d8",
                "Dexterity | false | 600 | 150 | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("longbow", str8dex8, listOf(
                "Dexterity | true | 600 | 150 | Piercing | 12:d8,d8 | 4:d8",
                "Dexterity | true | 600 | 150 | Piercing | 12:d8,d8 | 4:d8",
                "Dexterity | false | 600 | 150 | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("longsword", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | false | 5 | null | Slashing | 16:d8,d8 | 8:d8",
            )),
            Row("longsword", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Slashing | 3:d10,d10 | 1:d10",
                "Strength | false | 5 | null | Slashing | 13:d8,d8 | 5:d8",
            )),
            Row("longsword", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Slashing | 5:d10,d10 | 3:d10",
                "Strength | false | 5 | null | Slashing | 15:d8,d8 | 7:d8",
            )),
            Row("longsword", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Slashing | 2:d10,d10 | 0:d10",
                "Strength | false | 5 | null | Slashing | 12:d8,d8 | 4:d8",
            )),
            Row("mace", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Bludgeoning | 8:d6,d6 | 6:d6",
                "Strength | false | 5 | null | Bludgeoning | 8:d6,d6 | 6:d6",
            )),
            Row("mace", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 5:d6,d6 | 3:d6",
                "Strength | true | 5 | null | Bludgeoning | 5:d6,d6 | 3:d6",
                "Strength | false | 5 | null | Bludgeoning | 5:d6,d6 | 3:d6",
            )),
            Row("mace", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Bludgeoning | 7:d6,d6 | 5:d6",
                "Strength | false | 5 | null | Bludgeoning | 7:d6,d6 | 5:d6",
            )),
            Row("mace", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Bludgeoning | 4:d6,d6 | 2:d6",
                "Strength | false | 5 | null | Bludgeoning | 4:d6,d6 | 2:d6",
            )),
            Row("maul", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 15:d6,d6,d6,d6 | 12:d6,d6",
                "Strength | true | 5 | null | Bludgeoning | 15:d6,d6,d6,d6 | 12:d6,d6",
                "Strength | false | 5 | null | Bludgeoning | 15:d6,d6,d6,d6 | 12:d6,d6",
            )),
            Row("maul", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 12:d6,d6,d6,d6 | 9:d6,d6",
                "Strength | true | 5 | null | Bludgeoning | 12:d6,d6,d6,d6 | 9:d6,d6",
                "Strength | false | 5 | null | Bludgeoning | 12:d6,d6,d6,d6 | 9:d6,d6",
            )),
            Row("maul", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 14:d6,d6,d6,d6 | 11:d6,d6",
                "Strength | true | 5 | null | Bludgeoning | 14:d6,d6,d6,d6 | 11:d6,d6",
                "Strength | false | 5 | null | Bludgeoning | 14:d6,d6,d6,d6 | 11:d6,d6",
            )),
            Row("maul", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 11:d6,d6,d6,d6 | 8:d6,d6",
                "Strength | true | 5 | null | Bludgeoning | 11:d6,d6,d6,d6 | 8:d6,d6",
                "Strength | false | 5 | null | Bludgeoning | 11:d6,d6,d6,d6 | 8:d6,d6",
            )),
            Row("morningstar", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("morningstar", str10dex16, listOf(
                "Strength | true | 5 | null | Piercing | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Piercing | 13:d8,d8 | 5:d8",
                "Strength | false | 5 | null | Piercing | 13:d8,d8 | 5:d8",
            )),
            Row("morningstar", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("morningstar", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("musket", str16dex12, listOf(
                "Dexterity | true | 120 | 40 | Piercing | 6:d12,d12 | 10:d12",
                "Dexterity | true | 120 | 40 | Piercing | 6:d12,d12 | 10:d12",
                "Dexterity | false | 120 | 40 | Piercing | 6:d12,d12 | 10:d12",
            )),
            Row("musket", str10dex16, listOf(
                "Dexterity | true | 120 | 40 | Piercing | 8:d12,d12 | 12:d12",
                "Dexterity | true | 120 | 40 | Piercing | 8:d12,d12 | 12:d12",
                "Dexterity | false | 120 | 40 | Piercing | 8:d12,d12 | 12:d12",
            )),
            Row("musket", str14dex15, listOf(
                "Dexterity | true | 120 | 40 | Piercing | 7:d12,d12 | 11:d12",
                "Dexterity | true | 120 | 40 | Piercing | 7:d12,d12 | 11:d12",
                "Dexterity | false | 120 | 40 | Piercing | 7:d12,d12 | 11:d12",
            )),
            Row("musket", str8dex8, listOf(
                "Dexterity | true | 120 | 40 | Piercing | 4:d12,d12 | 8:d12",
                "Dexterity | true | 120 | 40 | Piercing | 4:d12,d12 | 8:d12",
                "Dexterity | false | 120 | 40 | Piercing | 4:d12,d12 | 8:d12",
            )),
            Row("pike", str16dex12, listOf(
                "Strength | true | 10 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | true | 10 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | false | 10 | null | Piercing | 6:d10,d10 | 4:d10",
            )),
            Row("pike", str10dex16, listOf(
                "Strength | true | 10 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | true | 10 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | false | 10 | null | Piercing | 3:d10,d10 | 1:d10",
            )),
            Row("pike", str14dex15, listOf(
                "Strength | true | 10 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | true | 10 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | false | 10 | null | Piercing | 5:d10,d10 | 3:d10",
            )),
            Row("pike", str8dex8, listOf(
                "Strength | true | 10 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | true | 10 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | false | 10 | null | Piercing | 2:d10,d10 | 0:d10",
            )),
            Row("pistol", str16dex12, listOf(
                "Dexterity | true | 90 | 30 | Piercing | 4:d10,d10 | 2:d10",
                "Dexterity | true | 90 | 30 | Piercing | 4:d10,d10 | 2:d10",
                "Dexterity | false | 90 | 30 | Piercing | 4:d10,d10 | 2:d10",
            )),
            Row("pistol", str10dex16, listOf(
                "Dexterity | true | 90 | 30 | Piercing | 6:d10,d10 | 4:d10",
                "Dexterity | true | 90 | 30 | Piercing | 6:d10,d10 | 4:d10",
                "Dexterity | false | 90 | 30 | Piercing | 6:d10,d10 | 4:d10",
            )),
            Row("pistol", str14dex15, listOf(
                "Dexterity | true | 90 | 30 | Piercing | 5:d10,d10 | 3:d10",
                "Dexterity | true | 90 | 30 | Piercing | 5:d10,d10 | 3:d10",
                "Dexterity | false | 90 | 30 | Piercing | 5:d10,d10 | 3:d10",
            )),
            Row("pistol", str8dex8, listOf(
                "Dexterity | true | 90 | 30 | Piercing | 2:d10,d10 | 0:d10",
                "Dexterity | true | 90 | 30 | Piercing | 2:d10,d10 | 0:d10",
                "Dexterity | false | 90 | 30 | Piercing | 2:d10,d10 | 0:d10",
            )),
            Row("quarterstaff", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Bludgeoning | 8:d6,d6 | 6:d6",
            )),
            Row("quarterstaff", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 5:d6,d6 | 3:d6",
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | false | 5 | null | Bludgeoning | 5:d6,d6 | 3:d6",
            )),
            Row("quarterstaff", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Bludgeoning | 7:d6,d6 | 5:d6",
            )),
            Row("quarterstaff", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Bludgeoning | 4:d6,d6 | 2:d6",
            )),
            Row("rapier", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("rapier", str10dex16, listOf(
                "Dexterity | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Dexterity | false | 5 | null | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("rapier", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("rapier", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("scimitar", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Strength | false | 5 | null | Slashing | 8:d6,d6 | 6:d6",
            )),
            Row("scimitar", str10dex16, listOf(
                "Dexterity | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Dexterity | false | 5 | null | Slashing | 8:d6,d6 | 6:d6",
            )),
            Row("scimitar", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Slashing | 7:d6,d6 | 5:d6",
                "Strength | false | 5 | null | Slashing | 7:d6,d6 | 5:d6",
            )),
            Row("scimitar", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Slashing | 4:d6,d6 | 2:d6",
                "Strength | false | 5 | null | Slashing | 4:d6,d6 | 2:d6",
            )),
            Row("shortbow", str16dex12, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 6:d6,d6 | 4:d6",
                "Dexterity | true | 320 | 80 | Piercing | 6:d6,d6 | 4:d6",
                "Dexterity | false | 320 | 80 | Piercing | 6:d6,d6 | 4:d6",
            )),
            Row("shortbow", str10dex16, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 320 | 80 | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | false | 320 | 80 | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("shortbow", str14dex15, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 7:d6,d6 | 5:d6",
                "Dexterity | true | 320 | 80 | Piercing | 7:d6,d6 | 5:d6",
                "Dexterity | false | 320 | 80 | Piercing | 7:d6,d6 | 5:d6",
            )),
            Row("shortbow", str8dex8, listOf(
                "Dexterity | true | 320 | 80 | Piercing | 4:d6,d6 | 2:d6",
                "Dexterity | true | 320 | 80 | Piercing | 4:d6,d6 | 2:d6",
                "Dexterity | false | 320 | 80 | Piercing | 4:d6,d6 | 2:d6",
            )),
            Row("shortsword", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Strength | false | 5 | null | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("shortsword", str10dex16, listOf(
                "Dexterity | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | false | 5 | null | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("shortsword", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Piercing | 7:d6,d6 | 5:d6",
                "Strength | false | 5 | null | Piercing | 7:d6,d6 | 5:d6",
            )),
            Row("shortsword", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Piercing | 4:d6,d6 | 2:d6",
                "Strength | false | 5 | null | Piercing | 4:d6,d6 | 2:d6",
            )),
            Row("sickle", str16dex12, listOf(
                "Strength | true | 5 | null | Slashing | 8:d4,d4 | 4:d4",
                "Strength | true | 5 | null | Slashing | 8:d4,d4 | 4:d4",
                "Strength | false | 5 | null | Slashing | 8:d4,d4 | 4:d4",
            )),
            Row("sickle", str10dex16, listOf(
                "Strength | true | 5 | null | Slashing | 5:d4,d4 | 1:d4",
                "Strength | true | 5 | null | Slashing | 5:d4,d4 | 1:d4",
                "Strength | false | 5 | null | Slashing | 5:d4,d4 | 1:d4",
            )),
            Row("sickle", str14dex15, listOf(
                "Strength | true | 5 | null | Slashing | 7:d4,d4 | 3:d4",
                "Strength | true | 5 | null | Slashing | 7:d4,d4 | 3:d4",
                "Strength | false | 5 | null | Slashing | 7:d4,d4 | 3:d4",
            )),
            Row("sickle", str8dex8, listOf(
                "Strength | true | 5 | null | Slashing | 4:d4,d4 | 0:d4",
                "Strength | true | 5 | null | Slashing | 4:d4,d4 | 0:d4",
                "Strength | false | 5 | null | Slashing | 4:d4,d4 | 0:d4",
            )),
            Row("sling", str16dex12, listOf(
                "Dexterity | true | 120 | 30 | Bludgeoning | 6:d4,d4 | 2:d4",
                "Dexterity | true | 120 | 30 | Bludgeoning | 6:d4,d4 | 2:d4",
                "Dexterity | false | 120 | 30 | Bludgeoning | 6:d4,d4 | 2:d4",
            )),
            Row("sling", str10dex16, listOf(
                "Dexterity | true | 120 | 30 | Bludgeoning | 8:d4,d4 | 4:d4",
                "Dexterity | true | 120 | 30 | Bludgeoning | 8:d4,d4 | 4:d4",
                "Dexterity | false | 120 | 30 | Bludgeoning | 8:d4,d4 | 4:d4",
            )),
            Row("sling", str14dex15, listOf(
                "Dexterity | true | 120 | 30 | Bludgeoning | 7:d4,d4 | 3:d4",
                "Dexterity | true | 120 | 30 | Bludgeoning | 7:d4,d4 | 3:d4",
                "Dexterity | false | 120 | 30 | Bludgeoning | 7:d4,d4 | 3:d4",
            )),
            Row("sling", str8dex8, listOf(
                "Dexterity | true | 120 | 30 | Bludgeoning | 4:d4,d4 | 0:d4",
                "Dexterity | true | 120 | 30 | Bludgeoning | 4:d4,d4 | 0:d4",
                "Dexterity | false | 120 | 30 | Bludgeoning | 4:d4,d4 | 0:d4",
            )),
            Row("spear", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | false | 5 | null | Piercing | 8:d6,d6 | 6:d6",
            )),
            Row("spear", str10dex16, listOf(
                "Strength | true | 5 | null | Piercing | 5:d6,d6 | 3:d6",
                "Strength | true | 5 | null | Piercing | 13:d8,d8 | 5:d8",
                "Strength | false | 5 | null | Piercing | 5:d6,d6 | 3:d6",
            )),
            Row("spear", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 7:d6,d6 | 5:d6",
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | false | 5 | null | Piercing | 7:d6,d6 | 5:d6",
            )),
            Row("spear", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 4:d6,d6 | 2:d6",
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | false | 5 | null | Piercing | 4:d6,d6 | 2:d6",
            )),
            Row("trident", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | false | 5 | null | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("trident", str10dex16, listOf(
                "Strength | true | 5 | null | Piercing | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | false | 5 | null | Piercing | 13:d8,d8 | 5:d8",
            )),
            Row("trident", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | false | 5 | null | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("trident", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | false | 5 | null | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("war-pick", str16dex12, listOf(
                "Strength | true | 5 | null | Piercing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Piercing | 6:d10,d10 | 4:d10",
                "Strength | false | 5 | null | Piercing | 16:d8,d8 | 8:d8",
            )),
            Row("war-pick", str10dex16, listOf(
                "Strength | true | 5 | null | Piercing | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Piercing | 3:d10,d10 | 1:d10",
                "Strength | false | 5 | null | Piercing | 13:d8,d8 | 5:d8",
            )),
            Row("war-pick", str14dex15, listOf(
                "Strength | true | 5 | null | Piercing | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Piercing | 5:d10,d10 | 3:d10",
                "Strength | false | 5 | null | Piercing | 15:d8,d8 | 7:d8",
            )),
            Row("war-pick", str8dex8, listOf(
                "Strength | true | 5 | null | Piercing | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Piercing | 2:d10,d10 | 0:d10",
                "Strength | false | 5 | null | Piercing | 12:d8,d8 | 4:d8",
            )),
            Row("warhammer", str16dex12, listOf(
                "Strength | true | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Bludgeoning | 6:d10,d10 | 4:d10",
                "Strength | false | 5 | null | Bludgeoning | 16:d8,d8 | 8:d8",
            )),
            Row("warhammer", str10dex16, listOf(
                "Strength | true | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
                "Strength | true | 5 | null | Bludgeoning | 3:d10,d10 | 1:d10",
                "Strength | false | 5 | null | Bludgeoning | 13:d8,d8 | 5:d8",
            )),
            Row("warhammer", str14dex15, listOf(
                "Strength | true | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
                "Strength | true | 5 | null | Bludgeoning | 5:d10,d10 | 3:d10",
                "Strength | false | 5 | null | Bludgeoning | 15:d8,d8 | 7:d8",
            )),
            Row("warhammer", str8dex8, listOf(
                "Strength | true | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
                "Strength | true | 5 | null | Bludgeoning | 2:d10,d10 | 0:d10",
                "Strength | false | 5 | null | Bludgeoning | 12:d8,d8 | 4:d8",
            )),
            Row("whip", str16dex12, listOf(
                "Strength | true | 10 | null | Slashing | 8:d4,d4 | 4:d4",
                "Strength | true | 10 | null | Slashing | 8:d4,d4 | 4:d4",
                "Strength | false | 10 | null | Slashing | 8:d4,d4 | 4:d4",
            )),
            Row("whip", str10dex16, listOf(
                "Dexterity | true | 10 | null | Slashing | 8:d4,d4 | 4:d4",
                "Dexterity | true | 10 | null | Slashing | 8:d4,d4 | 4:d4",
                "Dexterity | false | 10 | null | Slashing | 8:d4,d4 | 4:d4",
            )),
            Row("whip", str14dex15, listOf(
                "Strength | true | 10 | null | Slashing | 7:d4,d4 | 3:d4",
                "Strength | true | 10 | null | Slashing | 7:d4,d4 | 3:d4",
                "Strength | false | 10 | null | Slashing | 7:d4,d4 | 3:d4",
            )),
            Row("whip", str8dex8, listOf(
                "Strength | true | 10 | null | Slashing | 4:d4,d4 | 0:d4",
                "Strength | true | 10 | null | Slashing | 4:d4,d4 | 0:d4",
                "Strength | false | 10 | null | Slashing | 4:d4,d4 | 0:d4",
            )),
        )
        val expected = table.map { "${it.weapon} ${it.expected}" }

        // When
        val actual = table.map { row ->
            val weapon = SrdEquipment.weapons.getValue(row.weapon)
            val attacks = listOf(
                weapon.attack(row.abilities, proficient = true, twoHanded = false),
                weapon.attack(row.abilities, proficient = true, twoHanded = true),
                weapon.attack(row.abilities, proficient = false, twoHanded = false),
            )
            "${row.weapon} ${attacks.map { described(it, row.abilities) }}"
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aThrownWeaponIsThrownInOneHandOutToItsLongRange() {
        // Given
        val table = listOf(
            Triple("dagger", str16dex12, "Strength | true | 60 | 20 | Piercing | 8:d4,d4 | 4:d4"),
            Triple("dagger", str10dex16, "Dexterity | true | 60 | 20 | Piercing | 8:d4,d4 | 4:d4"),
            Triple("dagger", str14dex15, "Strength | true | 60 | 20 | Piercing | 7:d4,d4 | 3:d4"),
            Triple("dagger", str8dex8, "Strength | true | 60 | 20 | Piercing | 4:d4,d4 | 0:d4"),
            Triple("dart", str16dex12, "Strength | true | 60 | 20 | Piercing | 8:d4,d4 | 4:d4"),
            Triple("dart", str10dex16, "Dexterity | true | 60 | 20 | Piercing | 8:d4,d4 | 4:d4"),
            Triple("dart", str14dex15, "Strength | true | 60 | 20 | Piercing | 7:d4,d4 | 3:d4"),
            Triple("dart", str8dex8, "Strength | true | 60 | 20 | Piercing | 4:d4,d4 | 0:d4"),
            Triple("handaxe", str16dex12, "Strength | true | 60 | 20 | Slashing | 8:d6,d6 | 6:d6"),
            Triple("handaxe", str10dex16, "Strength | true | 60 | 20 | Slashing | 5:d6,d6 | 3:d6"),
            Triple("handaxe", str14dex15, "Strength | true | 60 | 20 | Slashing | 7:d6,d6 | 5:d6"),
            Triple("handaxe", str8dex8, "Strength | true | 60 | 20 | Slashing | 4:d6,d6 | 2:d6"),
            Triple("javelin", str16dex12, "Strength | true | 120 | 30 | Piercing | 8:d6,d6 | 6:d6"),
            Triple("javelin", str10dex16, "Strength | true | 120 | 30 | Piercing | 5:d6,d6 | 3:d6"),
            Triple("javelin", str14dex15, "Strength | true | 120 | 30 | Piercing | 7:d6,d6 | 5:d6"),
            Triple("javelin", str8dex8, "Strength | true | 120 | 30 | Piercing | 4:d6,d6 | 2:d6"),
            Triple("light-hammer", str16dex12, "Strength | true | 60 | 20 | Bludgeoning | 8:d4,d4 | 4:d4"),
            Triple("light-hammer", str10dex16, "Strength | true | 60 | 20 | Bludgeoning | 5:d4,d4 | 1:d4"),
            Triple("light-hammer", str14dex15, "Strength | true | 60 | 20 | Bludgeoning | 7:d4,d4 | 3:d4"),
            Triple("light-hammer", str8dex8, "Strength | true | 60 | 20 | Bludgeoning | 4:d4,d4 | 0:d4"),
            Triple("spear", str16dex12, "Strength | true | 60 | 20 | Piercing | 8:d6,d6 | 6:d6"),
            Triple("spear", str10dex16, "Strength | true | 60 | 20 | Piercing | 5:d6,d6 | 3:d6"),
            Triple("spear", str14dex15, "Strength | true | 60 | 20 | Piercing | 7:d6,d6 | 5:d6"),
            Triple("spear", str8dex8, "Strength | true | 60 | 20 | Piercing | 4:d6,d6 | 2:d6"),
            Triple("trident", str16dex12, "Strength | true | 60 | 20 | Piercing | 16:d8,d8 | 8:d8"),
            Triple("trident", str10dex16, "Strength | true | 60 | 20 | Piercing | 13:d8,d8 | 5:d8"),
            Triple("trident", str14dex15, "Strength | true | 60 | 20 | Piercing | 15:d8,d8 | 7:d8"),
            Triple("trident", str8dex8, "Strength | true | 60 | 20 | Piercing | 12:d8,d8 | 4:d8"),
        )
        val expected = table.map { (weapon, _, attack) -> "$weapon $attack" }

        // When
        val actual = table.map { (weapon, abilities, _) ->
            val attack = SrdEquipment.weapons.getValue(weapon).thrown(abilities, proficient = true)
            "$weapon ${described(attack, abilities)}"
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aWeaponThrownWithoutProficiencyIsTheSameAttackMadeWithoutIt() {
        // Given: TS thrownActivation over weaponActivation(dagger, scores, proficient = false)
        val table = listOf(
            str16dex12 to "Strength | false | 60 | 20 | Piercing | 8:d4,d4 | 4:d4",
            str10dex16 to "Dexterity | false | 60 | 20 | Piercing | 8:d4,d4 | 4:d4",
        )
        val expected = table.map { (_, attack) -> attack }

        // When
        val actual = table.map { (abilities, _) ->
            described(SrdEquipment.weapons.getValue("dagger").thrown(abilities, proficient = false), abilities)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aWeaponThatIsNotThrownCannotBeThrown() {
        // Given: every SRD weapon without the Thrown property
        val weapons = SrdEquipment.weapons.filterValues { Weapon.Property.Thrown !in it.properties }
        val expected = weapons.keys.associateWith<String, Weapon.Attack?> { null }

        // When
        val actual = weapons.mapValues { (_, weapon) -> weapon.thrown(str16dex12, proficient = true) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aRangeWithNoLongerReachHasNoDisadvantagePastIt() {
        // Given: a shortbow and a dart made up with a normal range as long as their long one
        val bow = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
            setOf(Weapon.Property.Ammunition),
            Weapon.Range(80, 80),
        )
        val dart = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
            setOf(Weapon.Property.Finesse, Weapon.Property.Thrown),
            Weapon.Range(60, 60),
        )
        val expected = listOf(
            "Dexterity | true | 80 | null | Piercing | 8:d6,d6 | 6:d6",
            "Dexterity | true | 60 | null | Piercing | 8:d4,d4 | 4:d4",
        )

        // When
        val actual = listOf(
            described(bow.attack(str10dex16, proficient = true, twoHanded = false), str10dex16),
            described(dart.thrown(str10dex16, proficient = true), str10dex16),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theUnarmedStrikeDealsOnePlusTheStrengthModifier() {
        // Given: by Strength score, with Dexterity 18
        val table = listOf(
            1 to "Strength | true | 5 | null | Bludgeoning | -4: | -4:",
            8 to "Strength | true | 5 | null | Bludgeoning | 0: | 0:",
            9 to "Strength | true | 5 | null | Bludgeoning | 0: | 0:",
            10 to "Strength | true | 5 | null | Bludgeoning | 1: | 1:",
            11 to "Strength | true | 5 | null | Bludgeoning | 1: | 1:",
            16 to "Strength | true | 5 | null | Bludgeoning | 4: | 4:",
            20 to "Strength | true | 5 | null | Bludgeoning | 6: | 6:",
            30 to "Strength | true | 5 | null | Bludgeoning | 11: | 11:",
        )
        val expected = table.map { (_, attack) -> attack }

        // When
        val actual = table.map { (strength, _) ->
            val abilities = abilityScores(strength = strength, dexterity = 18)
            described(Weapon.unarmedStrike(abilities), abilities)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun thePregensAttackAsTheTypeScriptGameDerivesThem() {
        // Given: proficient as the class's training says, in both hands unless a shield is held
        val table = listOf(
            Pregen(
                "fighter weapon:srd52:item/longsword with a shield", SrdEquipment.longsword, How.Swing,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = true,
                "Strength | true | 5 | null | Slashing | 16:d8,d8 | 8:d8",
            ),
            Pregen(
                "fighter weapon:srd52:item/shortbow with a shield", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = true,
                "Dexterity | true | 320 | 80 | Piercing | 6:d6,d6 | 4:d6",
            ),
            Pregen(
                "fighter unarmed-strike with a shield", null, How.Unarmed,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = true,
                "Strength | true | 5 | null | Bludgeoning | 4: | 4:",
            ),
            Pregen(
                "fighter weapon:srd52:item/longsword", SrdEquipment.longsword, How.Swing,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = false,
                "Strength | true | 5 | null | Slashing | 6:d10,d10 | 4:d10",
            ),
            Pregen(
                "fighter weapon:srd52:item/shortbow", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = false,
                "Dexterity | true | 320 | 80 | Piercing | 6:d6,d6 | 4:d6",
            ),
            Pregen(
                "fighter unarmed-strike", null, How.Unarmed,
                abilityScores(strength = 17, dexterity = 13), fighter, shield = false,
                "Strength | true | 5 | null | Bludgeoning | 4: | 4:",
            ),
            Pregen(
                "rogue weapon:srd52:item/shortsword", SrdEquipment.shortsword, How.Swing,
                abilityScores(strength = 8, dexterity = 17), rogue, shield = false,
                "Dexterity | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
            ),
            Pregen(
                "rogue weapon:srd52:item/shortbow", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 8, dexterity = 17), rogue, shield = false,
                "Dexterity | true | 320 | 80 | Piercing | 8:d6,d6 | 6:d6",
            ),
            Pregen(
                "rogue unarmed-strike", null, How.Unarmed,
                abilityScores(strength = 8, dexterity = 17), rogue, shield = false,
                "Strength | true | 5 | null | Bludgeoning | 0: | 0:",
            ),
            Pregen(
                "cleric weapon:srd52:item/mace with a shield", SrdEquipment.mace, How.Swing,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = true,
                "Strength | true | 5 | null | Bludgeoning | 6:d6,d6 | 4:d6",
            ),
            Pregen(
                "cleric weapon:srd52:item/shortbow with a shield", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = true,
                "Dexterity | true | 320 | 80 | Piercing | 5:d6,d6 | 3:d6",
            ),
            Pregen(
                "cleric unarmed-strike with a shield", null, How.Unarmed,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = true,
                "Strength | true | 5 | null | Bludgeoning | 2: | 2:",
            ),
            Pregen(
                "cleric weapon:srd52:item/mace", SrdEquipment.mace, How.Swing,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = false,
                "Strength | true | 5 | null | Bludgeoning | 6:d6,d6 | 4:d6",
            ),
            Pregen(
                "cleric weapon:srd52:item/shortbow", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = false,
                "Dexterity | true | 320 | 80 | Piercing | 5:d6,d6 | 3:d6",
            ),
            Pregen(
                "cleric unarmed-strike", null, How.Unarmed,
                abilityScores(strength = 13, dexterity = 10), cleric, shield = false,
                "Strength | true | 5 | null | Bludgeoning | 2: | 2:",
            ),
            Pregen(
                "wizard weapon:srd52:item/dagger", SrdEquipment.dagger, How.Swing,
                abilityScores(strength = 8, dexterity = 14), wizard, shield = false,
                "Dexterity | true | 5 | null | Piercing | 7:d4,d4 | 3:d4",
            ),
            Pregen(
                "wizard throw:srd52:item/dagger", SrdEquipment.dagger, How.Throw,
                abilityScores(strength = 8, dexterity = 14), wizard, shield = false,
                "Dexterity | true | 60 | 20 | Piercing | 7:d4,d4 | 3:d4",
            ),
            Pregen(
                "wizard weapon:srd52:item/shortbow", SrdEquipment.shortbow, How.Swing,
                abilityScores(strength = 8, dexterity = 14), wizard, shield = false,
                "Dexterity | true | 320 | 80 | Piercing | 7:d6,d6 | 5:d6",
            ),
            Pregen(
                "wizard unarmed-strike", null, How.Unarmed,
                abilityScores(strength = 8, dexterity = 14), wizard, shield = false,
                "Strength | true | 5 | null | Bludgeoning | 0: | 0:",
            ),
        )
        val expected = table.map { "${it.label}: ${it.expected}" }

        // When
        val actual = table.map { row ->
            val attack = when (row.how) {
                How.Swing -> {
                    val weapon = requireNotNull(row.weapon)
                    weapon.attack(row.abilities, row.training.covers(weapon), twoHanded = !row.shield)
                }
                How.Throw -> {
                    val weapon = requireNotNull(row.weapon)
                    weapon.thrown(row.abilities, row.training.covers(weapon))
                }
                How.Unarmed -> Weapon.unarmedStrike(row.abilities)
            }
            "${row.label}: ${described(attack, row.abilities)}"
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aWeaponHasARangeExactlyWhenItIsFiredOrThrown() {
        // Given
        val dice = Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing)
        val range = Weapon.Range(80, 320)
        val refusal = "A weapon has a range exactly when it fires ammunition or is thrown"
        val table = listOf(
            Triple(setOf(Weapon.Property.Ammunition), null, refusal),
            Triple(setOf(Weapon.Property.Thrown), null, refusal),
            Triple(setOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown), null, refusal),
            Triple(emptySet(), range, refusal),
            Triple(setOf(Weapon.Property.Reach, Weapon.Property.Versatile), range, refusal),
        )
        val expected = table.map { (_, _, message) -> message }

        // When
        val actual = table.map { (properties, given, _) ->
            assertFailsWith<IllegalArgumentException> {
                Weapon(Weapon.Category.Simple, dice, properties, given)
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theShortestRangesReachAsTheTypeScriptGameSays() {
        // Given: a made-up bow and thrown knife reaching 5 feet, and 5 out to 20; with Dexterity 16, as fired, then the
        // knife swung and thrown
        fun bow(range: Weapon.Range) = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d6"), DamageType.Piercing),
            setOf(Weapon.Property.Ammunition),
            range,
        )
        fun knife(range: Weapon.Range) = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
            setOf(Weapon.Property.Finesse, Weapon.Property.Thrown),
            range,
        )
        val table = listOf(
            Weapon.Range(5, 5) to listOf(
                "Dexterity | true | 5 | null | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
            ),
            Weapon.Range(5, 20) to listOf(
                "Dexterity | true | 20 | 5 | Piercing | 8:d6,d6 | 6:d6",
                "Dexterity | true | 5 | null | Piercing | 8:d4,d4 | 4:d4",
                "Dexterity | true | 20 | 5 | Piercing | 8:d4,d4 | 4:d4",
            ),
        )
        val expected = table.map { (_, attacks) -> attacks }

        // When
        val actual = table.map { (range, _) ->
            listOf(
                described(bow(range).attack(str10dex16, proficient = true, twoHanded = false), str10dex16),
                described(knife(range).attack(str10dex16, proficient = true, twoHanded = false), str10dex16),
                described(knife(range).thrown(str10dex16, proficient = true), str10dex16),
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aVersatileWeaponInBothHandsRollsEachOfItsDiceOneSizeLarger() {
        // Given: a made-up Versatile weapon with each die, and with 2d6 and 3d10; with Strength 16, in both hands, then
        // in one
        fun versatile(dice: String) = Weapon(
            Weapon.Category.Martial,
            Weapon.BaseDamage.Rolled(DiceExpression.of(dice), DamageType.Slashing),
            setOf(Weapon.Property.Versatile),
            null,
        )
        val table = listOf(
            "1d4" to listOf(
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
                "Strength | true | 5 | null | Slashing | 8:d4,d4 | 4:d4",
            ),
            "1d6" to listOf(
                "Strength | true | 5 | null | Slashing | 16:d8,d8 | 8:d8",
                "Strength | true | 5 | null | Slashing | 8:d6,d6 | 6:d6",
            ),
            "1d8" to listOf(
                "Strength | true | 5 | null | Slashing | 6:d10,d10 | 4:d10",
                "Strength | true | 5 | null | Slashing | 16:d8,d8 | 8:d8",
            ),
            "1d10" to listOf(
                "Strength | true | 5 | null | Slashing | 8:d12,d12 | 12:d12",
                "Strength | true | 5 | null | Slashing | 6:d10,d10 | 4:d10",
            ),
            "1d12" to listOf(
                "Strength | true | 5 | null | Slashing | 8:d12,d12 | 12:d12",
                "Strength | true | 5 | null | Slashing | 8:d12,d12 | 12:d12",
            ),
            "1d20" to listOf(
                "Strength | true | 5 | null | Slashing | 16:d20,d20 | 4:d20",
                "Strength | true | 5 | null | Slashing | 16:d20,d20 | 4:d20",
            ),
            "1d100" to listOf(
                "Strength | true | 5 | null | Slashing | 176:d100,d100 | 84:d100",
                "Strength | true | 5 | null | Slashing | 176:d100,d100 | 84:d100",
            ),
            "2d6" to listOf(
                "Strength | true | 5 | null | Slashing | 23:d8,d8,d8,d8 | 14:d8,d8",
                "Strength | true | 5 | null | Slashing | 15:d6,d6,d6,d6 | 12:d6,d6",
            ),
            "3d10" to listOf(
                "Strength | true | 5 | null | Slashing | 21:d12,d12,d12,d12,d12,d12 | 27:d12,d12,d12",
                "Strength | true | 5 | null | Slashing | 15:d10,d10,d10,d10,d10,d10 | 11:d10,d10,d10",
            ),
        )
        val expected = table.map { (_, attacks) -> attacks }

        // When
        val actual = table.map { (dice, _) ->
            listOf(
                described(versatile(dice).attack(str16dex12, proficient = true, twoHanded = true), str16dex12),
                described(versatile(dice).attack(str16dex12, proficient = true, twoHanded = false), str16dex12),
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aRangeShorterThanFiveFeetOrALongRangeUnderTheNormalCannotBeBuilt() {
        // Given
        val table = listOf(
            (0 to 60) to "A weapon reaches at least 5 feet, not 0",
            (4 to 60) to "A weapon reaches at least 5 feet, not 4",
            (-1 to 60) to "A weapon reaches at least 5 feet, not -1",
            (Int.MIN_VALUE to 60) to "A weapon reaches at least 5 feet, not -2147483648",
            (20 to 19) to "A weapon's long range is at least its normal range, not 19 under 20",
            (20 to 0) to "A weapon's long range is at least its normal range, not 0 under 20",
            (20 to Int.MIN_VALUE) to "A weapon's long range is at least its normal range, not -2147483648 under 20",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (feet, _) ->
            assertFailsWith<IllegalArgumentException> { Weapon.Range(feet.first, feet.second) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun flatDamageBelowOneCannotBeBuilt() {
        // Given
        val table = listOf(
            0 to "Flat damage is at least 1, not 0",
            -1 to "Flat damage is at least 1, not -1",
            Int.MIN_VALUE to "Flat damage is at least 1, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (points, _) ->
            assertFailsWith<IllegalArgumentException> { Weapon.BaseDamage.Flat(points, DamageType.Piercing) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theWeaponKeepsThePropertiesItWasGiven() {
        // Given: a dagger's properties, changed after it is made
        val properties = mutableSetOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown)
        val dagger = Weapon(
            Weapon.Category.Simple,
            Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
            properties,
            Weapon.Range(20, 60),
        )
        properties.clear()
        val expected = "Dexterity | true | 60 | 20 | Piercing | 8:d4,d4 | 4:d4"

        // When
        val actual = described(dagger.thrown(str10dex16, proficient = true), str10dex16)

        // Then
        assertEquals(expected, actual)
    }
}
