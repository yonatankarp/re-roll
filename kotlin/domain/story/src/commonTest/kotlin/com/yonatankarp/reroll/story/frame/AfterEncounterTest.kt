package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.testing.d6.GainLuck
import kotlin.test.Test
import kotlin.test.assertEquals

// What the choice that started the encounter still had to do, by the names the oracle gives each.
private val RESTS: Map<String, List<StoryEffect<GainLuck>>> = mapOf(
    "nothing" to emptyList(),
    "one" to listOf(setFlag("after")),
    "two" to listOf(setFlag("after"), setFlag("later")),
    "one twice" to listOf(setFlag("after"), setFlag("after")),
    "goto first" to listOf(goto("camp"), setFlag("after")),
)

/** The wait for one encounter's end, run where a story of the ford stands: the effects that then wait, if any. */
private class Ended(val encounter: String, val rest: String, val story: String, effects: List<StoryEffect<GainLuck>>) {
    val name = "$encounter, $rest @ $story"
    val came = Came(null, emptyList(), if (effects.isEmpty()) emptyList() else listOf(effects))
}

private fun ended(encounter: String, rest: String, story: String, vararg effects: StoryEffect<GainLuck>) =
    Ended(encounter, rest, story, effects.toList())

// "after an encounter" rows of oracle-story8.ts, as it prints them for Kotlin: every encounter of the ford's and one it
// lacks (bandits), with nothing, one effect, two effects, one effect twice and a goto before an effect still to happen,
// from stories whose last encounter was won, lost, fled, fled and then won, or never was.
private val ENDED = listOf(
    // <ended>
    ended("rats", "nothing", "on the far bank"),
    ended("rats", "nothing", "won"),
    ended("rats", "nothing", "beaten"),
    ended("rats", "nothing", "fled", goto("far")),
    ended("rats", "nothing", "fled, then won"),
    ended("rats", "nothing", "fled from nowhere"),
    ended("rats", "nothing", "lost, fled", goto("cave")),
    ended("rats", "nothing", "nowhere"),
    ended("rats", "one", "on the far bank", setFlag("after")),
    ended("rats", "one", "won", setFlag("after")),
    ended("rats", "one", "beaten"),
    ended("rats", "one", "fled", goto("far")),
    ended("rats", "one", "fled, then won", setFlag("after")),
    ended("rats", "one", "fled from nowhere"),
    ended("rats", "one", "lost, fled", goto("cave")),
    ended("rats", "one", "nowhere", setFlag("after")),
    ended("rats", "two", "on the far bank", setFlag("after"), setFlag("later")),
    ended("rats", "two", "won", setFlag("after"), setFlag("later")),
    ended("rats", "two", "beaten"),
    ended("rats", "two", "fled", goto("far")),
    ended("rats", "two", "fled, then won", setFlag("after"), setFlag("later")),
    ended("rats", "two", "fled from nowhere"),
    ended("rats", "two", "lost, fled", goto("cave")),
    ended("rats", "two", "nowhere", setFlag("after"), setFlag("later")),
    ended("rats", "one twice", "on the far bank", setFlag("after"), setFlag("after")),
    ended("rats", "one twice", "won", setFlag("after"), setFlag("after")),
    ended("rats", "one twice", "beaten"),
    ended("rats", "one twice", "fled", goto("far")),
    ended("rats", "one twice", "fled, then won", setFlag("after"), setFlag("after")),
    ended("rats", "one twice", "fled from nowhere"),
    ended("rats", "one twice", "lost, fled", goto("cave")),
    ended("rats", "one twice", "nowhere", setFlag("after"), setFlag("after")),
    ended("rats", "goto first", "on the far bank", setFlag("after"), goto("camp")),
    ended("rats", "goto first", "won", setFlag("after"), goto("camp")),
    ended("rats", "goto first", "beaten"),
    ended("rats", "goto first", "fled", goto("far")),
    ended("rats", "goto first", "fled, then won", setFlag("after"), goto("camp")),
    ended("rats", "goto first", "fled from nowhere"),
    ended("rats", "goto first", "lost, fled", goto("cave")),
    ended("rats", "goto first", "nowhere", setFlag("after"), goto("camp")),
    ended("keeper", "nothing", "on the far bank", setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "nothing", "won", setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "nothing", "beaten"),
    ended("keeper", "nothing", "fled", goto("far")),
    ended("keeper", "nothing", "fled, then won", setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "nothing", "fled from nowhere"),
    ended("keeper", "nothing", "lost, fled", goto("cave")),
    ended("keeper", "nothing", "nowhere", setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended(
        "keeper", "one", "on the far bank", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp"),
    ),
    ended("keeper", "one", "won", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "one", "beaten"),
    ended("keeper", "one", "fled", goto("far")),
    ended("keeper", "one", "fled, then won", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "one", "fled from nowhere"),
    ended("keeper", "one", "lost, fled", goto("cave")),
    ended("keeper", "one", "nowhere", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended(
        "keeper", "two", "on the far bank", setFlag("after"), setFlag("later"), setFlag("won"),
        adjustResource("gold", 1), goto("camp"),
    ),
    ended(
        "keeper", "two", "won", setFlag("after"), setFlag("later"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended("keeper", "two", "beaten"),
    ended("keeper", "two", "fled", goto("far")),
    ended(
        "keeper", "two", "fled, then won", setFlag("after"), setFlag("later"), setFlag("won"),
        adjustResource("gold", 1), goto("camp"),
    ),
    ended("keeper", "two", "fled from nowhere"),
    ended("keeper", "two", "lost, fled", goto("cave")),
    ended(
        "keeper", "two", "nowhere", setFlag("after"), setFlag("later"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended(
        "keeper", "one twice", "on the far bank", setFlag("after"), setFlag("after"), setFlag("won"),
        adjustResource("gold", 1), goto("camp"),
    ),
    ended(
        "keeper", "one twice", "won", setFlag("after"), setFlag("after"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended("keeper", "one twice", "beaten"),
    ended("keeper", "one twice", "fled", goto("far")),
    ended(
        "keeper", "one twice", "fled, then won", setFlag("after"), setFlag("after"), setFlag("won"),
        adjustResource("gold", 1), goto("camp"),
    ),
    ended("keeper", "one twice", "fled from nowhere"),
    ended("keeper", "one twice", "lost, fled", goto("cave")),
    ended(
        "keeper", "one twice", "nowhere", setFlag("after"), setFlag("after"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended(
        "keeper", "goto first", "on the far bank", setFlag("after"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended("keeper", "goto first", "won", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("keeper", "goto first", "beaten"),
    ended("keeper", "goto first", "fled", goto("far")),
    ended(
        "keeper", "goto first", "fled, then won", setFlag("after"), setFlag("won"), adjustResource("gold", 1),
        goto("camp"),
    ),
    ended("keeper", "goto first", "fled from nowhere"),
    ended("keeper", "goto first", "lost, fled", goto("cave")),
    ended("keeper", "goto first", "nowhere", setFlag("after"), setFlag("won"), adjustResource("gold", 1), goto("camp")),
    ended("wolves", "nothing", "on the far bank"),
    ended("wolves", "nothing", "won"),
    ended("wolves", "nothing", "beaten", setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
    ended("wolves", "nothing", "fled", goto("far")),
    ended("wolves", "nothing", "fled, then won"),
    ended("wolves", "nothing", "fled from nowhere"),
    ended("wolves", "nothing", "lost, fled", goto("cave")),
    ended("wolves", "nothing", "nowhere"),
    ended("wolves", "one", "on the far bank", setFlag("after")),
    ended("wolves", "one", "won", setFlag("after")),
    ended("wolves", "one", "beaten", setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
    ended("wolves", "one", "fled", goto("far")),
    ended("wolves", "one", "fled, then won", setFlag("after")),
    ended("wolves", "one", "fled from nowhere"),
    ended("wolves", "one", "lost, fled", goto("cave")),
    ended("wolves", "one", "nowhere", setFlag("after")),
    ended("wolves", "two", "on the far bank", setFlag("after"), setFlag("later")),
    ended("wolves", "two", "won", setFlag("after"), setFlag("later")),
    ended("wolves", "two", "beaten", setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
    ended("wolves", "two", "fled", goto("far")),
    ended("wolves", "two", "fled, then won", setFlag("after"), setFlag("later")),
    ended("wolves", "two", "fled from nowhere"),
    ended("wolves", "two", "lost, fled", goto("cave")),
    ended("wolves", "two", "nowhere", setFlag("after"), setFlag("later")),
    ended("wolves", "one twice", "on the far bank", setFlag("after"), setFlag("after")),
    ended("wolves", "one twice", "won", setFlag("after"), setFlag("after")),
    ended("wolves", "one twice", "beaten", setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
    ended("wolves", "one twice", "fled", goto("far")),
    ended("wolves", "one twice", "fled, then won", setFlag("after"), setFlag("after")),
    ended("wolves", "one twice", "fled from nowhere"),
    ended("wolves", "one twice", "lost, fled", goto("cave")),
    ended("wolves", "one twice", "nowhere", setFlag("after"), setFlag("after")),
    ended("wolves", "goto first", "on the far bank", setFlag("after"), goto("camp")),
    ended("wolves", "goto first", "won", setFlag("after"), goto("camp")),
    ended("wolves", "goto first", "beaten", setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
    ended("wolves", "goto first", "fled", goto("far")),
    ended("wolves", "goto first", "fled, then won", setFlag("after"), goto("camp")),
    ended("wolves", "goto first", "fled from nowhere"),
    ended("wolves", "goto first", "lost, fled", goto("cave")),
    ended("wolves", "goto first", "nowhere", setFlag("after"), goto("camp")),
    ended("ghost", "nothing", "on the far bank"),
    ended("ghost", "nothing", "won"),
    ended("ghost", "nothing", "beaten"),
    ended("ghost", "nothing", "fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "nothing", "fled, then won"),
    ended("ghost", "nothing", "fled from nowhere", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "nothing", "lost, fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "nothing", "nowhere"),
    ended("ghost", "one", "on the far bank", setFlag("after")),
    ended("ghost", "one", "won", setFlag("after")),
    ended("ghost", "one", "beaten"),
    ended("ghost", "one", "fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one", "fled, then won", setFlag("after")),
    ended("ghost", "one", "fled from nowhere", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one", "lost, fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one", "nowhere", setFlag("after")),
    ended("ghost", "two", "on the far bank", setFlag("after"), setFlag("later")),
    ended("ghost", "two", "won", setFlag("after"), setFlag("later")),
    ended("ghost", "two", "beaten"),
    ended("ghost", "two", "fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "two", "fled, then won", setFlag("after"), setFlag("later")),
    ended("ghost", "two", "fled from nowhere", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "two", "lost, fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "two", "nowhere", setFlag("after"), setFlag("later")),
    ended("ghost", "one twice", "on the far bank", setFlag("after"), setFlag("after")),
    ended("ghost", "one twice", "won", setFlag("after"), setFlag("after")),
    ended("ghost", "one twice", "beaten"),
    ended("ghost", "one twice", "fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one twice", "fled, then won", setFlag("after"), setFlag("after")),
    ended("ghost", "one twice", "fled from nowhere", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one twice", "lost, fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "one twice", "nowhere", setFlag("after"), setFlag("after")),
    ended("ghost", "goto first", "on the far bank", setFlag("after"), goto("camp")),
    ended("ghost", "goto first", "won", setFlag("after"), goto("camp")),
    ended("ghost", "goto first", "beaten"),
    ended("ghost", "goto first", "fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "goto first", "fled, then won", setFlag("after"), goto("camp")),
    ended("ghost", "goto first", "fled from nowhere", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "goto first", "lost, fled", setFlag("fled"), setFlag("haunted")),
    ended("ghost", "goto first", "nowhere", setFlag("after"), goto("camp")),
    ended("mob", "nothing", "on the far bank", adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "nothing", "won", adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "nothing", "beaten", setFlag("robbed"), setFlag("shamed"), goto("bank")),
    ended("mob", "nothing", "fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "nothing", "fled, then won", adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "nothing", "fled from nowhere", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "nothing", "lost, fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "nothing", "nowhere", adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "one", "on the far bank", setFlag("after"), adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "one", "won", setFlag("after"), adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "one", "beaten", setFlag("robbed"), setFlag("shamed"), goto("bank")),
    ended("mob", "one", "fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "one", "fled, then won", setFlag("after"), adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "one", "fled from nowhere", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "one", "lost, fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "one", "nowhere", setFlag("after"), adjustResource("gold", 2), setFlag("feared")),
    ended(
        "mob", "two", "on the far bank", setFlag("after"), setFlag("later"), adjustResource("gold", 2),
        setFlag("feared"),
    ),
    ended("mob", "two", "won", setFlag("after"), setFlag("later"), adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "two", "beaten", setFlag("robbed"), setFlag("shamed"), goto("bank")),
    ended("mob", "two", "fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended(
        "mob", "two", "fled, then won", setFlag("after"), setFlag("later"), adjustResource("gold", 2),
        setFlag("feared"),
    ),
    ended("mob", "two", "fled from nowhere", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "two", "lost, fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "two", "nowhere", setFlag("after"), setFlag("later"), adjustResource("gold", 2), setFlag("feared")),
    ended(
        "mob", "one twice", "on the far bank", setFlag("after"), setFlag("after"), adjustResource("gold", 2),
        setFlag("feared"),
    ),
    ended("mob", "one twice", "won", setFlag("after"), setFlag("after"), adjustResource("gold", 2), setFlag("feared")),
    ended("mob", "one twice", "beaten", setFlag("robbed"), setFlag("shamed"), goto("bank")),
    ended("mob", "one twice", "fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended(
        "mob", "one twice", "fled, then won", setFlag("after"), setFlag("after"), adjustResource("gold", 2),
        setFlag("feared"),
    ),
    ended("mob", "one twice", "fled from nowhere", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "one twice", "lost, fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended(
        "mob", "one twice", "nowhere", setFlag("after"), setFlag("after"), adjustResource("gold", 2), setFlag("feared"),
    ),
    ended(
        "mob", "goto first", "on the far bank", setFlag("after"), adjustResource("gold", 2), setFlag("feared"),
        goto("camp"),
    ),
    ended("mob", "goto first", "won", setFlag("after"), adjustResource("gold", 2), setFlag("feared"), goto("camp")),
    ended("mob", "goto first", "beaten", setFlag("robbed"), setFlag("shamed"), goto("bank")),
    ended("mob", "goto first", "fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended(
        "mob", "goto first", "fled, then won", setFlag("after"), adjustResource("gold", 2), setFlag("feared"),
        goto("camp"),
    ),
    ended("mob", "goto first", "fled from nowhere", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "goto first", "lost, fled", setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")),
    ended("mob", "goto first", "nowhere", setFlag("after"), adjustResource("gold", 2), setFlag("feared"), goto("camp")),
    ended("bandits", "nothing", "on the far bank"),
    ended("bandits", "nothing", "won"),
    ended("bandits", "nothing", "beaten"),
    ended("bandits", "nothing", "fled", goto("far")),
    ended("bandits", "nothing", "fled, then won"),
    ended("bandits", "nothing", "fled from nowhere"),
    ended("bandits", "nothing", "lost, fled", goto("cave")),
    ended("bandits", "nothing", "nowhere"),
    ended("bandits", "one", "on the far bank", setFlag("after")),
    ended("bandits", "one", "won", setFlag("after")),
    ended("bandits", "one", "beaten"),
    ended("bandits", "one", "fled", goto("far")),
    ended("bandits", "one", "fled, then won", setFlag("after")),
    ended("bandits", "one", "fled from nowhere"),
    ended("bandits", "one", "lost, fled", goto("cave")),
    ended("bandits", "one", "nowhere", setFlag("after")),
    ended("bandits", "two", "on the far bank", setFlag("after"), setFlag("later")),
    ended("bandits", "two", "won", setFlag("after"), setFlag("later")),
    ended("bandits", "two", "beaten"),
    ended("bandits", "two", "fled", goto("far")),
    ended("bandits", "two", "fled, then won", setFlag("after"), setFlag("later")),
    ended("bandits", "two", "fled from nowhere"),
    ended("bandits", "two", "lost, fled", goto("cave")),
    ended("bandits", "two", "nowhere", setFlag("after"), setFlag("later")),
    ended("bandits", "one twice", "on the far bank", setFlag("after"), setFlag("after")),
    ended("bandits", "one twice", "won", setFlag("after"), setFlag("after")),
    ended("bandits", "one twice", "beaten"),
    ended("bandits", "one twice", "fled", goto("far")),
    ended("bandits", "one twice", "fled, then won", setFlag("after"), setFlag("after")),
    ended("bandits", "one twice", "fled from nowhere"),
    ended("bandits", "one twice", "lost, fled", goto("cave")),
    ended("bandits", "one twice", "nowhere", setFlag("after"), setFlag("after")),
    ended("bandits", "goto first", "on the far bank", setFlag("after"), goto("camp")),
    ended("bandits", "goto first", "won", setFlag("after"), goto("camp")),
    ended("bandits", "goto first", "beaten"),
    ended("bandits", "goto first", "fled", goto("far")),
    ended("bandits", "goto first", "fled, then won", setFlag("after"), goto("camp")),
    ended("bandits", "goto first", "fled from nowhere"),
    ended("bandits", "goto first", "lost, fled", goto("cave")),
    ended("bandits", "goto first", "nowhere", setFlag("after"), goto("camp")),
    // </ended>
)

// Every expected value is what runAfterEncounter in engine/story/runtime.ts gives for the ford of Ford.kt.
class AfterEncounterTest {
    // What the choice planned next assumes a win, so only a win carries on with it, and then the adventure's own
    // victory follows, its goto replacing the choice's. A story in which no encounter has ended reads as a win, as
    // TypeScript's `default:` does. A defeat does what the adventure wrote for it, or nothing. A flight does what
    // the adventure wrote, or else goes back into the scene the story stands in, wherever that is, and does nothing
    // from nowhere. The last encounter to end is the one that counts. An encounter the adventure lacks has nothing
    // planned. TypeScript runs an empty frame where nothing happens; here no frame is asked for.
    @Test
    fun `how the encounter ended decides what the story does next`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = ENDED.associate { it.name to it.came }

        // When
        val actual = ENDED.associate { row ->
            val frame = StoryFrame.AfterEncounter(Encounter.Id(row.encounter), RESTS.getValue(row.rest))
            row.name to came(ford.run(frame, stories.getValue(row.story), d6Rules(), LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // "an encounter is known by its exact id", the `after` rows, in the story that fled: only the mob's own id finds
    // what the adventure wrote for fleeing the mob. Any other spelling is an encounter the adventure lacks, with
    // nothing planned, so the party goes back into the scene it stands in.
    @Test
    fun `what the adventure planned is found by the encounters exact id`() {
        // Given
        val ford = ford()
        val fled = fordStories().getValue("fled")
        val back = listOf(listOf(goto("far")))
        val expected = mapOf(
            "mob" to listOf(listOf(setFlag("ran"), adjustAttitude("keeper", 1), goto("camp"))),
            "MOB" to back,
            "Mob" to back,
            "mob " to back,
            "mo" to back,
            "mob-" to back,
        )

        // When
        val actual = expected.keys.associateWith { encounter ->
            val frame = StoryFrame.AfterEncounter(Encounter.Id(encounter), RESTS.getValue("one"))
            came(ford.run(frame, fled, d6Rules(), LoadedDice())).frames
        }

        // Then
        assertEquals(expected, actual)
    }
}
