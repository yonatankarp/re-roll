package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d8.ts (deriveStats of a monster actor, spellSaveDc,
// attackBonus, rollAmount). The made-up stat blocks are fed to TypeScript through its content.
class MonsterTest {
    private val fighter = requireNotNull(ContentId.parse("srd52:class/fighter"))
    private val secondWind = ScalingKey.of("secondWind")

    private fun made(
        armorClass: Int,
        hp: Int,
        dexterity: Int,
        proficiency: Int,
        actions: List<Attack> = emptyList(),
        constitution: Int = 10,
    ) = Monster(
        armorClass, hp, abilityScores(dexterity = dexterity, constitution = constitution), proficiency, actions,
    )

    private val extremes = made(
        12, Int.MAX_VALUE, 30, 9,
        listOf(
            Attack(1, listOf(printed(null, 1, DamageType.Bludgeoning))),
            Attack(
                30,
                listOf(printed("2d12", 15, DamageType.Slashing), printed("1d100", null, DamageType.Force)),
            ),
            Attack(-3, listOf(printed("1d6", -1, DamageType.Cold))),
        ),
    )

    private fun numbers(stats: Stats) = listOf(
        "ac ${stats.armorClass}", "maxHp ${stats.maxHp}", "prof ${stats.proficiency}", "dc ${stats.spellSaveDc}",
        "classLevel ${stats.classLevel(fighter)}", "scaling ${stats.scaling(secondWind) ?: "none"}",
    ).joinToString(" ")

    private fun actions(stats: Stats): List<String> = stats.actions.map { action ->
        val rolls = action.attack.damage.joinToString(" ; ") { damage ->
            fun rolled(seed: String, times: Int): String {
                val dice = SeededDice(RngState.fromSeed(seed))
                val total = damage.amount.roll(stats, dice, times)
                return "$total:" + dice.rolls.joinToString(",") { "d${it.below}" }
            }
            "${damage.type} ${rolled("roll-0", 1)} ${rolled("roll-1", 2)}"
        }
        "${action.id}: bonus ${action.attack.bonus} | $rolls"
    }

    @Test
    fun aStatBlocksNumbersAreTheTypeScriptGames() {
        // Given: the Armor Class is the better of the printed one and 10 plus Dexterity; a monster casts with no
        // ability, so its save DC is 8 plus its proficiency bonus, and it has no class levels nor scaling. The
        // proficiency bonus is kept even below 0, and the Hit Points even below the Constitution modifier
        val table = listOf(
            SrdMonsters.goblinWarrior to "ac 15 maxHp 10 prof 2 dc 10 classLevel 0 scaling none",
            SrdMonsters.goblinChief to "ac 15 maxHp 15 prof 2 dc 10 classLevel 0 scaling none",
            SrdMonsters.commoner to "ac 10 maxHp 4 prof 2 dc 10 classLevel 0 scaling none",
            SrdMonsters.apparatusOfTheCrab to "ac 20 maxHp 200 prof 0 dc 8 classLevel 0 scaling none",
            SrdMonsters.avatarOfDeath to "ac 20 maxHp 50 prof 3 dc 11 classLevel 0 scaling none",
            SrdMonsters.giantFly to "ac 11 maxHp 19 prof 2 dc 10 classLevel 0 scaling none",
            made(13, 7, 14, 2) to "ac 13 maxHp 7 prof 2 dc 10 classLevel 0 scaling none",
            made(5, 7, 20, 2) to "ac 15 maxHp 7 prof 2 dc 10 classLevel 0 scaling none",
            made(15, 7, 20, 2) to "ac 15 maxHp 7 prof 2 dc 10 classLevel 0 scaling none",
            made(Int.MIN_VALUE, 1, 1, 0) to "ac 5 maxHp 1 prof 0 dc 8 classLevel 0 scaling none",
            made(12, 1, 10, 9) to "ac 12 maxHp 1 prof 9 dc 17 classLevel 0 scaling none",
            made(12, 7, 10, -1) to "ac 12 maxHp 7 prof -1 dc 7 classLevel 0 scaling none",
            made(12, 1, 10, 2, constitution = 30) to "ac 12 maxHp 1 prof 2 dc 10 classLevel 0 scaling none",
            made(12, 3, 10, 2, constitution = 20) to "ac 12 maxHp 3 prof 2 dc 10 classLevel 0 scaling none",
            extremes to "ac 20 maxHp 2147483647 prof 9 dc 17 classLevel 0 scaling none",
        )
        val expected = table.map { (_, stats) -> stats }

        // When
        val actual = table.map { (monster, _) -> numbers(monster.stats()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun eachPrintedAttackIsKnownByItsPlaceWithItsBonusAndDamage() {
        // Given: each action as "its id: its bonus | each damage's type, rolled once on roll-0 and twice over on
        // roll-1, as the total:the dice drawn", read with the monster's own numbers
        val table = listOf(
            SrdMonsters.goblinWarrior to listOf(
                "Printed(index=0): bonus 4 | Slashing 3:d6 11:d6,d6",
                "Printed(index=1): bonus 4 | Piercing 3:d6 11:d6,d6",
            ),
            SrdMonsters.goblinChief to listOf("Printed(index=0): bonus 4 | Slashing 3:d6 11:d6,d6"),
            SrdMonsters.commoner to listOf("Printed(index=0): bonus 2 | Bludgeoning 1:d4 3:d4,d4"),
            SrdMonsters.apparatusOfTheCrab to listOf(
                "Printed(index=0): bonus 8 | Bludgeoning 5:d6,d6 18:d6,d6,d6,d6",
            ),
            SrdMonsters.avatarOfDeath to listOf(
                "Printed(index=0): bonus 30 | Slashing 8:d8 14:d8,d8 ; Necrotic 5:d8 11:d8,d8",
            ),
            SrdMonsters.giantFly to emptyList(),
            extremes to listOf(
                "Printed(index=0): bonus 1 | Bludgeoning 1: 1:",
                "Printed(index=1): bonus 30 | Slashing 20:d12,d12 51:d12,d12,d12,d12 ; Force 81:d100 155:d100,d100",
                "Printed(index=2): bonus -3 | Cold 0:d6 8:d6,d6",
            ),
        )
        val expected = table.map { (_, actions) -> actions }

        // When
        val actual = table.map { (monster, _) -> actions(monster.stats()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aMonsterWithNoHitPointsCannotBeBuilt() {
        // Given
        val table = listOf(
            0 to "A monster has at least 1 Hit Point, not 0",
            -1 to "A monster has at least 1 Hit Point, not -1",
            Int.MIN_VALUE to "A monster has at least 1 Hit Point, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (hp, _) -> assertFailsWith<IllegalArgumentException> { made(12, hp, 10, 2) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theMonsterKeepsTheActionsItWasGiven() {
        // Given: a commoner's club, and a second attack added to the list after the monster is made
        val actions = mutableListOf(Attack(2, listOf(printed("1d4", null, DamageType.Bludgeoning))))
        val monster = made(10, 4, 10, 2, actions)
        actions += Attack(9, listOf(printed("1d6", null, DamageType.Fire)))
        val expected = listOf<KnownAction.Id>(KnownAction.Id.Printed(0))

        // When
        val actual = monster.stats().actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
