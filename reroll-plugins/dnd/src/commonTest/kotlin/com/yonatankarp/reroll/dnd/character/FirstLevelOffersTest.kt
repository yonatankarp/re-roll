package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_WEAPON
import kotlin.test.Test
import kotlin.test.assertEquals

// What the picks of a first level offer that only a new character is asked: the weapons it may master and the fighting
// styles it may take.
class FirstLevelOffersTest {
    /** A fighting style choice that, unlike the SRD's, lists a feat a background gives. */
    private val stylesWithAlert = CharacterClass.Choice.FightingStyle(listOf(ALERT, DEFENSE, TWO_WEAPON_FIGHTING))

    @Test
    fun `a rogue may master only the weapons it is proficient with, in the content's order`() {
        // Given
        val rogue = buildOf(levels = listOf(level(ROGUE)), background = CRIMINAL).built()
        val expected = listOf(
            "club", "dagger", "dart", "greatclub", "hand-crossbow", "handaxe", "javelin", "light-crossbow",
            "light-hammer", "mace", "quarterstaff", "rapier", "scimitar", "shortbow", "shortsword", "sickle", "sling",
            "spear", "whip",
        ).map { Pick.Mastery(srdItem(it)) }

        // When
        val actual = rogue.offered(CharacterClass.Choice.WeaponMastery(2), ROGUE, Level.of(1), EVERY_SRD_WEAPON)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a criminal is not offered the fighting style its background already gave`() {
        // Given
        val criminal = buildOf(levels = listOf(level(FIGHTER)), background = CRIMINAL).built()
        val expected = listOf(DEFENSE, TWO_WEAPON_FIGHTING).map(Pick::FightingStyle)

        // When
        val actual = criminal.offered(stylesWithAlert, FIGHTER, Level.of(1), EVERY_SRD_WEAPON)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a soldier is offered every fighting style, as its background gave another feat`() {
        // Given
        val soldier = buildOf(levels = listOf(level(FIGHTER)), background = SOLDIER).built()
        val expected = listOf(ALERT, DEFENSE, TWO_WEAPON_FIGHTING).map(Pick::FightingStyle)

        // When
        val actual = soldier.offered(stylesWithAlert, FIGHTER, Level.of(1), EVERY_SRD_WEAPON)

        // Then
        assertEquals(expected, actual)
    }
}
