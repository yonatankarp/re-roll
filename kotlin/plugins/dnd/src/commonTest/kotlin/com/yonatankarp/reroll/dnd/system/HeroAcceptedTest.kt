package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.variant
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Beginning the adventure as the hero on the sheet: the player's character, its gear and tools, at its maximum Hit
// Points.
class HeroAcceptedTest {
    @Test
    fun `a ready fighter begins as the character its sheet shows`() {
        // Given
        val expected = buildOf(
            scoresOf("15/14/13/8/12/10"), SOLDIER, mapOf(Strength to 2, Dexterity to 1),
            listOf(
                level(
                    FIGHTER, skills(Acrobatics), skills(Perception), feats(DEFENSE),
                    weaponMastery("battleaxe"), weaponMastery("heavy-crossbow"), weaponMastery("blowgun"),
                ),
            ),
            species = HALFLING,
        ).built()

        // When
        val actual = theHeroMadeBy(readyHero(FIGHTER)).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready cleric begins with its cantrip, its four spells and the Protector order`() {
        // Given
        val expected = buildOf(
            scoresOf("8/13/14/10/15/12"), SAGE, mapOf(Wisdom to 2, Constitution to 1),
            listOf(
                level(
                    CLERIC, skills(Insight), skills(Medicine), spells(SACRED_FLAME), spells(CURE_WOUNDS),
                    spells(HEALING_WORD), spells(GUIDING_BOLT), spells(BLESS), variant(PROTECTOR),
                ),
            ),
            species = HALFLING,
        ).built()

        // When
        val actual = theHeroMadeBy(readyHero(CLERIC)).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready fighter carries its best weapons, armour and shield, then its background's gaming set`() {
        // Given
        val expected = listOf("battleaxe", "heavy-crossbow", "chain-mail", "shield", "gaming-set").map(::srdItem)

        // When
        val actual = theHeroMadeBy(readyHero(FIGHTER)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready wizard carries a dagger, a light crossbow and its sage's supplies`() {
        // Given
        val expected = listOf("dagger", "light-crossbow", "calligrapher-s-supplies").map(::srdItem)

        // When
        val actual = theHeroMadeBy(readyHero(WIZARD)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready rogue carries its class's thieves' tools once`() {
        // Given
        val expected = listOf("rapier", "light-crossbow", "studded-leather-armor", "thieves-tools").map(::srdItem)

        // When
        val actual = theHeroMadeBy(readyHero(ROGUE)).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready fighter begins at its maximum of 11 hit points`() {
        // Given
        val expected = 11

        // When
        val actual = theHeroMadeBy(readyHero(FIGHTER)).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready wizard begins at its maximum of 8 hit points`() {
        // Given
        val expected = 8

        // When
        val actual = theHeroMadeBy(readyHero(WIZARD)).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero made is the player's character`() {
        // Given
        val expected = ActorId.PLAYER

        // When
        val actual = theHeroMadeBy(readyHero(WIZARD)).actor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero begins with what the player changed on the sheet`() {
        // Given
        val expected = scoresOf("15/8/15/12/13/12")

        // When
        val actual = theHeroMadeBy(readyHero(ROGUE), "scores:str=15,dex=8,con=14,int=10,wis=13,cha=12", "increase:int:2,con:1")
            .build.abilities

        // Then
        assertEquals(expected, actual)
    }
}
