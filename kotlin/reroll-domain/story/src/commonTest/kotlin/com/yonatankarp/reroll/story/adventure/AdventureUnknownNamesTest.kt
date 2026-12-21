package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InBeat
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InScene
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.NO_ENCOUNTERS
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.attitude
import com.yonatankarp.reroll.story.fixtures.beat
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.npc
import com.yonatankarp.reroll.story.fixtures.resourceAt
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.slug
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.fixtures.twice
import com.yonatankarp.reroll.story.fixtures.visited
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Scene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Each name an adventure uses is looked up among what it declares of that kind; a flag and what only the rule system
// knows are looked up nowhere.
class AdventureUnknownNamesTest {
    // Each kind is asked for a name that only another kind knows.
    @Test
    fun `a name of another kind is unknown`() {
        // Given
        val effects = choice(
            goto("dread"), advance("hale"), adjustAttitude("letter"), adjustResource("rats"), start("gold"),
            reveal("hall"),
        )
        val leaves = listOf(visited("dread"), clockAt("hale"), attitude("gold"), resourceAt("hall"))
        fun asked(condition: Condition<Nothing>) =
            findings(adventure(scenes = hallWith(choice(goto("attic"), condition = condition))))
        val expectedInCondition = listOf<Finding>(
            aScene("dread") from HALL, aClock("hale") from HALL, anNpc("gold") from HALL, aResource("hall") from HALL,
        )
        val expectedInEffects = listOf<Finding>(
            aScene("dread") from HALL, aClock("hale") from HALL, anNpc("letter") from HALL,
            aResource("rats") from HALL, anEncounter("gold") from HALL, aSecret("hall") from HALL,
        )
        val expectedAlone = expectedInCondition.map(::listOf)

        // When
        val actualInEffects = findings(adventure(scenes = hallWith(effects)))
        val actualInAll = asked(Condition.AllOf(leaves))
        val actualInAny = asked(Condition.AnyOf(leaves))
        val actualAlone = leaves.map(::asked)

        // Then
        assertEquals(expectedInEffects, actualInEffects)
        assertEquals(expectedInCondition, actualInAll)
        assertEquals(expectedInCondition, actualInAny)
        assertEquals(expectedAlone, actualAlone)
    }

    // An encounter's id is the system's text, compared as written. The effect names an encounter by the kernel's
    // Encounter.Id, which a system may fill with any text and need not be a slug, so an effect can start
    // "Road Side".
    @Test
    fun `an encounter is known by its exact id`() {
        // Given
        val scenes = hallWith(choice(start("rats"), start("mob"), start("Road Side"), start("ghost")))
        val encounters = listOf(encounter("Rats"), encounter("mob "), encounter("Road Side"), encounter("ghost"))
        val expected = listOf<Finding>(anEncounter("rats") from HALL, anEncounter("mob") from HALL)

        // When
        val actual = findings(adventure(scenes = scenes, encounters = encounters))

        // Then
        assertEquals(expected, actual)
    }

    // Nothing is asked of a flag, wherever it
    // stands among the leaves, and the leaves around it are still reported.
    @Test
    fun `a flag is never declared`() {
        // Given
        fun asked(condition: Condition<Nothing>, beat: Condition<Nothing>? = null) = findings(
            adventure(
                scenes = hallWith(choice(goto("attic"), condition = condition)),
                beats = listOfNotNull(beat?.let { beat("b", "attic", it) }),
            ),
        )
        val all = Condition.AllOf(listOf(flagIs("f1"), clockAt("x1"), flagIs("f2"), clockAt("x2"), flagIs("f3")))
        val any = Condition.AnyOf(listOf(clockAt("x1"), flagIs("f1"), clockAt("x2")))
        val expectedAround = listOf<Finding>(aClock("x1") from HALL, aClock("x2") from HALL)
        val expectedInABeat = listOf<Finding>(aClock("x3") from InBeat(beatId("b")))

        // When
        val actualAlone = asked(flagIs("nobody-declared-me"))
        val actualInAll = asked(all)
        val actualInAny = asked(any)
        val actualInABeat = asked(flagIs("f0"), beat = Condition.AllOf(listOf(flagIs("f1"), clockAt("x3"))))

        // Then
        assertNull(actualAlone)
        assertEquals(expectedAround, actualInAll)
        assertEquals(expectedAround, actualInAny)
        assertEquals(expectedInABeat, actualInABeat)
    }

    // What a flag, a system effect and a system predicate name is looked up nowhere among the adventure's own
    // things, wherever each stands, and what is around it is still reported.
    @Test
    fun `a flag set and what only the rule system knows name nothing of the adventures`() {
        // Given
        fun gainLuck(amount: Int) = system(GainLuck(amount))
        fun hasLuck(atLeast: Int) = Condition.System(HasLuck(atLeast))
        val toAttic = effects(goto("attic"))
        val choices = mapOf(
            "effects" to
                choice(setFlag("x0"), goto("x1"), gainLuck(1), reveal("x2"), setFlag("x3"), gainLuck(2)),
            "all" to Choice.Direct(
                null,
                "Go on",
                Condition.AllOf(listOf(hasLuck(1), clockAt("x1"), hasLuck(2), visited("x2"), hasLuck(3))),
                toAttic,
            ),
            "any" to Choice.Direct(
                null, "Go on", Condition.AnyOf(listOf(clockAt("x1"), hasLuck(2), visited("x2"))), toAttic,
            ),
            "leaf" to Choice.Direct(null, "Go on", hasLuck(1), effects(gainLuck(1), setFlag("x0"))),
        )
        val expected = mapOf(
            "effects" to listOf(aScene("x1") from HALL, aSecret("x2") from HALL),
            "all" to listOf(aClock("x1") from HALL, aScene("x2") from HALL),
            "any" to listOf(aClock("x1") from HALL, aScene("x2") from HALL),
            "leaf" to null,
        )

        // When
        val actual = choices.mapValues { (_, choice) ->
            val hall = Scene(sceneId("hall"), "A room", emptyList(), listOf(choice, choice(goto("attic"))))
            findings(
                Adventure.of(
                    D6, sceneId("hall"), emptyMap(), listOf(hall, scene("attic")), emptyList(), emptyList(),
                    emptyList(), emptyList(), emptyList(), NO_ENCOUNTERS,
                    Party(),
                ),
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    // What each of a scene's other texts' conditions asks about is looked up,
    // like a choice's, before the scene's choices and scene by scene; a flag and a
    // system predicate name nothing. The unknown name stands first, in the middle and last among known ones.
    @Test
    fun `what a scene reads as instead names only what the adventure declares`() {
        // Given
        fun text(condition: Condition<HasLuck>) = Scene.TextVariant(condition, "Dust")
        fun hasLuck(atLeast: Int) = Condition.System(HasLuck(atLeast))
        fun hall(vararg texts: Scene.TextVariant<HasLuck>) =
            listOf(Scene(sceneId("hall"), "A room", texts.toList(), listOf(choice(goto("attic")))), scene("attic"))
        val attic = InScene(sceneId("attic"))
        val cellar = InScene(sceneId("cellar"))
        val rows = mapOf(
            "known names" to hall(
                text(clockAt("dread")), text(attitude("hale")), text(resourceAt("gold")), text(visited("attic")),
                text(flagIs("x")), text(hasLuck(1)),
            ),
            "first unknown" to hall(text(clockAt("x1")), text(attitude("hale")), text(resourceAt("gold"))),
            "middle unknown" to hall(text(clockAt("dread")), text(attitude("x1")), text(resourceAt("gold"))),
            "last unknown" to hall(text(clockAt("dread")), text(attitude("hale")), text(resourceAt("x1"))),
            "every kind, all and any" to hall(
                text(clockAt("x1")),
                text(Condition.AllOf(listOf(attitude("x2"), flagIs("x3"), visited("x4")))),
                text(Condition.AnyOf(listOf(hasLuck(1), resourceAt("x5")))),
                text(visited("x6")),
            ),
            "before the choices, scene by scene" to listOf(
                Scene(
                    sceneId("hall"), "A room", listOf(text(clockAt("x2")), text(clockAt("x3"))),
                    listOf(choice(goto("x5"), condition = clockAt("x4")), choice(goto("attic"))),
                ),
                Scene(
                    sceneId("attic"), "A room", listOf(text(attitude("x6"))),
                    listOf(choice(goto("cellar"), condition = attitude("x7"))),
                ),
                Scene<Nothing, HasLuck, D6Check>(
                    sceneId("cellar"), "A room", listOf(text(resourceAt("x8"))), emptyList(),
                ),
            ),
            "one text twice" to text(clockAt("x1")).let { hall(it, it) },
        )
        val expected = mapOf(
            "known names" to null,
            "first unknown" to listOf(aClock("x1") from HALL),
            "middle unknown" to listOf(anNpc("x1") from HALL),
            "last unknown" to listOf(aResource("x1") from HALL),
            "every kind, all and any" to listOf(
                aClock("x1") from HALL, anNpc("x2") from HALL, aScene("x4") from HALL, aResource("x5") from HALL,
                aScene("x6") from HALL,
            ),
            "before the choices, scene by scene" to listOf(
                aClock("x2") from HALL, aClock("x3") from HALL, aClock("x4") from HALL, aScene("x5") from HALL,
                anNpc("x6") from attic, anNpc("x7") from attic, aResource("x8") from cellar,
            ),
            "one text twice" to listOf(aClock("x1") from HALL, aClock("x1") from HALL),
        )

        // When
        val actual = rows.mapValues { (_, scenes) ->
            findings(
                Adventure.of(
                    D6, sceneId("hall"), mapOf(resourceId("gold") to 0), scenes, listOf(npc("hale")),
                    listOf(faction("house", clock("dread"))), emptyList(), emptyList(), emptyList(), NO_ENCOUNTERS,
                    Party(),
                ),
            )
        }

        // Then
        assertEquals(expected, actual)
    }
}
