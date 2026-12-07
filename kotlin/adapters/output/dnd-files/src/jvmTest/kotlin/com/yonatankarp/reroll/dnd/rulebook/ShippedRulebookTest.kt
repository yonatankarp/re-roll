package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.yaml.ACreature
import com.yonatankarp.reroll.dnd.yaml.seen
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the goblin ambush is played on a rulebook holding what the rules are tested with, where both hold it.
class ShippedRulebookTest {
    private val tested = listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD)

    // A pregen's build as the rules read it: its scores, species, background, increase, and each level's class and
    // picks, a variant by its name.
    private fun built(pregen: Pregen): List<Any> = with(pregen.build) {
        listOf(base, species.id, background.id, backgroundIncrease, levels.map { it.characterClass.id to it.answers.map(::seen) })
    }

    @Test
    fun `the goblin ambush and the haunted house each play`() {
        // Given
        val expected = listOf(true, true)

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { assembledShipped(it) is Assembled.Built }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pregens are those the rules are tested with in the content's order each named and equipped as they are`() {
        // Given
        val expected = tested.map { Triple(it.id, it.name, it.equipment) }

        // When
        val actual = goblinAmbushRulebook.pregens.map { Triple(it.id, it.name, it.equipment) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen's build picks what the rules are tested with it picking leaving out spells that do not play yet`() {
        // Given
        val expected = tested.map(::built)

        // When
        val actual = goblinAmbushRulebook.pregens.map(::built)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the items the rules are tested with are named and priced as they are`() {
        // Given
        val expected = SrdItems.catalogue.map { (id, item) -> Triple(id, item.name, item.cost) }

        // When
        val actual = SrdItems.catalogue.keys.map { id -> requireNotNull(goblinAmbushRulebook.item(id)).let { Triple(id, it.name, it.cost) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion of healing heals what the rules are tested with it healing`() {
        // Given
        val expected = SrdItems.potionHealing.doubledAverage(ACreature)

        // When
        val actual = goblinAmbushRulebook.item(SrdItems.potionOfHealing)?.healing?.doubledAverage(ACreature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the armour weapons and shield the pregens start with are what the rules are tested with`() {
        // Given
        val expected = listOf(
            SRD_ARMOUR.mapValues { (_, armor) -> armor.seen() },
            SRD_WEAPONS.mapValues { (_, weapon) -> weapon.seen() },
            SRD_SHIELDS.mapValues { (_, shield) -> shield.bonus },
        )

        // When
        val actual = listOf(
            SRD_ARMOUR.mapValues { (id, _) -> goblinAmbushRulebook.armor(id)?.seen() },
            SRD_WEAPONS.mapValues { (id, _) -> goblinAmbushRulebook.weapon(id)?.seen() },
            SRD_SHIELDS.mapValues { (id, _) -> goblinAmbushRulebook.shield(id)?.bonus },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monsters the encounters field have the stat blocks the rules are tested with`() {
        // Given
        val expected = SRD_MONSTERS.mapValues { (_, monster) -> seen(monster) }

        // When
        val actual = SRD_MONSTERS.mapValues { (id, _) -> goblinAmbushRulebook.monster(id)?.let(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block told whole is not in the rulebook`() {
        // Given
        val expected: Monster? = null

        // When
        val actual = goblinAmbushRulebook.monster(Monster.Id(id("srd52:monster/ghoul")))

        // Then
        assertEquals(expected, actual)
    }
}
