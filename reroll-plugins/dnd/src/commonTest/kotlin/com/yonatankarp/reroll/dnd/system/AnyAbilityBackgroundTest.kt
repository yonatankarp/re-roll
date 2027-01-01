package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import kotlin.test.Test
import kotlin.test.assertEquals

// An older book's background, whose increase goes to any ability: +2 to one and +1 to another, or +1 to three, of all six.
class AnyAbilityBackgroundTest {
    /** A background of an older book, its increase going to any ability, with a feat so the sheet recommends it. */
    private val wanderer = Background(srdBackground("wanderer"), Ability.entries.toSet(), setOf(Skill.Survival), SAVAGE_ATTACKER)

    private val rules = DndSystem(aRulebookMakingHeroes(backgrounds = listOf(wanderer)))

    @Test
    fun `it allows thirty ways of +2 and +1 and twenty of +1 to three`() {
        // Given
        val expected = Triple(30, 20, 50)

        // When
        val increases = wanderer.increases()
        val pairs = increases.count { it.values.sorted() == listOf(1, 2) }
        val threes = increases.count { it.values.toList() == listOf(1, 1, 1) }
        val actual = Triple(pairs, threes, increases.toSet().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background of three allows +2 and +1 in its order, the first ability's +2 first, then +1 to all three`() {
        // Given
        val expected = listOf(
            listOf(Strength to 2, Dexterity to 1), listOf(Strength to 2, Constitution to 1),
            listOf(Dexterity to 2, Strength to 1), listOf(Dexterity to 2, Constitution to 1),
            listOf(Constitution to 2, Strength to 1), listOf(Constitution to 2, Dexterity to 1),
            listOf(Strength to 1, Dexterity to 1, Constitution to 1),
        )

        // When
        val actual = SOLDIER.increases().map { it.toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its twenty threes come in the order it lists its abilities, those with its first ability first`() {
        // Given
        val charismaFirst = Background(
            srdBackground("charismatic"), setOf(Charisma) + Ability.entries, setOf(Skill.Survival), SAVAGE_ATTACKER,
        )
        val expected = listOf(
            listOf(Charisma, Strength, Dexterity), listOf(Charisma, Strength, Constitution),
            listOf(Charisma, Strength, Intelligence), listOf(Charisma, Strength, Wisdom),
            listOf(Charisma, Dexterity, Constitution), listOf(Charisma, Dexterity, Intelligence),
            listOf(Charisma, Dexterity, Wisdom), listOf(Charisma, Constitution, Intelligence),
            listOf(Charisma, Constitution, Wisdom), listOf(Charisma, Intelligence, Wisdom),
            listOf(Strength, Dexterity, Constitution), listOf(Strength, Dexterity, Intelligence),
            listOf(Strength, Dexterity, Wisdom), listOf(Strength, Constitution, Intelligence),
            listOf(Strength, Constitution, Wisdom), listOf(Strength, Intelligence, Wisdom),
            listOf(Dexterity, Constitution, Intelligence), listOf(Dexterity, Constitution, Wisdom),
            listOf(Dexterity, Intelligence, Wisdom), listOf(Constitution, Intelligence, Wisdom),
        )

        // When
        val actual = charismaFirst.increases().filter { it.size == 3 }.map { it.keys.toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero of it may raise charisma by 2 and strength by 1`() {
        // Given
        val expected = mapOf(Charisma to 2, Strength to 1)

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), "increase:cha:2,str:1", rules = rules).increase

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard of it starts on +2 intelligence and +1 constitution, the two it needs most`() {
        // Given
        val expected = mapOf(Intelligence to 2, Constitution to 1)

        // When
        val actual = theSheetAfter(readyHero(WIZARD), rules = rules).increase

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a build of it raises the abilities its increase names, none of which a background of three would allow`() {
        // Given
        val expected = listOf(10, 10, 10, 11, 12, 10)

        // When
        val build = buildOf(background = wanderer, increase = mapOf(Wisdom to 2, Intelligence to 1)).built()
        val actual = Ability.entries.map { build.abilities[it].value }

        // Then
        assertEquals(expected, actual)
    }
}
