package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.start
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the rule system is handed when [encounter] starts where the ford's [story] stands, the player with [luck]. */
private fun handedAtTheStartOf(
    encounter: String,
    story: String,
    luck: Int? = null,
): List<Pair<String, Encounter.Options>> {
    val rules = WatchedRules(d6Rules(luck))
    ford().run(StoryFrame.ApplyEffects(effects(start(encounter))), fordStories().getValue(story), rules, LoadedDice())
    return rules.started.map { (started, options) -> started.id.value to options }
}

/** The encounter handed over once, the rule system told this of what the adventure has planned for its end. */
private fun handed(encounter: String, canFlee: Boolean, standOffWins: Boolean, defeatContinues: Boolean) =
    listOf(encounter to Encounter.Options(canFlee, standOffWins, defeatContinues))

// What the rule system is told when an encounter starts at the ford. The rats have nothing planned, the keeper a
// victory, the wolves a defeat, the ghost a flight and the mob all three. The bank's every choice has a condition,
// and "shut in" is the story that closes them all but the one the player's luck opens; the road ends the story;
// "lost" stands in a cave the ford does not have.
class StartEncounterOptionsTest {
    @Test
    fun `the party can flee an encounter with no flight planned back into a scene that still offers a choice`() {
        // Given
        val expected = mapOf(
            "on the bank" to handed("rats", canFlee = true, standOffWins = true, defeatContinues = false),
            "on the far bank" to handed("rats", canFlee = true, standOffWins = true, defeatContinues = false),
        )

        // When
        val actual = expected.keys.associateWith { story -> handedAtTheStartOf("rats", story) }

        // Then
        assertEquals(expected, actual)
    }

    // Before the story stands anywhere, on the road, which ends the story, and on the bank with every choice closed.
    @Test
    fun `the party cannot flee an encounter with no flight planned where no choice is left to come back to`() {
        // Given
        val expected = mapOf(
            "nowhere" to handed("rats", canFlee = false, standOffWins = false, defeatContinues = false),
            "on the road" to handed("rats", canFlee = false, standOffWins = false, defeatContinues = false),
            "shut in" to handed("rats", canFlee = false, standOffWins = false, defeatContinues = false),
        )

        // When
        val actual = expected.keys.associateWith { story -> handedAtTheStartOf("rats", story) }

        // Then
        assertEquals(expected, actual)
    }

    // Asking the river is open to a player with luck, and to no other.
    @Test
    fun `a choice only the players luck opens is a way back`() {
        // Given
        val expected = mapOf(
            0 to handed("rats", canFlee = false, standOffWins = false, defeatContinues = false),
            1 to handed("rats", canFlee = true, standOffWins = true, defeatContinues = false),
        )

        // When
        val actual = expected.keys.associateWith { luck -> handedAtTheStartOf("rats", "shut in", luck) }

        // Then
        assertEquals(expected, actual)
    }

    // A stand-off is won only where the retreat is the story's own, back into the scene.
    @Test
    fun `a flight the adventure planned can be taken wherever the story stands and wins no stand-off`() {
        // Given
        val planned = handed("ghost", canFlee = true, standOffWins = false, defeatContinues = false)
        val expected = mapOf(
            "nowhere" to planned, "on the bank" to planned, "shut in" to planned, "on the road" to planned,
            "lost" to planned,
        )

        // When
        val actual = expected.keys.associateWith { story -> handedAtTheStartOf("ghost", story) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat is carried on from only where the adventure planned one`() {
        // Given
        val expected = mapOf(
            ("wolves" to "on the bank") to
                handed("wolves", canFlee = true, standOffWins = true, defeatContinues = true),
            ("wolves" to "nowhere") to handed("wolves", canFlee = false, standOffWins = false, defeatContinues = true),
            ("mob" to "shut in") to handed("mob", canFlee = true, standOffWins = false, defeatContinues = true),
            ("keeper" to "on the bank") to
                handed("keeper", canFlee = true, standOffWins = true, defeatContinues = false),
        )

        // When
        val actual = expected.keys.associateWith { (encounter, story) -> handedAtTheStartOf(encounter, story) }

        // Then
        assertEquals(expected, actual)
    }

    // The keeper, whose victory alone is planned, is handed over as the rats are.
    @Test
    fun `a victory the adventure planned changes nothing of what the rule system is told`() {
        // Given
        val expected = mapOf(
            "on the bank" to handed("keeper", canFlee = true, standOffWins = true, defeatContinues = false),
            "nowhere" to handed("keeper", canFlee = false, standOffWins = false, defeatContinues = false),
            "shut in" to handed("keeper", canFlee = false, standOffWins = false, defeatContinues = false),
            "on the road" to handed("keeper", canFlee = false, standOffWins = false, defeatContinues = false),
        )

        // When
        val actual = expected.keys.associateWith { story -> handedAtTheStartOf("keeper", story) }

        // Then
        assertEquals(expected, actual)
    }
}
