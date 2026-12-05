package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val FILLER = effects(adjustResource("gold"))

private fun story(
    startScene: String,
    scenes: List<Scene>,
    factions: List<Faction> = emptyList(),
    variants: List<Variant> = emptyList(),
    beats: List<Beat> = emptyList(),
    encounters: List<EncounterOutcomes> = emptyList(),
) = findings(
    Adventure.of(
        D6, sceneId(startScene), mapOf(resourceId("gold") to 1), scenes, emptyList(), factions, emptyList(), variants,
        beats, encounters,
    ),
)

// The ways into a scene that only reachability reads. Each scene named "by-…" has that one way in and no other.
private val WAYS = listOf(
    "by-choice", "by-first-goto", "by-second-goto", "by-condition", "by-hit", "by-mixed", "by-miss", "by-victory",
    "by-defeat", "by-flee", "by-last-encounter", "by-threshold", "by-last-threshold", "by-option", "by-last-option",
    "by-beat", "by-last-beat",
)

/** everyWayIn of oracle-story6.ts: the adventure with every way in but [without]. */
private fun everyWayIn(without: String?): List<Finding>? {
    fun way(name: String, effects: Effects = effects(goto(name))): Effects? = effects.takeIf { name != without }
    fun result(outcome: String, name: String, effects: Effects = effects(goto(name))) =
        outcome to (way(name, effects) ?: FILLER)
    val hall = scene(
        "hall",
        *listOfNotNull(
            way("by-choice")?.let { Choice.Direct(null, null, it) },
            way("by-first-goto", effects(goto("by-first-goto"), goto("hall")))?.let { Choice.Direct(null, null, it) },
            way(
                "by-second-goto",
                effects(adjustResource("gold"), goto("hall"), goto("by-second-goto"), adjustResource("gold")),
            )?.let { Choice.Direct(null, null, it) },
            way("by-condition")?.let { Choice.Direct(null, flagIs("never"), it) },
            check(
                result("hit", "by-hit"), result("mixed", "by-mixed"),
                result("miss", "by-miss", effects(adjustResource("gold"), goto("by-miss"))),
            ),
        ).toTypedArray(),
    )
    val others = WAYS.map { if (it == "by-beat") scene(it, choice(goto("deep"))) else scene(it) }
    return story(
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
}

// Each verdict is what validateAdventure reports for the same adventure (oracle-story6.ts, section
// "ReachabilityTest", the row named beside each): `scene "island" is unreachable` is unreachable("island") here,
// and `no reachable ending: …` is NoReachableEnding.
class ReachabilityTest {
    // The first four rows are the cases of tests/loader.test.ts (an unreachable scene, beats as ways to reach a
    // scene, a reachable ending, and its ENDING_SCENES, a start that is the ending).
    @Test
    fun everySceneCanBeComeToAndTheStoryCanEnd() {
        val toHall = choice(goto("hall"))
        val toAttic = choice(goto("attic"))
        val toEnd = choice(goto("end"))
        val verdicts = mapOf<String, Pair<List<Finding>?, List<Finding>?>>(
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
            // The same scene, not one like it: each listing is found.
            "an unreachable scene listed twice" to (
                listOf(Duplicate.Scene(sceneId("island")), unreachable("island"), unreachable("island")) to
                    scene("island").let { island -> story("hall", listOf(scene("hall"), island, island)) }
                ),
        )
        assertEquals(verdicts.mapValues { it.value.first }, verdicts.mapValues { it.value.second })
    }

    // "unknown start" and "unknown start, beat" rows: a start scene the adventure doesn't have leads nowhere, and
    // whatever else the story can turn up in still counts.
    @Test
    fun aStartSceneThatIsUnknownLeadsNowhere() {
        val scenes = listOf(scene("hall", choice(goto("attic"))), scene("attic"))
        val unknownStart = UnknownReference(Reference.Scene(sceneId("nope")), ReferenceOrigin.StartScene)
        assertEquals(
            listOf(unknownStart, unreachable("hall"), unreachable("attic"), NoReachableEnding),
            story("nope", scenes),
        )
        assertEquals(
            listOf(unknownStart, unreachable("hall")),
            story("nope", scenes, beats = listOf(beat("b", "attic"))),
        )
    }

    // "a scene listed twice …" rows: such an adventure is refused for the duplicate, and what else is found is
    // what TypeScript finds: the scene leads where its last listing does, and ends the story if either listing
    // has no choices.
    @Test
    fun aSceneListedTwiceLeadsWhereItsLastListingDoes() {
        val twice = Duplicate.Scene(sceneId("hall"))
        assertEquals(
            listOf(twice, unreachable("attic")),
            story(
                "hall",
                listOf(
                    scene("hall", choice(goto("attic"))), scene("hall", choice(goto("end"))), scene("attic"),
                    scene("end"),
                ),
            ),
        )
        assertEquals(listOf<Finding>(twice), story("hall", listOf(scene("hall"), scene("hall", choice(goto("hall"))))))
        assertEquals(listOf<Finding>(twice), story("hall", listOf(scene("hall", choice(goto("hall"))), scene("hall"))))
    }

    // "every way in" and "without by-…" rows: a direct choice, a goto that is the first of two, one that is neither
    // first nor last of its effects, a choice whose condition may never hold, each result of a check, each way an
    // encounter can end (no scene starts either encounter), a clock's threshold, a variant's option and a beat,
    // the first and the last of each. With all of them the adventure is built. Without one, its scene is stranded,
    // and with the beat's scene, the two that are reached only through it.
    @Test
    fun everyWayIntoASceneCounts() {
        assertNull(everyWayIn(without = null))
        assertEquals(
            WAYS.associateWith { listOf(unreachable(it)) } +
                ("by-beat" to listOf(unreachable("by-beat"), unreachable("deeper"), unreachable("deep"))),
            WAYS.associateWith { everyWayIn(without = it) },
        )
    }

    // "a result the system never declared …" and "without that result" rows: the shed is reached, though the
    // result that leads to it is one the check can never come to.
    @Test
    fun aResultTheSystemNeverDeclaredStillLeadsSomewhere() {
        val declared = arrayOf("hit", "mixed", "miss").map { it to effects(goto("attic")) }.toTypedArray()
        assertEquals(
            listOf<Finding>(undeclared("nope")),
            findings(adventure(scenes = hallWith(check(*declared, "nope" to effects(goto("shed")))) + scene("shed"))),
        )
        assertEquals(
            listOf<Finding>(unreachable("shed")),
            findings(adventure(scenes = hallWith(check(*declared)) + scene("shed"))),
        )
    }
}
