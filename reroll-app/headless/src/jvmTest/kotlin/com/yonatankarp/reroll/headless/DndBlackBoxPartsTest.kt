package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The recorded D&D cases' log, small print, party and hero's death, each compared on its own, step by step, up to the
// first step where it differs, which each test pins with what it waits on (the log with the first line that differs). After that step a run plays on dice and
// choices of its own, so what differs later follows from it until shown otherwise. The hero and the companions go by
// the names the recorded run gave them, so every part is compared as it was recorded. What the D&D track owes is
// listed on #237. Each case this game has recorded afresh, the bot cases and the command cases map-move,
// save-load-in-combat, rest-and-sheet and restart, is compared with the earlier game's recording of it, kept under
// testing/blackbox/earlier since #464 (blackbox.md, section 4).
class DndBlackBoxPartsTest {
    private fun <T> pins(part: (Compared) -> T?): Map<String, T?> = comparedCases.associate { it.name to part(it) }

    // - Extend Rage (D30j2's deliberate difference): the barbarian companion keeps up its Rage with its Bonus Action
    //   ("Ivy keeps up Rage."), which the recorded one does not; after it the recorded ranger moves its mark to the
    //   next goblin ("is affected by an effect"), which is owed, where here it casts Hunter's Mark again (bot-0).
    // - Companion tactics (the D&D track's): the recorded bard companion spends a level 1 slot where here it shoots its
    //   Light Crossbow (random-hard-bot-45); the recorded barbarian companion shoots its Heavy Crossbow at a foe in
    //   half cover (AC 17) where here it swings its Battleaxe (AC 15) (map-move, save-load-in-combat,
    //   random-normal-bot-2); the recorded wizard companion casts Ray of Frost where here it shoots its Light Crossbow
    //   (smart-normal-bot-1).
    // - Half-square Sleep (#285): a square is in an area when at least half of it is, so Sleep's sphere is the 2 by 2
    //   round the corner south-east of the square aimed at. The recorded hero's Sleep (companion Bram's in
    //   smart-normal-bot-1) caught a goblin the 3-by-3 sphere reached and this one does not, so that goblin's line
    //   differs (bot-0 at story, normal and hard; bot-1 at normal). Extend Rage and the bot-1 Ray of Frost come later in
    //   those runs, so they are no longer reached.
    // The haunted house's clues found are told, so its cases' logs agree to their last step.
    @Test
    fun `every dnd case shows its recorded log up to the step it waits at`() {
        // Given
        val expected = mapOf<String, Pair<Int, Int>?>(
            "goblin-ambush/smart-story-bot-0" to (5 to 2), // half-square Sleep
            "goblin-ambush/smart-normal-bot-0" to (5 to 2), // half-square Sleep
            "goblin-ambush/smart-hard-bot-0" to (5 to 2), // half-square Sleep
            "goblin-ambush/smart-normal-bot-1" to (4 to 2), // half-square Sleep
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to (8 to 8), // companion tactics
            "goblin-ambush/random-hard-bot-45" to (4 to 0), // companion tactics
            "goblin-ambush/random-normal-bot-21" to null,
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            "goblin-ambush/map-move" to (5 to 14), // companion tactics
            "goblin-ambush/save-load-in-combat" to (5 to 14), // companion tactics
            "goblin-ambush/rest-and-sheet" to null,
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to null,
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

    // - Light and Ready (D32 and D31, the D&D track's): the recorded first turn offers Light and holding an attack, which
    //   do nothing here and are not offered.
    // - A feature's text (D29d's deliberate difference): the recorded small print of a feature is "No roll needed.",
    //   where here its rules text follows (random-normal-bot-2, map-move, save-load-in-combat, with Ready and Shove).
    // - A Goliath's Cloud's Jaunt (the D&D track's, a species trait, D44): offered on the recorded first turn, not played here
    //   (random-normal-bot-2, with Ready).
    // - A healing spell's higher slot (D29d's deliberate difference, a fixed bug): "adds 2d8 damage" recorded, "adds 2d8
    //   healing" here (random-normal-bot-21, with Ready and Bardic Inspiration).
    // - Bardic Inspiration (the D&D track's): not played here, so not offered, and its "No roll needed." not shown with
    //   it (random-normal-bot-21).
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
            "goblin-ambush/random-normal-bot-2" to 5, // Ready, a feature's text, Cloud's Jaunt
            "goblin-ambush/random-hard-bot-45" to 4, // after the log differs
            "goblin-ambush/random-normal-bot-21" to 3, // Ready, a healing spell's higher slot, Bardic Inspiration
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            "goblin-ambush/map-move" to 5, // Ready and Shove, a feature's text
            "goblin-ambush/save-load-in-combat" to 5, // Ready and Shove, a feature's text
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

    // - After the log differs: Hit Points (smart-story-bot-0, smart-normal-bot-0), a companion stable or dying
    //   (random-hard-bot-45), random-normal-bot-2, map-move and save-load-in-combat, and smart-normal-bot-1's party, which agrees through its ranger's free Hunter's Mark. The level 2 wizard's Armor Class once attuned to the Ring of Protection agrees since S10
    //   (smart-hard-bot-0) up to its level 2: the case answers the one spell the recording asked there, where the wizard's
    //   book learns two here, so the case stops at its next command, the book's second spell waited on (#312 W1).
    @Test
    fun `every dnd case shows its recorded party up to the step it waits at`() {
        // Given
        val expected = mapOf(
            "goblin-ambush/smart-story-bot-0" to 6, // after the log differs
            "goblin-ambush/smart-normal-bot-0" to 6, // after the log differs
            "goblin-ambush/smart-hard-bot-0" to 6, // after the log differs
            "goblin-ambush/smart-normal-bot-1" to 6, // after the log differs
            "goblin-ambush/random-story-bot-1" to null,
            "goblin-ambush/random-normal-bot-2" to 14, // after the log differs
            // after the log differs: Bram, knowing Thunderwave, now mocks a goblin in round 1, which then misses Oren
            "goblin-ambush/random-hard-bot-45" to 4,
            "goblin-ambush/random-normal-bot-21" to null,
            "goblin-ambush/answer-forms" to null,
            "goblin-ambush/not-a-choice" to null,
            // after the log differs: Bram, a fire giant's goliath, burns the Goblin Chief with his hit in round 1
            "goblin-ambush/map-move" to 5,
            "goblin-ambush/save-load-in-combat" to 5,
            "goblin-ambush/rest-and-sheet" to null,
            "haunted-house/smart-normal-bot-0" to null,
            "haunted-house/random-story-bot-1" to null,
            "haunted-house/random-hard-bot-2" to null,
            "haunted-house/restart" to null,
        )

        // When
        val actual = pins { it.party }

        // Then
        assertEquals(expected, actual)
    }

    // Every hero dies, or lives, as recorded.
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
            "goblin-ambush/random-normal-bot-21" to null,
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
