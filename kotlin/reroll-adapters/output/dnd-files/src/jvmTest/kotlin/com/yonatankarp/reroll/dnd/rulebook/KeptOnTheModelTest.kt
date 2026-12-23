package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// What a species, a feat and a subclass keep to be read reaches the rules' own species, feat and subclass.
class KeptOnTheModelTest {
    @Test
    fun `the gnome the rules build is small and humanoid`() {
        // Given
        val expected = Size.Small to CreatureType.Humanoid

        // When
        val gnome = requireNotNull(goblinAmbushRulebook.species(id("srd52:species/gnome")))
        val actual = gnome.size to gnome.creatureType

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat the rules build keeps its increase and what it requires`() {
        // Given
        val expected = setOf(Ability.Wisdom) to listOf("a:feat/y")

        // When
        val feat = "{ id: 'a:feat/still', name: Still, category: fightingStyle, text: T, abilityIncrease: [wis], " +
            "requires: ['a:feat/y'] }"
        val fighter = requireNotNull(rulebookWith(mapOf("feats/f.yaml" to fileOf(feat))).characterClass(FIGHTER.id))
        val style = fighter.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.FightingStyle>().single()
        val built = style.feats.single { it.id.toString() == "a:feat/still" }
        val actual = built.abilityIncrease to built.requires.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass the rules build keeps that it is printed for the 2014 rules and a shipped one is not`() {
        // Given
        val expected = mapOf("a:subclass/s" to true, "srd52:subclass/path-of-the-berserker" to false)

        // When
        val subclass = "{ id: 'a:subclass/s', name: S, class: 'srd52:class/barbarian', levels: [{ level: 3 }], edition: '2014' }"
        val rulebook = rulebookWith(mapOf("subclasses/s.yaml" to fileOf(subclass)))
        val barbarian = requireNotNull(rulebook.characterClass(CharacterClass.Id(id("srd52:class/barbarian"))))
        val actual = barbarian.subclasses.associate { it.id.toString() to it.edition2014 }.filterKeys { it in expected }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell scroll the rules build keeps its weight and who may attune to it once it holds its spell`() {
        // Given
        val expected = Triple("srd52:spell/magic-missile", 0.5, "by a made-up order")

        // When
        val scroll = "{ id: 'a:item/scroll', name: Scroll, type: magicItem, category: scroll, rarity: common, text: T, " +
            "weightLb: 0.5, attunement: true, attunementBy: by a made-up order, spell: 'srd52:spell/magic-missile' }"
        val item = requireNotNull(rulebookWith(mapOf("equipment/e.yaml" to fileOf(scroll))).item(id("a:item/scroll")))
        val actual = Triple(item.spell?.id?.toString(), item.weight, item.attunementBy)

        // Then
        assertEquals(expected, actual)
    }
}
