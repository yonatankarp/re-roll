package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.story.fixtures.after
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.becomingBusy
import com.yonatankarp.reroll.story.fixtures.busy
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagId
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.manor
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.opening
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.storyOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** Everything a story answers, for names it has heard of and names it has not (storm, stranger, favor). */
private data class Snapshot(
    val scene: String?,
    val visits: Map<String, Int>,
    val flags: Map<String, Boolean>,
    val clocks: Map<String, Int>,
    val attitudes: Map<String, Int>,
    val resources: Map<String, Int>,
    val revealed: Map<String, Boolean>,
    val ended: EndReason?,
)

private fun snapshot(story: StoryState) = Snapshot(
    scene = story.scene?.toString(),
    visits = listOf("hall", "attic", "cellar").associateWith { story.visits(sceneId(it)) },
    flags = listOf("lit", "barred", "seen").associateWith { story.flag(flagId(it)) },
    clocks = listOf("dread", "tide", "dusk", "storm").associateWith { story.clock(clockId(it)) },
    attitudes = listOf("hale", "finch", "crow", "stranger").associateWith { story.attitude(npcId(it)) },
    resources = listOf("gold", "food", "oil", "favor").associateWith { story.resource(resourceId(it)) },
    revealed = listOf("letter", "knock", "well").associateWith { story.revealed(secretId(it)) },
    ended = story.ended,
)

private val UNTOUCHED = Snapshot(
    scene = null,
    visits = mapOf("hall" to 0, "attic" to 0, "cellar" to 0),
    flags = mapOf("lit" to false, "barred" to false, "seen" to false),
    clocks = mapOf("dread" to 0, "tide" to 0, "dusk" to 0, "storm" to 0),
    attitudes = mapOf("hale" to 0, "finch" to 0, "crow" to 0, "stranger" to 0),
    resources = mapOf("gold" to 0, "food" to 0, "oil" to 0, "favor" to 0),
    revealed = mapOf("letter" to false, "knock" to false, "well" to false),
    ended = null,
)

private val OPENING = UNTOUCHED.copy(
    attitudes = mapOf("hale" to 2, "finch" to -1, "crow" to 0, "stranger" to 0),
    resources = mapOf("gold" to 0, "food" to 2, "oil" to 3, "favor" to 0),
)

private val BUSY = Snapshot(
    scene = "hall",
    visits = mapOf("hall" to 2, "attic" to 1, "cellar" to 0),
    flags = mapOf("lit" to true, "barred" to false, "seen" to false),
    clocks = mapOf("dread" to 2, "tide" to 0, "dusk" to 0, "storm" to 0),
    attitudes = mapOf("hale" to 2, "finch" to -1, "crow" to 5, "stranger" to 0),
    resources = mapOf("gold" to 0, "food" to 2, "oil" to 1, "favor" to 0),
    revealed = mapOf("letter" to false, "knock" to true, "well" to false),
    ended = null,
)

private fun ended(reason: EndReason) = StoryEvent.AdventureEnded(reason)

// Every expected value is what TypeScript answers for the same story (oracle-story5.ts): initialStory for the
// opening, applyEvent in engine/run/turn.ts for each event, read the way evaluateLeaf reads (`?? 0`, `?? false`).
class StoryStateTest {
    // "opening" rows.
    @Test
    fun beginsWhereTheAdventureSays() {
        // Given
        val manor = { opening() }
        val bare = { storyOf(emptyList(), emptyMap()) }
        val expected = listOf(OPENING, UNTOUCHED)

        // When
        val actual = listOf(manor(), bare()).map(::snapshot)

        // Then
        assertEquals(expected, actual)
    }

    // "busy" row: eight events, each folded on top of the last.
    @Test
    fun theBusyStoryIsWhatItsEventsMadeIt() {
        // Given
        val opening = opening()
        val expected = BUSY

        // When
        val busy = opening.after(*becomingBusy())
        val actual = snapshot(busy)

        // Then
        assertEquals(expected, actual)
    }

    // "one event on busy" rows: the change TypeScript's fold makes, and no other. It never refuses: a clock set
    // back and a clock, NPC, resource or secret the adventure never declared are written as they come. An ending
    // changes nothing about that ("ended then …" rows; applyEvent has no branch on `ended`): every event folds
    // onto the ended story as it does onto the busy one and leaves the ending be, and a second ending replaces the
    // first. The four rows before the ending are "folding the reveal events" of oracle-story7.ts: a secret revealed
    // is out, one that was out already stays so, and a clue is told to the player without the story keeping
    // anything of it.
    @Test
    fun eachEventChangesItsOwnPartAndNothingElse() {
        // Given
        val busy = busy()
        val over = busy.apply(ended(EndReason.DeadEnd))
        val changes = listOf(
            entered("cellar") to BUSY.copy(scene = "cellar", visits = BUSY.visits + ("cellar" to 1)),
            entered("hall") to BUSY.copy(visits = BUSY.visits + ("hall" to 3)),
            entered("attic") to BUSY.copy(scene = "attic", visits = BUSY.visits + ("attic" to 2)),
            flagSet("barred", true) to BUSY.copy(flags = BUSY.flags + ("barred" to true)),
            flagSet("lit", false) to BUSY.copy(flags = BUSY.flags + ("lit" to false)),
            flagSet("lit", true) to BUSY,
            // Lowering a flag that was never raised leaves the raised one up.
            flagSet("seen", false) to BUSY,
            clockAdvanced("tide", 2) to BUSY.copy(clocks = BUSY.clocks + ("tide" to 2)),
            clockAdvanced("dread", 3) to BUSY.copy(clocks = BUSY.clocks + ("dread" to 3)),
            clockAdvanced("dread", 1) to BUSY.copy(clocks = BUSY.clocks + ("dread" to 1)),
            clockAdvanced("storm", 4) to BUSY.copy(clocks = BUSY.clocks + ("storm" to 4)),
            attitudeAdjusted("finch", 4) to BUSY.copy(attitudes = BUSY.attitudes + ("finch" to 4)),
            attitudeAdjusted("crow", -2) to BUSY.copy(attitudes = BUSY.attitudes + ("crow" to -2)),
            attitudeAdjusted("stranger", -3) to BUSY.copy(attitudes = BUSY.attitudes + ("stranger" to -3)),
            resourceAdjusted("food", 0) to BUSY.copy(resources = BUSY.resources + ("food" to 0)),
            resourceAdjusted("gold", 7) to BUSY.copy(resources = BUSY.resources + ("gold" to 7)),
            resourceAdjusted("favor", 1) to BUSY.copy(resources = BUSY.resources + ("favor" to 1)),
            secretRevealed("letter") to BUSY.copy(revealed = BUSY.revealed + ("letter" to true)),
            secretRevealed("knock") to BUSY,
            secretRevealed("well") to BUSY.copy(revealed = BUSY.revealed + ("well" to true)),
            clueRevealed("letter", "Ash in the grate") to BUSY,
            ended(EndReason.Defeat) to BUSY.copy(ended = EndReason.Defeat),
        )
        val expectedOnBusy = changes.map { it.second }
        val expectedOnOver = changes.map { it.second.copy(ended = it.second.ended ?: EndReason.DeadEnd) }
        val expectedBusyAfterwards = BUSY
        val expectedOverAfterwards = BUSY.copy(ended = EndReason.DeadEnd)

        // When
        val actualOnBusy = changes.map { (event, _) -> snapshot(busy.apply(event)) }
        val actualOnOver = changes.map { (event, _) -> snapshot(over.apply(event)) }
        val actualBusyAfterwards = snapshot(busy)
        val actualOverAfterwards = snapshot(over)

        // Then
        assertEquals(expectedOnBusy, actualOnBusy)
        assertEquals(expectedOnOver, actualOnOver)
        assertEquals(expectedBusyAfterwards, actualBusyAfterwards)
        assertEquals(expectedOverAfterwards, actualOverAfterwards)
    }

    // "letter twice" and "well then letter" rows of oracle-story7.ts, on the busy story, whose knock is out.
    // TypeScript keeps a list, which holds the letter twice; nothing reads it but to ask whether a secret is out,
    // which is all the story answers here.
    @Test
    fun aSecretOnceOutStaysOutWhateverIsRevealedNext() {
        // Given
        val busy = busy()
        val twice = arrayOf(secretRevealed("letter"), secretRevealed("letter"))
        val both = arrayOf(secretRevealed("well"), secretRevealed("letter"))
        val expected = listOf(
            mapOf("letter" to true, "knock" to true, "well" to false),
            mapOf("letter" to true, "knock" to true, "well" to true),
        )

        // When
        val actual = listOf(twice, both).map { snapshot(busy.after(*it)).revealed }

        // Then
        assertEquals(expected, actual)
    }
}
