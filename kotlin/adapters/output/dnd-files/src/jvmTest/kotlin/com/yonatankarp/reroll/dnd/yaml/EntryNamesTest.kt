package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the content calls an entry is what its file prints under `name`, whatever kind of entry it is; a condition, a
// kind the rules do not play, is called nothing. A pregen alone is played as a hero.
class EntryNamesTest {
    @Test
    fun `an entry of each kind the rules play is called what its file names it`() {
        // Given
        val entries = listOf<DndEntry>(
            shipped<BackgroundEntry>("srd52:background/acolyte"),
            shipped<ClassEntry>("srd52:class/fighter"),
            shipped<EquipmentEntry>("srd52:item/longsword"),
            shipped<FeatEntry>("srd52:feat/alert"),
            shipped<FeatureEntry>("srd52:feature/second-wind"),
            shipped<MonsterEntry>("srd52:monster/goblin-warrior"),
            shipped<PregenEntry>("srd52:pregen/fighter"),
            shipped<SpeciesEntry>("srd52:species/elf"),
            shipped<SpellEntry>("srd52:spell/bless"),
            shipped<SubclassEntry>("srd52:subclass/champion"),
        )
        val expected = listOf(
            "Acolyte", "Fighter", "Longsword", "Alert", "Second Wind", "Goblin Warrior", "Human Fighter", "Elf", "Bless",
            "Champion",
        )

        // When
        val actual = entries.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition is called nothing`() {
        // Given
        val condition: DndEntry = shipped<UnplayedEntry>("srd52:condition/blinded")

        // When
        val actual = condition.name

        // Then
        assertNull(actual)
    }

    @Test
    fun `a pregen is played as the hero its file names`() {
        // Given
        val pregen: DndEntry = shipped<PregenEntry>("srd52:pregen/rogue")
        val expected = "Nell Tanner"

        // When
        val actual = pregen.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that is no pregen is played as no hero`() {
        // Given
        val monster: DndEntry = shipped<MonsterEntry>("srd52:monster/goblin-warrior")

        // When
        val actual = monster.hero

        // Then
        assertNull(actual)
    }
}
