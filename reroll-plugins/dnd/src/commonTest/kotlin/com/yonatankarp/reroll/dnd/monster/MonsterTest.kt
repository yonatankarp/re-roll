package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals

class MonsterTest {
    private fun aStatBlock(
        armorClass: Int = 12,
        hp: Int = 7,
        dexterity: Int = 10,
        constitution: Int = 10,
        proficiency: Int = 2,
    ) = Monster(
        armorClass, hp, abilityScores(dexterity = dexterity, constitution = constitution), proficiency, 1, emptyList(),
        null, initiative = 0, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Humanoid,
    )

    @Test
    fun `the printed armor class stands where it beats ten plus dexterity`() {
        // Given: a goblin warrior, AC 15 against 10 plus a Dexterity modifier of 2
        val expected = 15

        // When
        val actual = SrdMonsters.goblinWarrior.stats().armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ten plus dexterity stands where it beats the printed armor class`() {
        // Given: AC 5 printed, Dexterity 20
        val monster = aStatBlock(armorClass = 5, dexterity = 20)
        val expected = 15

        // When
        val actual = monster.stats().armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hit points are the printed ones whatever the constitution`() {
        // Given: 1 Hit Point printed, Constitution 30
        val monster = aStatBlock(hp = 1, constitution = 30)
        val expected = 1

        // When
        val actual = monster.stats().maxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the proficiency bonus is the printed one even below zero`() {
        // Given
        val monster = aStatBlock(proficiency = -1)
        val expected = -1

        // When
        val actual = monster.stats().proficiency

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each printed attack is known by its place`() {
        // Given: a goblin warrior's Scimitar (Slashing) and Shortbow (Piercing), in the order printed
        val expected = listOf(place(0) to listOf(DamageType.Slashing), place(1) to listOf(DamageType.Piercing))

        // When
        val actual = SrdMonsters.goblinWarrior.stats().actions.map { action ->
            action.id to action.attack.damage.map { it.type }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack keeps its bonus and deals each kind of damage it prints in order`() {
        // Given: Avatar of Death's Reaping Scythe, its damage rolled on the seed roll-0 as the type, the total and the
        // dice drawn
        val expected = 30 to listOf("Slashing 8:d8", "Necrotic 5:d8")

        // When
        val stats = SrdMonsters.avatarOfDeath.stats()
        val scythe = stats.actions.single().attack
        val actual = scythe.bonus to scythe.damage.map { damage ->
            val dice = SeededDice(RngState.fromSeed("roll-0"))
            val total = damage.amount.roll(stats, dice, times = 1)
            "${damage.type} $total:" + dice.rolls.joinToString(",") { "d${it.below}" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster with no actions knows none`() {
        // Given
        val expected = emptyList<KnownAction>()

        // When
        val actual = SrdMonsters.giantFly.stats().actions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monster keeps the actions it was given`() {
        // Given: a commoner's club, and a second attack added to the list after the monster is made
        val actions = mutableListOf(action("Club", 2, 5, printed("1d4", null, DamageType.Bludgeoning)))
        val monster = Monster(
            10, 4, abilityScores(), 2, 1, actions, null, initiative = 0, speed = 30,
            damageResponse = DamageResponse.None, advantageDamage = null,
            bonusTactics = emptySet(),
            creatureType = CreatureType.Humanoid,
        )
        actions += action("Fire", 9, 5, printed("1d6", null, DamageType.Fire))
        val expected = listOf(place(0))

        // When
        val actual = monster.stats().actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
