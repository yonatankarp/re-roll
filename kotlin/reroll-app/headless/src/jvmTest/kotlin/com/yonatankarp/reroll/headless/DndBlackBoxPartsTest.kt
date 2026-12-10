package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The recorded D&D cases' log, small print, party and hero's death, each compared on its own, step by step, up to the
// first step where it differs, which each test pins with what it waits on (the log with the first line that differs). After that step a run plays on dice and
// choices of its own, so what differs later follows from it until shown otherwise. The party is titled by its ids here
// (the companions' names wait on the party-names item of the D&D plan, a ready hero's on S8), so each part reads each
// title as the recorded one. What the D&D track owes is listed on #237.
class DndBlackBoxPartsTest {
    private fun <T> pins(part: (Compared) -> T?): Map<String, T?> = comparedCases.associate { it.name to part(it) }

    @Test
    fun `the titles read as recorded are the heros and the companions ids alone`() {
        // Given
        val expected = setOf("player", "companion-1", "companion-2", "companion-3")

        // When
        val actual = comparedCases.flatMap { it.titles }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    // - Favored Enemy (the D&D track's, D30j's known gap): the recorded ranger casts Hunter's Mark with its free use
    //   ("Sera uses favored enemy."), where here it spends a level 1 slot (bot-0) or attacks (smart-normal-bot-1).
    // - The ready hero's species (the D&D track's): recommended a Dragonborn here where the recorded one is a Goliath or
    //   a Tiefling.
    // - Companion tactics (the D&D track's): the recorded bard companion spends a level 1 slot where here it shoots its
    //   Light Crossbow (random-hard-bot-45); the recorded barbarian companion shoots its Heavy Crossbow at the chief in
    //   half cover (AC 17) where here it swings its Battleaxe (AC 15) (map-move, save-load-in-combat).
    // - S10: the short rest the recorded scene offers.
    // The haunted house's clues found are told, so its cases' logs agree to their last step.
    @Test
    fun `every dnd case shows its recorded log up to the step it waits at`() {
        // Given
        val expected = mapOf<String, Pair<Int, Int>?>(
            "goblin-ambush/smart-story-bot-0" to (6 to 10), // Favored Enemy
            "goblin-ambush/smart-normal-bot-0" to (6 to 10), // Favored Enemy
            "goblin-ambush/smart-hard-bot-0" to (6 to 10), // Favored Enemy
            "goblin-ambush/smart-normal-bot-1" to (6 to 0), // Favored Enemy
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to (2 to 0), // the ready hero's species
            "goblin-ambush/random-hard-bot-45" to (4 to 0), // companion tactics
            "goblin-ambush/random-normal-bot-21" to (2 to 0), // the ready hero's species
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            "goblin-ambush/map-move" to (5 to 14), // companion tactics
            "goblin-ambush/save-load-in-combat" to (5 to 14), // companion tactics
            "goblin-ambush/rest-and-sheet" to (2 to 0), // S10
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to (2 to 0), // the ready hero's species
            "haunted-house/restart" to null,
        )

        // When
        val actual = pins { it.log }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the smart bots haunted house shows its recorded log to its ending`() {
        // Given
        val expected = null to EndReason.Ending

        // When
        val actual = comparedCases.single { it.name == "haunted-house/smart-normal-bot-0" }.let { it.log to it.ended }

        // Then
        assertEquals(expected, actual)
    }

    // The rests offered aside (S10):
    // - Light and Ready (D32 and D31, the D&D track's): the recorded first turn offers Light and holding an attack, which
    //   do nothing here and are not offered.
    // - A feature's small print (dnd-view's, U10a): the recorded small print of a feature is "No roll needed.", where
    //   here its rules text follows (random-normal-bot-2, map-move, save-load-in-combat, with Ready and Shove).
    // - The ready bard's spells (the D&D track's, with its species): Vicious Mockery and Starry Wisp recorded, Cure
    //   Wounds and Healing Word here (random-normal-bot-21).
    // - After the log differs (random-hard-bot-45).
    @Test
    fun `every dnd case shows its recorded small print up to the step it waits at`() {
        // Given
        val expected = mapOf(
            "goblin-ambush/smart-story-bot-0" to 3, // Light and Ready
            "goblin-ambush/smart-normal-bot-0" to 3, // Light and Ready
            "goblin-ambush/smart-hard-bot-0" to 3, // Light and Ready
            "goblin-ambush/smart-normal-bot-1" to 4, // Light and Ready
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to 5, // Ready, a feature's small print
            "goblin-ambush/random-hard-bot-45" to 4, // after the log differs
            "goblin-ambush/random-normal-bot-21" to 3, // the ready bard's spells
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            "goblin-ambush/map-move" to 5, // Ready and Shove, a feature's small print
            "goblin-ambush/save-load-in-combat" to 5, // Ready and Shove, a feature's small print
            "goblin-ambush/rest-and-sheet" to null,
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to null,
            "haunted-house/restart" to null,
        )

        // When
        val actual = pins { it.details }

        // Then
        assertEquals(expected, actual)
    }

    // - Unarmored Defense (the D&D track's, owed since D9a): a monk companion's Armor Class is 13 here, 15 recorded.
    // - The ready hero's species, on its sheet.
    // - Favored Enemy: the recorded ranger concentrating on Hunter's Mark (smart-normal-bot-1).
    // - After the log differs: Hit Points (smart-story-bot-0, smart-normal-bot-0), a level 2 wizard's Armor Class
    //   (smart-hard-bot-0), a companion stable or dying (random-hard-bot-45).
    @Test
    fun `every dnd case shows its recorded party up to the step it waits at`() {
        // Given
        val expected = mapOf(
            "goblin-ambush/smart-story-bot-0" to 16, // after the log differs
            "goblin-ambush/smart-normal-bot-0" to 12, // after the log differs
            "goblin-ambush/smart-hard-bot-0" to 17, // after the log differs
            "goblin-ambush/smart-normal-bot-1" to 6, // Favored Enemy
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to 2, // the ready hero's species, Unarmored Defense
            "goblin-ambush/random-hard-bot-45" to 5, // after the log differs
            "goblin-ambush/random-normal-bot-21" to 2, // the ready hero's species
            "goblin-ambush/answer-forms" to 1, // Unarmored Defense
            "goblin-ambush/not-a-choice" to 4, // Unarmored Defense
            "goblin-ambush/map-move" to 1, // Unarmored Defense
            "goblin-ambush/save-load-in-combat" to 1, // Unarmored Defense
            "goblin-ambush/rest-and-sheet" to 1, // Unarmored Defense
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to 2, // the ready hero's species, Unarmored Defense
            "haunted-house/restart" to 1, // Unarmored Defense
        )

        // When
        val actual = pins { it.party }

        // Then
        assertEquals(expected, actual)
    }

    // Only the bard who differs from the recorded one in species and spells dies where the recorded hero did not, after
    // its log and small print differ.
    @Test
    fun `every dnd case shows the heros recorded death up to the step it waits at`() {
        // Given
        val expected = mapOf(
            "goblin-ambush/smart-story-bot-0" to null,
            "goblin-ambush/smart-normal-bot-0" to null,
            "goblin-ambush/smart-hard-bot-0" to null,
            "goblin-ambush/smart-normal-bot-1" to null,
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to null,
            "goblin-ambush/random-hard-bot-45" to null,
            "goblin-ambush/random-normal-bot-21" to 11, // after the log differs
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            "goblin-ambush/map-move" to null,
            "goblin-ambush/save-load-in-combat" to null,
            "goblin-ambush/rest-and-sheet" to null,
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to null,
            "haunted-house/restart" to null,
        )

        // When
        val actual = pins { it.death }

        // Then
        assertEquals(expected, actual)
    }
}
