package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The ready hero of each of the twelve classes as the old game reviewed it: its species, class, background, and its
// spells and picks, each in the order recommended. Its name and scores are set aside, and so is its skills row, which
// here leaves out the spell ability, the variants and a repeated Expertise the old game listed among them (D29e). The
// wizard's spellbook holds six level 1 spells here, where the old game learned four, so its two more follow, the next the
// newcomer's order recommends (#312 W1).
class ReadyHeroesTest {
    private fun reviewOf(characterClass: String): List<String> =
        played("ready", listOf("ready:srd52:class/$characterClass")).last.creation?.review.orEmpty()
            .filterNot { it.label in SET_ASIDE }.map { "${it.label}=${it.value}" }

    @Test
    fun `each class's ready hero is reviewed with the species, background, spells and picks the old game recommended but for the paladin's crossbow`() {
        // Given
        val expected = OLD_GAME + REGEARED

        // When
        val actual = OLD_GAME.keys.associateWith(::reviewOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready warlock learns Minor Illusion, which plays in a fight, over Mage Hand, which is only told of`() {
        // Given
        val expected = listOf(true, false)

        // When
        val picks = reviewOf("warlock").single { it.startsWith(PICKS) }
        val actual = listOf("Minor Illusion" in picks, "Mage Hand" in picks)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready goliath barbarian's card shows its species' speed of 35 feet among the old game's numbers`() {
        // Given
        val expected = listOf("HP=14", "AC=17", "Speed=35 ft", "Initiative=+1")

        // When
        val actual = played("ready", listOf("ready:srd52:class/barbarian")).last.creation?.hero?.numbers.orEmpty()
            .map { "${it.label}=${it.value}" }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val SET_ASIDE = setOf("Name", "Abilities", "Skills")
        const val PICKS = "Spells & picks="

        /**
         * The ready paladin's review here: its Dexterity is under 13, so it passes over the Heavy crossbow the old game
         * gave it, which it would shoot at Disadvantage, and its mastery follows the light crossbow it takes instead.
         */
        val REGEARED = mapOf(
            "paladin" to listOf(
                "Species=Human", "Class=Paladin", "Background=Soldier", "${PICKS}Battleaxe, Light Crossbow, Cure Wounds, Bless, Alert",
            ),
        )

        /** The old game's review of each class's ready hero, but for the rows set aside. */
        val OLD_GAME = mapOf(
            "barbarian" to listOf("Species=Goliath", "Class=Barbarian", "Background=Soldier", "${PICKS}Battleaxe, Club, Cloud’s Jaunt"),
            "bard" to listOf(
                "Species=Tiefling", "Class=Bard", "Background=Acolyte",
                "${PICKS}Vicious Mockery, Starry Wisp, Cure Wounds, Healing Word, Sleep, Thunderwave, Abyssal",
            ),
            "cleric" to listOf(
                "Species=Elf", "Class=Cleric", "Background=Sage",
                "${PICKS}Sacred Flame, Guidance, Light, Cure Wounds, Healing Word, Guiding Bolt, Bless, Drow",
            ),
            "druid" to listOf(
                "Species=Orc", "Class=Druid", "Background=Sage",
                "${PICKS}Produce Flame, Starry Wisp, Cure Wounds, Healing Word, Thunderwave, Faerie Fire, Shillelagh",
            ),
            "fighter" to listOf("Species=Dwarf", "Class=Fighter", "Background=Soldier", "${PICKS}Defense, Battleaxe, Heavy Crossbow, Blowgun"),
            "monk" to listOf("Species=Dragonborn", "Class=Monk", "Background=Criminal", "${PICKS}Black Dragon Ancestry"),
            "paladin" to listOf(
                "Species=Human", "Class=Paladin", "Background=Soldier", "${PICKS}Battleaxe, Heavy Crossbow, Cure Wounds, Bless, Alert",
            ),
            "ranger" to listOf("Species=Human", "Class=Ranger", "Background=Sage", "${PICKS}Rapier, Heavy Crossbow, Cure Wounds, Entangle, Alert"),
            "rogue" to listOf("Species=Elf", "Class=Rogue", "Background=Criminal", "${PICKS}Rapier, Light Crossbow, Drow"),
            "sorcerer" to listOf(
                "Species=Elf", "Class=Sorcerer", "Background=Acolyte",
                "${PICKS}Fire Bolt, Sorcerous Burst, Ray of Frost, Shocking Grasp, Magic Missile, Shield, Drow",
            ),
            "warlock" to listOf(
                "Species=Tiefling", "Class=Warlock", "Background=Acolyte",
                "${PICKS}Armor of Shadows, Eldritch Blast, Minor Illusion, Hex, Detect Magic, Abyssal",
            ),
            "wizard" to listOf(
                "Species=Human", "Class=Wizard", "Background=Sage",
                "${PICKS}Fire Bolt, Ray of Frost, Shocking Grasp, Magic Missile, Shield, Sleep, Thunderwave, Burning Hands, Chromatic Orb, Alert",
            ),
        )
    }
}
