package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.beat
import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.uncovered
import com.yonatankarp.reroll.story.fixtures.undeclared
import com.yonatankarp.reroll.story.fixtures.unreachable
import com.yonatankarp.reroll.story.fixtures.variant
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.D6Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val FILLER = effects(adjustResource("gold"))

/** An adventure of these parts, yet to be put together: calling it gives what is found against it. */
private fun story(
    startScene: String,
    scenes: List<Scene<Nothing, Nothing, D6Check>>,
    factions: List<Faction<Nothing>> = emptyList(),
    variants: List<Variant<Nothing>> = emptyList(),
    beats: List<Beat<Nothing>> = emptyList(),
    encounters: List<EncounterOutcomes<Nothing, D6Encounter>> = emptyList(),
): () -> List<Finding>? = {
    findings(
        Adventure.of(
            D6, sceneId(startScene), mapOf(resourceId("gold") to 1), scenes, emptyList(), factions, emptyList(),
            variants, beats, encounters,
        ),
    )
}

// The ways into a scene that only reachability reads. Each scene named "by-…" has that one way in and no other.
private val WAYS = listOf(
    "by-choice", "by-first-goto", "by-second-goto", "by-condition", "by-hit", "by-mixed", "by-miss", "by-victory",
    "by-defeat", "by-flee", "by-last-encounter", "by-threshold", "by-last-threshold", "by-option", "by-last-option",
    "by-beat", "by-last-beat",
)

/** everyWayIn of oracle-story6.ts: the adventure with every way in but [without]. */
private fun everyWayIn(without: String?): List<Finding>? {
    fun way(name: String, effects: Effects<Nothing> = effects(goto(name))): Effects<Nothing>? =
        effects.takeIf { name != without }
    fun result(outcome: String, name: String, effects: Effects<Nothing> = effects(goto(name))) =
        outcome to (way(name, effects) ?: FILLER)
    val hall = scene(
        "hall",
        *listOfNotNull(
            way("by-choice")?.let { Choice.Direct<Nothing, Nothing>(null, "Go on", null, it) },
            way("by-first-goto", effects(goto("by-first-goto"), goto("hall")))
                ?.let { Choice.Direct<Nothing, Nothing>(null, "Go on", null, it) },
            way(
                "by-second-goto",
                effects(adjustResource("gold"), goto("hall"), goto("by-second-goto"), adjustResource("gold")),
            )?.let { Choice.Direct<Nothing, Nothing>(null, "Go on", null, it) },
            way("by-condition")?.let { Choice.Direct(null, "Go on", flagIs("never"), it) },
            check(
                result("hit", "by-hit"), result("mixed", "by-mixed"),
                result("miss", "by-miss", effects(adjustResource("gold"), goto("by-miss"))),
            ),
        ).toTypedArray(),
    )
    val others = WAYS.map { if (it == "by-beat") scene(it, choice(goto("deep"))) else scene(it) }
    val everyWay = story(
        "hall",
        listOf(hall) + others + scene("deeper") + scene("deep", choice(goto("deeper"))),
        factions = listOf(
            faction(
                "house",
                clock(
                    "dread",
                    *listOfNotNull(way("by-threshold", effects(goto("hall"), goto("by-threshold")))).toTypedArray(),
                ),
            ),
            faction(
                "sea",
                clock("tide"),
                clock(
                    "dusk",
                    *listOfNotNull(FILLER.takeIf { "by-last-threshold" != without }, way("by-last-threshold"))
                        .toTypedArray(),
                ),
            ),
        ),
        variants = listOf(
            variant("omen", FILLER, FILLER, *listOfNotNull(way("by-option")).toTypedArray()),
            variant("weather", FILLER, FILLER, *listOfNotNull(way("by-last-option")).toTypedArray()),
        ),
        beats = listOfNotNull(
            beat("b1", "by-beat").takeIf { "by-beat" != without },
            beat("b2", "by-last-beat").takeIf { "by-last-beat" != without },
        ),
        encounters = listOf(
            encounter("rats", way("by-victory"), way("by-defeat"), way("by-flee")),
            encounter("ghost"),
            encounter("mob", onDefeat = way("by-last-encounter")),
        ),
    )
    return everyWay()
}

// Each verdict is what validateAdventure reports for the same adventure (oracle-story6.ts, section
// "ReachabilityTest", the row named beside each): `scene "island" is unreachable` is unreachable("island") here,
// and `no reachable ending: …` is NoReachableEnding.
class ReachabilityTest {
    // The first four rows are the cases of tests/loader.test.ts (an unreachable scene, beats as ways to reach a
    // scene, a reachable ending, and its ENDING_SCENES, a start that is the ending).
    @Test
    fun `every scene can be come to and the story can end`() {
        // Given
        val toHall = choice(goto("hall"))
        val toAttic = choice(goto("attic"))
        val toEnd = choice(goto("end"))
        val verdicts = mapOf<String, Pair<List<Finding>?, () -> List<Finding>?>>(
            "start alone" to (null to story("start", listOf(scene("start")))),
            "island" to (listOf(unreachable("island")) to story("start", listOf(scene("start"), scene("island")))),
            "island by beat" to (
                null to
                    story("start", listOf(scene("start"), scene("beat-scene")), beats = listOf(beat("b", "beat-scene")))
                ),
            "loop" to (listOf(NoReachableEnding) to story("start", listOf(scene("start", choice(goto("start")))))),
            "cycle with a way out" to (
                null to story("hall", listOf(scene("hall", toAttic), scene("attic", toHall, toEnd), scene("end")))
                ),
            "cycle without a way out" to (
                listOf(unreachable("end"), NoReachableEnding) to
                    story("hall", listOf(scene("hall", toAttic), scene("attic", toHall), scene("end")))
                ),
            // What leads out of a scene nothing leads to counts for nothing, and neither does being led to by one.
            "island pointing in" to (
                listOf(unreachable("island")) to
                    story("hall", listOf(scene("hall", toEnd), scene("island", toHall, toEnd), scene("end")))
                ),
            "two islands" to (
                listOf(unreachable("zeta"), unreachable("alpha")) to
                    story(
                        "hall",
                        listOf(
                            scene("hall", toEnd), scene("zeta", choice(goto("alpha"))),
                            scene("alpha", choice(goto("zeta"))), scene("end"),
                        ),
                    )
                ),
            "ending by the last choice" to (
                null to
                    story("hall", listOf(scene("hall", toAttic, toHall, toEnd), scene("attic", toHall), scene("end")))
                ),
            "ending by the last choice, without it" to (
                listOf(unreachable("end"), NoReachableEnding) to
                    story("hall", listOf(scene("hall", toAttic, toHall), scene("attic", toHall), scene("end")))
                ),
            "the only ending is an island" to (
                listOf(unreachable("island"), NoReachableEnding) to
                    story("hall", listOf(scene("hall", toHall), scene("island")))
                ),
            // A scene is an ending by having no choices, not by having none on offer or none that leads away.
            "a conditional choice is a choice" to (
                listOf(NoReachableEnding) to
                    story(
                        "hall",
                        listOf(
                            scene("hall", toAttic),
                            scene("attic", choice(goto("hall"), condition = flagIs("never"))),
                        ),
                    )
                ),
            "a choice that goes nowhere is a choice" to (
                listOf(NoReachableEnding) to
                    story("hall", listOf(scene("hall", toAttic), scene("attic", choice(adjustResource("gold")))))
                ),
            "a check with no results is a choice" to (
                (listOf("hit", "mixed", "miss").map { uncovered(it, "attic") } + NoReachableEnding) to
                    story("hall", listOf(scene("hall", toAttic), scene("attic", check())))
                ),
            // The same scene, not one like it: each listing is actual.
            "an unreachable scene listed twice" to (
                listOf(Duplicate.Scene(sceneId("island")), unreachable("island"), unreachable("island")) to
                    scene("island").let { island -> story("hall", listOf(scene("hall"), island, island)) }
                ),
        )
        val expected = verdicts.mapValues { it.value.first }

        // When
        val actual = verdicts.mapValues { (_, row) -> row.second() }

        // Then
        assertEquals(expected, actual)
    }

    // "unknown start" and "unknown start, beat" rows: a start scene the adventure doesn't have leads nowhere, and
    // whatever else the story can turn up in still counts.
    @Test
    fun `a start scene that is unknown leads nowhere`() {
        // Given
        val scenes = listOf(scene("hall", choice(goto("attic"))), scene("attic"))
        val unknownStart = UnknownReference(Reference.Scene(sceneId("nope")), ReferenceOrigin.StartScene)
        val stories = listOf(story("nope", scenes), story("nope", scenes, beats = listOf(beat("b", "attic"))))
        val expected = listOf(
            listOf(unknownStart, unreachable("hall"), unreachable("attic"), NoReachableEnding),
            listOf(unknownStart, unreachable("hall")),
        )

        // When
        val actual = stories.map { it() }

        // Then
        assertEquals(expected, actual)
    }

    // "a scene listed twice …" rows: such an adventure is refused for the duplicate, and what else is found is
    // what TypeScript finds: the scene leads where its last listing does, and ends the story if either listing
    // has no choices.
    @Test
    fun `a scene listed twice leads where its last listing does`() {
        // Given
        val twice = Duplicate.Scene(sceneId("hall"))
        val stories = listOf(
            story(
                "hall",
                listOf(
                    scene("hall", choice(goto("attic"))), scene("hall", choice(goto("end"))), scene("attic"),
                    scene("end"),
                ),
            ),
            story("hall", listOf(scene("hall"), scene("hall", choice(goto("hall"))))),
            story("hall", listOf(scene("hall", choice(goto("hall"))), scene("hall"))),
        )
        val expected = listOf(listOf(twice, unreachable("attic")), listOf(twice), listOf(twice))

        // When
        val actual = stories.map { it() }

        // Then
        assertEquals(expected, actual)
    }

    // "every way in" and "without by-…" rows: a direct choice, a goto that is the first of two, one that is neither
    // first nor last of its effects, a choice whose condition may never hold, each result of a check, each way an
    // encounter can end (no scene starts either encounter), a clock's threshold, a variant's option and a beat,
    // the first and the last of each. With all of them the adventure is built. Without one, its scene is stranded,
    // and with the beat's scene, the two that are reached only through it.
    @Test
    fun `every way into a scene counts`() {
        // Given
        val nothing: String? = null
        val expectedWithoutOne = WAYS.associateWith { listOf(unreachable(it)) } +
            ("by-beat" to listOf(unreachable("by-beat"), unreachable("deeper"), unreachable("deep")))

        // When
        val actualWithEveryWay = everyWayIn(without = nothing)
        val actualWithoutOne = WAYS.associateWith { everyWayIn(without = it) }

        // Then
        assertNull(actualWithEveryWay)
        assertEquals(expectedWithoutOne, actualWithoutOne)
    }

    // "a result the system never declared …" and "without that result" rows: the shed is reached, though the
    // result that leads to it is one the check can never come to.
    @Test
    fun `a result the system never declared still leads somewhere`() {
        // Given
        val declared = arrayOf("hit", "mixed", "miss").map { it to effects(goto("attic")) }.toTypedArray()
        val withIt = hallWith(check(*declared, "nope" to effects(goto("shed")))) + scene("shed")
        val withoutIt = hallWith(check(*declared)) + scene("shed")
        val expected = listOf(listOf(undeclared("nope")), listOf<Finding>(unreachable("shed")))

        // When
        val actual = listOf(withIt, withoutIt).map { findings(adventure(scenes = it)) }

        // Then
        assertEquals(expected, actual)
    }
}
