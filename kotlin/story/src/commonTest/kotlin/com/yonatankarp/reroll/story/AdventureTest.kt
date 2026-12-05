package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import com.yonatankarp.reroll.kernel.system.EncounterId

private fun npc(id: String, vararg knows: String) = Npc(npcId(id), knows.map(::secretId))

private fun clock(id: String, vararg thresholds: Effects) =
    Clock(clockId(id), 3, thresholds.mapIndexed { index, effects -> ClockThreshold(index + 1, effects) })

private fun secret(id: String, vararg clueScenes: String) = Secret(secretId(id), clueScenes.map(::sceneId))

private fun variant(vararg options: Effects) = Variant(options.map { VariantOption(1, it) })

private fun beat(scene: String, condition: Condition? = null) = Beat(sceneId(scene), condition, 1)

private fun encounter(id: String, onVictory: Effects? = null, onDefeat: Effects? = null, onFlee: Effects? = null) =
    EncounterOutcomes(EncounterId(id), onVictory, onDefeat, onFlee)

// The names each kind knows are disjoint, so looking a name up among the wrong kind's never finds it.
private fun adventure(
    startScene: String = "hall",
    resources: Map<String, Int> = mapOf("gold" to 1, "food" to 2, "oil" to 3),
    scenes: List<Scene> = listOf(scene("hall"), scene("attic"), scene("cellar")),
    npcs: List<Npc> = listOf(npc("hale"), npc("finch"), npc("crow")),
    clocks: List<Clock> = listOf(clock("dread"), clock("tide"), clock("dusk")),
    secrets: List<Secret> = listOf("letter", "knock", "well").map { secret(it, "hall", "attic") },
    variants: List<Variant> = emptyList(),
    beats: List<Beat> = emptyList(),
    encounters: List<EncounterOutcomes> = listOf(encounter("rats"), encounter("ghost"), encounter("mob")),
) = Adventure(
    sceneId(startScene), resources.mapKeys { resourceId(it.key) }, scenes, npcs, clocks, secrets, variants, beats,
    encounters,
)

private fun hallWith(vararg choices: Choice) = listOf(scene("hall", *choices), scene("attic"), scene("cellar"))

// Every expected verdict and message is what validateAdventure in engine/story/adventure.ts gives for the same
// adventure (oracle-story.ts, the row named in each comment), less the file name it puts in front.
class AdventureTest {
    // AdventureInfoSchema: a resource is min(0) ("resources" rows).
    @Test
    fun noResourceStartsBelowNothing() {
        val verdicts = mapOf(
            mapOf("gold" to -1) to "Resource gold can't start at -1",
            mapOf("gold" to 0) to null,
            mapOf("gold" to 1) to null,
            mapOf("gold" to -2, "food" to 1, "oil" to 1) to "Resource gold can't start at -2",
            mapOf("gold" to 1, "food" to -3, "oil" to 1) to "Resource food can't start at -3",
            mapOf("gold" to 1, "food" to 1, "oil" to -4) to "Resource oil can't start at -4",
        )
        assertEquals(
            verdicts,
            verdicts.keys.associateWith { resources -> refusal { adventure(resources = resources) } },
        )
    }

    // "every known name in an effect" and "… in a condition" rows: the first, middle and last of each kind.
    @Test
    fun aSoundAdventureNamesNothingUnknown() {
        val everyEffect = listOf("hall", "attic", "cellar").map(::goto) +
            listOf("dread", "tide", "dusk").map(::advance) +
            listOf("hale", "finch", "crow").map(::adjustAttitude) +
            listOf("gold", "food", "oil").map(::adjustResource) +
            listOf("rats", "ghost", "mob").map(::start) +
            listOf("letter", "knock", "well").map(::reveal)
        val everyLeaf = listOf("hall", "attic", "cellar").map(::visited) +
            listOf("dread", "tide", "dusk").map(::clockAt) +
            listOf("hale", "finch", "crow").map(::attitude) +
            listOf("gold", "food", "oil").map(::resourceAt)
        val sound = adventure(
            scenes = hallWith(
                choice(*everyEffect.toTypedArray()),
                choice(goto("attic"), condition = Condition.AllOf(everyLeaf)),
            ),
        )
        assertEquals(emptyList(), sound.unknownReferences())
    }

    // "names of other kinds" rows: each kind is asked for a name that only another kind knows.
    @Test
    fun aNameOfAnotherKindIsUnknown() {
        val effects = adventure(
            scenes = hallWith(
                choice(
                    goto("dread"), advance("hale"), adjustAttitude("letter"), adjustResource("rats"), start("gold"),
                    reveal("hall"),
                ),
            ),
        )
        assertEquals(
            listOf(
                "unknown scene \"dread\"", "unknown clock \"hale\"", "unknown NPC \"letter\"",
                "unknown resource \"rats\"", "unknown encounter \"gold\"", "unknown secret \"hall\"",
            ),
            effects.unknownReferences(),
        )

        val leaves = listOf(visited("dread"), clockAt("hale"), attitude("gold"), resourceAt("hall"))
        val expected = listOf(
            "unknown scene \"dread\"", "unknown clock \"hale\"", "unknown NPC \"gold\"", "unknown resource \"hall\"",
        )
        fun asked(condition: Condition) =
            adventure(scenes = hallWith(choice(goto("attic"), condition = condition))).unknownReferences()
        assertEquals(expected, asked(Condition.AllOf(leaves)))
        assertEquals(expected, asked(Condition.AnyOf(leaves)))
        assertEquals(expected.map(::listOf), leaves.map(::asked))
    }

    // The "everywhere" row: an unknown name, numbered as written, in every place an adventure can name something,
    // at the start, in the middle and at the end of each list, and three of them (x7, x12, x18) twice.
    @Test
    fun reportsEveryUnknownNameInTheOrderTypeScriptDoes() {
        val everywhere = adventure(
            startScene = "x-start",
            resources = mapOf("gold" to 1),
            scenes = listOf(
                scene(
                    "hall",
                    choice(goto("x1"), goto("attic"), goto("x2"), condition = visited("x3")),
                    choice(goto("cellar")),
                    choice(
                        goto("x4"),
                        condition = Condition.AnyOf(listOf(clockAt("x5"), clockAt("dread"), attitude("x6"))),
                    ),
                ),
                scene("attic", choice(goto("hall"))),
                scene(
                    "cellar",
                    choice(
                        reveal("x7"), reveal("x7"),
                        condition = Condition.AllOf(listOf(resourceAt("x8"), resourceAt("gold"), visited("x9"))),
                    ),
                ),
            ),
            npcs = listOf(npc("hale", "x10", "letter", "x11"), npc("finch", "knock"), npc("crow", "x12", "x12")),
            clocks = listOf(
                clock(
                    "dread",
                    effects(advance("x13"), advance("tide")), effects(goto("hall")), effects(adjustAttitude("x14")),
                ),
                clock("tide"),
                clock("dusk", effects(adjustResource("x15"))),
            ),
            secrets = listOf(
                secret("letter", "x16", "hall", "x17"),
                secret("knock", "hall", "attic"),
                secret("well", "cellar", "x18", "x18"),
            ),
            variants = listOf(
                variant(effects(start("x19")), effects(goto("hall")), effects(start("x20"))),
                variant(effects(goto("hall")), effects(goto("attic"))),
                variant(effects(goto("hall")), effects(reveal("x21"))),
            ),
            beats = listOf(
                beat("x22", attitude("x23")), beat("attic"), beat("x24", Condition.AllOf(listOf(visited("x25")))),
            ),
            encounters = listOf(
                encounter("rats", effects(goto("x26")), effects(goto("x27")), effects(goto("x28"))),
                encounter("ghost"),
                encounter("mob", onVictory = effects(goto("x30")), onFlee = effects(goto("x29"))),
            ),
        )
        assertEquals(
            listOf(
                "unknown clock \"x13\"", "unknown NPC \"x14\"", "unknown resource \"x15\"",
                "unknown encounter \"x19\"", "unknown encounter \"x20\"", "unknown secret \"x21\"",
                "unknown scene \"x26\"", "unknown scene \"x27\"", "unknown scene \"x28\"",
                "unknown scene \"x30\"", "unknown scene \"x29\"",
                "unknown secret \"x10\"", "unknown secret \"x11\"",
                "unknown secret \"x12\"", "unknown secret \"x12\"",
                "unknown scene \"x16\"", "unknown scene \"x17\"",
                "unknown scene \"x18\"", "unknown scene \"x18\"",
                "unknown scene \"x22\"", "unknown NPC \"x23\"", "unknown scene \"x24\"", "unknown scene \"x25\"",
                "unknown scene \"x3\"", "unknown scene \"x1\"", "unknown scene \"x2\"",
                "unknown clock \"x5\"", "unknown NPC \"x6\"", "unknown scene \"x4\"",
                "unknown resource \"x8\"", "unknown scene \"x9\"", "unknown secret \"x7\"", "unknown secret \"x7\"",
                "unknown scene \"x-start\"",
            ),
            everywhere.unknownReferences(),
        )
    }

    // Kotlin is looser than TypeScript here on purpose: the effect names an encounter by the kernel's EncounterId,
    // which a system may fill with any text, where StoryEffectSchema wants a slug and so could never start the
    // encounter "Road Side" ("encounter id not a slug" rows: TypeScript refuses the effect).
    @Test
    fun anEncounterIdNeedNotBeASlug() {
        val named = adventure(
            scenes = hallWith(choice(start("Road Side"), start("road-side"))),
            encounters = listOf(encounter("Road Side"), encounter("rats")),
        )
        assertEquals(listOf("unknown encounter \"road-side\""), named.unknownReferences())
    }

    @Test
    fun keepsItsPartsWhenTheCallersCollectionsChange() {
        val resources = mutableMapOf(resourceId("gold") to 1)
        val scenes = mutableListOf(
            scene(
                "hall",
                choice(
                    goto("attic"), advance("dread"), adjustAttitude("hale"), adjustResource("gold"), start("rats"),
                    reveal("letter"),
                ),
            ),
            scene("attic"),
        )
        val npcs = mutableListOf(npc("hale"))
        val clocks = mutableListOf(clock("dread"))
        val secrets = mutableListOf(secret("letter", "hall", "attic"))
        val variants = mutableListOf(variant(effects(goto("x1")), effects(goto("hall"))))
        val beats = mutableListOf(beat("x2"))
        val encounters = mutableListOf(encounter("rats"))
        val adventure =
            Adventure(sceneId("hall"), resources, scenes, npcs, clocks, secrets, variants, beats, encounters)
        resources.clear()
        scenes.clear()
        npcs.clear()
        clocks.clear()
        secrets.clear()
        variants.clear()
        beats.clear()
        encounters.clear()
        assertEquals(listOf("unknown scene \"x1\"", "unknown scene \"x2\""), adventure.unknownReferences())
    }
}
