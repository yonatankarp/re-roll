package com.yonatankarp.reroll.story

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
    val revealed: List<String>,
    val ended: EndReason?,
)

private fun snapshot(story: StoryState) = Snapshot(
    scene = story.scene?.toString(),
    visits = listOf("hall", "attic", "cellar").associateWith { story.visits(sceneId(it)) },
    flags = listOf("lit", "barred", "seen").associateWith { story.flag(flagId(it)) },
    clocks = listOf("dread", "tide", "dusk", "storm").associateWith { story.clock(clockId(it)) },
    attitudes = listOf("hale", "finch", "crow", "stranger").associateWith { story.attitude(npcId(it)) },
    resources = listOf("gold", "food", "oil", "favor").associateWith { story.resource(resourceId(it)) },
    revealed = story.revealed.map { it.toString() },
    ended = story.ended,
)

private val UNTOUCHED = Snapshot(
    scene = null,
    visits = mapOf("hall" to 0, "attic" to 0, "cellar" to 0),
    flags = mapOf("lit" to false, "barred" to false, "seen" to false),
    clocks = mapOf("dread" to 0, "tide" to 0, "dusk" to 0, "storm" to 0),
    attitudes = mapOf("hale" to 0, "finch" to 0, "crow" to 0, "stranger" to 0),
    resources = mapOf("gold" to 0, "food" to 0, "oil" to 0, "favor" to 0),
    revealed = emptyList(),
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
    revealed = listOf("well", "letter", "well"),
    ended = null,
)

private fun ended(reason: EndReason) = StoryEvent.AdventureEnded(reason)

// Every expected value is what TypeScript answers for the same story (oracle-story5.ts): initialStory for the
// opening, applyEvent in engine/run/turn.ts for each event, read the way evaluateLeaf reads (`?? 0`, `?? false`).
class StoryStateTest {
    // "opening" rows. An NPC listed twice starts at its last attitude, as Object.fromEntries leaves it.
    @Test
    fun beginsWhereTheAdventureSays() {
        assertEquals(OPENING, snapshot(opening()))
        assertEquals(UNTOUCHED, snapshot(storyOf(emptyList(), emptyMap())))
        val twice = storyOf(listOf(npcAt("hale", 2), npcAt("finch", -1), npcAt("hale", -3)), emptyMap())
        assertEquals(
            UNTOUCHED.copy(attitudes = mapOf("hale" to -3, "finch" to -1, "crow" to 0, "stranger" to 0)),
            snapshot(twice),
        )
    }

    // "busy" row: ten events, each folded on top of the last.
    @Test
    fun theBusyStoryIsWhatItsEventsMadeIt() {
        assertEquals(BUSY, snapshot(busy()))
    }

    // "one event on busy" rows: the change TypeScript's fold makes, and no other. It never refuses: a clock set
    // back, a clock, NPC or resource the adventure never declared, a second ending and an event after the ending
    // are all written as they come.
    @Test
    fun eachEventChangesItsOwnPartAndNothingElse() {
        val busy = busy()
        val changes = mapOf(
            entered("cellar") to BUSY.copy(scene = "cellar", visits = BUSY.visits + ("cellar" to 1)),
            entered("hall") to BUSY.copy(visits = BUSY.visits + ("hall" to 3)),
            entered("attic") to BUSY.copy(scene = "attic", visits = BUSY.visits + ("attic" to 2)),
            flagSet("barred", true) to BUSY.copy(flags = BUSY.flags + ("barred" to true)),
            flagSet("lit", false) to BUSY.copy(flags = BUSY.flags + ("lit" to false)),
            flagSet("lit", true) to BUSY,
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
            secretRevealed("knock") to BUSY.copy(revealed = listOf("well", "letter", "well", "knock")),
            secretRevealed("well") to BUSY.copy(revealed = listOf("well", "letter", "well", "well")),
            ended(EndReason.DeadEnd) to BUSY.copy(ended = EndReason.DeadEnd),
            ended(EndReason.Ending) to BUSY.copy(ended = EndReason.Ending),
            ended(EndReason.Defeat) to BUSY.copy(ended = EndReason.Defeat),
        )
        assertEquals(changes.values.toList(), changes.keys.map { event -> snapshot(busy.apply(event)) })

        val over = busy.apply(ended(EndReason.DeadEnd))
        assertEquals(BUSY.copy(ended = EndReason.Defeat), snapshot(over.apply(ended(EndReason.Defeat))))
        assertEquals(
            BUSY.copy(ended = EndReason.DeadEnd, clocks = BUSY.clocks + ("tide" to 1)),
            snapshot(over.apply(clockAdvanced("tide", 1))),
        )

        // Each fold gave a new story: the one they all started from is as it was.
        assertEquals(BUSY, snapshot(busy))
    }
}
