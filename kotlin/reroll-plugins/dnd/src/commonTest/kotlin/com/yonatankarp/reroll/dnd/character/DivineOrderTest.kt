package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.THAUMATURGE
import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals

// Divine Order, the Cleric's at level 1: Protector trains it with Martial weapons and Heavy armour, Thaumaturge adds
// its Wisdom modifier to Arcana and Religion checks, and with no answer the cleric is a Protector. The cleric pregen's
// scores and first level, with the answers each test gives Divine Order.

private val longswordId = KnownAction.Id.Wielded(srdItem("longsword"))

/** The cleric pregen's build at level 1, answering [orders] to Divine Order. */
private fun aClericBuildAnswering(vararg orders: Feature.Variant) = buildOf(
    abilityScores(13, 10, 14, 8, 15, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
    listOf(level(CLERIC, skills(Medicine, Persuasion), *orders.map(::variant).toTypedArray(), skills(Perception), feats(ALERT))),
).built()

/** The cleric pregen at level 1, answering [orders] to Divine Order, in [gear]. */
private fun aClericAnswering(vararg orders: Feature.Variant, gear: List<Character.Equipped> = CLERIC_GEAR) =
    Character(aClericBuildAnswering(*orders), gear)

private val inChainMail = listOf(mace, worn(SrdEquipment.chainMail))

class DivineOrderTest {
    @Test
    fun `a thaumaturge is not trained with chain mail`() {
        // Given
        val cleric = aClericAnswering(THAUMATURGE, gear = inChainMail)
        val expected = true

        // When
        val actual = cleric.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a protector is trained with chain mail`() {
        // Given
        val cleric = aClericAnswering(PROTECTOR, gear = inChainMail)
        val expected = false

        // When
        val actual = cleric.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a protector is trained with plate armour`() {
        // Given
        val cleric = aClericAnswering(PROTECTOR, gear = listOf(mace, worn(SrdEquipment.plateArmor)))
        val expected = false

        // When
        val actual = cleric.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric answering nothing to divine order is a protector, trained with chain mail`() {
        // Given
        val cleric = aClericAnswering(gear = inChainMail)
        val expected = false

        // When
        val actual = cleric.untrainedArmor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a protector swings a longsword with its proficiency bonus`() {
        // Given: Strength 13 gives +1, and the proficiency bonus +2
        val cleric = aClericAnswering(PROTECTOR, gear = listOf(longsword))
        val expected = 3

        // When
        val actual = actionOf(cleric, longswordId).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thaumaturge swings a longsword with its strength alone`() {
        // Given
        val cleric = aClericAnswering(THAUMATURGE, gear = listOf(longsword))
        val expected = 1

        // When
        val actual = actionOf(cleric, longswordId).attack.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric answering both orders has the passives of each, protector's first as divine order lists them`() {
        // Given: the human's Heroic Inspiration first, Alert's Initiative last
        val cleric = aClericBuildAnswering(THAUMATURGE, PROTECTOR)
        val expected = listOf(Passive.InspirationAfterRest(Rest.Long)) + PROTECTOR.passives + THAUMATURGE.passives +
            Passive.ProficiencyToInitiative + Passive.InitiativeSwap

        // When
        val actual = cleric.passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thaumaturge has thaumaturge's passives alone`() {
        // Given
        val cleric = aClericBuildAnswering(THAUMATURGE)
        val expected = listOf(Passive.InspirationAfterRest(Rest.Long)) + THAUMATURGE.passives +
            Passive.ProficiencyToInitiative + Passive.InitiativeSwap

        // When
        val actual = cleric.passives

        // Then
        assertEquals(expected, actual)
    }
}
