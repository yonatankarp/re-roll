package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

private fun threshold(value: Int, vararg effects: StoryEffect<Nothing>) = Clock.Threshold(value, effects(*effects))

// The manor. Dread's thresholds are written out of order and two share a value, so sorting
// them, or keeping one for each value, changes what an advance sets off; its last one moves another clock. Dusk's
// one threshold does the same thing twice and then another, so neither reversing nor deduplicating what it sets
// off goes unseen. The letter's first clue is not the hall's, and the hall holds two; the knock's first two clues
// are the cellar's and only its last is the attic's.
internal fun manor(
    secrets: List<Secret> = listOf(
        Secret(
            secretId("letter"),
            listOf(
                clue("attic", "A page under the bed"), clue("hall", "Ash in the grate"),
                clue("hall", "A torn envelope"),
            ),
            truth = "What is so.",
        ),
        Secret(
            secretId("knock"),
            listOf(
                clue("cellar", "Scratches on the door"), clue("cellar", "A draught"), clue("attic", "A loose board"),
            ),
            truth = "What is so.",
        ),
    ),
): Adventure<Nothing, Nothing, D6Check, D6Encounter> = built(
    Adventure.of(
        D6, sceneId("hall"),
        mapOf(resourceId("gold") to 0, resourceId("food") to 2, resourceId("oil") to 3),
        hallWith(),
        listOf(npcAt("hale", 2), npcAt("finch", -1), npcAt("crow", 0)),
        listOf(
            faction(
                "house",
                Clock(
                    clockId("dread"), 5,
                    listOf(
                        threshold(4, setFlag("late")),
                        threshold(2, goto("attic"), setFlag("two")),
                        threshold(2, adjustResource("oil", -1)),
                        threshold(5, advance("tide")),
                    ),
                    label = "A count",
                ),
                Clock(clockId("tide"), 3, listOf(threshold(1, setFlag("wet")), threshold(3, goto("cellar"))), label = "A count"),
            ),
            faction(
                "sea",
                Clock(
                    clockId("dusk"), 1,
                    listOf(threshold(1, setFlag("dim"), setFlag("dim"), adjustResource("food", -1))),
                    label = "A count",
                ),
            ),
        ),
        secrets, emptyList(), emptyList(), emptyList(),
        Party(),
    ),
)

/** The stories the tests of the manor start from, by name. */
internal fun manorStories(): Map<String, StoryState> {
    val fresh = manor().begin()
    val busy = fresh.after(*becomingBusy())
    return mapOf(
        "fresh" to fresh,
        "busy" to busy,
        "ended" to busy.after(StoryEvent.AdventureEnded(EndReason.DeadEnd)),
        "in attic" to fresh.after(entered("attic")),
        "in cellar" to fresh.after(entered("cellar")),
        "dread 4" to fresh.after(clockAdvanced("dread", 4)),
        "dread 5" to fresh.after(clockAdvanced("dread", 5)),
        "tide 1" to fresh.after(clockAdvanced("tide", 1)),
        "tide 2" to fresh.after(clockAdvanced("tide", 2)),
        "dusk 1" to fresh.after(clockAdvanced("dusk", 1)),
    )
}
