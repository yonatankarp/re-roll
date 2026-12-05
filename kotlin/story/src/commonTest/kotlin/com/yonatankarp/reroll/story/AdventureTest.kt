package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.story.ReferenceOrigin.AfterEncounter
import com.yonatankarp.reroll.story.ReferenceOrigin.ClueOf
import com.yonatankarp.reroll.story.ReferenceOrigin.InBeat
import com.yonatankarp.reroll.story.ReferenceOrigin.InClock
import com.yonatankarp.reroll.story.ReferenceOrigin.InScene
import com.yonatankarp.reroll.story.ReferenceOrigin.InVariant
import com.yonatankarp.reroll.story.ReferenceOrigin.KnownBy
import com.yonatankarp.reroll.story.ReferenceOrigin.StartScene

private fun npc(id: String, vararg knows: String) = Npc(npcId(id), 0, knows.map(::secretId))

private fun clock(id: String, vararg thresholds: Effects) =
    Clock(clockId(id), 3, thresholds.mapIndexed { index, effects -> ClockThreshold(index + 1, effects) })

private fun secret(id: String, vararg clueScenes: String) = Secret(secretId(id), clueScenes.map(::sceneId))

private fun variant(vararg options: Effects) = Variant(options.map { VariantOption(1, it) })

private fun beat(scene: String, condition: Condition? = null) = Beat(sceneId(scene), condition, 1)

private fun encounter(id: String, onVictory: Effects? = null, onDefeat: Effects? = null, onFlee: Effects? = null) =
    EncounterOutcomes(EncounterId(id), onVictory, onDefeat, onFlee)

// The names each kind knows are disjoint, so looking a name up among the wrong kind's never finds it. Gold starts
// at 0: a resource the party has none of is still one the adventure declares.
private fun adventure(
    startScene: String = "hall",
    resources: Map<String, Int> = mapOf("gold" to 0, "food" to 2, "oil" to 3),
    scenes: List<Scene> = listOf(scene("hall"), scene("attic"), scene("cellar")),
    npcs: List<Npc> = listOf(npc("hale"), npc("finch"), npc("crow")),
    clocks: List<Clock> = listOf(clock("dread"), clock("tide"), clock("dusk")),
    secrets: List<Secret> = listOf("letter", "knock", "well").map { secret(it, "hall", "attic") },
    variants: List<Variant> = emptyList(),
    beats: List<Beat> = emptyList(),
    encounters: List<EncounterOutcomes> = listOf(encounter("rats"), encounter("ghost"), encounter("mob")),
) = Adventure.of(
    sceneId(startScene), resources.mapKeys { resourceId(it.key) }, scenes, npcs, clocks, secrets, variants, beats,
    encounters,
)

/** What kept the adventure from being built, or null when it was. */
private fun findings(result: AdventureResult): List<UnknownReference>? = when (result) {
    is AdventureResult.Built -> null
    is AdventureResult.Refused -> result.findings
}

private fun hallWith(vararg choices: Choice) = listOf(scene("hall", *choices), scene("attic"), scene("cellar"))

private fun aScene(id: String) = Reference.Scene(sceneId(id))

private fun aClock(id: String) = Reference.Clock(clockId(id))

private fun anNpc(id: String) = Reference.Npc(npcId(id))

private fun aResource(id: String) = Reference.Resource(resourceId(id))

private fun anEncounter(id: String) = Reference.Encounter(EncounterId(id))

private fun aSecret(id: String) = Reference.Secret(secretId(id))

private infix fun Reference.from(origin: ReferenceOrigin) = UnknownReference(this, origin)

private val HALL = InScene(sceneId("hall"))

// Which references are unknown, and in what order, is what validateAdventure in engine/story/adventure.ts reports
// for the same adventure (oracle-story.ts, the row named in each comment): its `unknown clock "x13"` is aClock("x13")
// here. Where each comes from is the part the test data puts it in, which TypeScript only gives as a file name.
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

    // "every known name in an effect" and "… in a condition" rows: the first, middle and last of each kind, one of
    // them a resource that starts at 0.
    @Test
    fun anAdventureThatNamesOnlyWhatItDeclaresIsBuilt() {
        val everyEffect = listOf("hall", "attic", "cellar").map(::goto) +
            listOf("dread", "tide", "dusk").map(::advance) +
            listOf("hale", "finch", "crow").map(::adjustAttitude) +
            listOf("gold", "food", "oil").map(::adjustResource) +
            listOf("rats", "ghost", "mob").map(::start) +
            listOf("letter", "knock", "well").map(::reveal)
        val everyLeaf = listOf("hall", "attic", "cellar").map { visited(it) } +
            listOf("dread", "tide", "dusk").map { clockAt(it) } +
            listOf("hale", "finch", "crow").map { attitude(it) } +
            listOf("gold", "food", "oil").map { resourceAt(it) } +
            flagIs("lit")
        val sound = adventure(
            scenes = hallWith(
                choice(*everyEffect.toTypedArray()),
                choice(goto("attic"), condition = Condition.AllOf(everyLeaf)),
            ),
        )
        assertNull(findings(sound))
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
                aScene("dread") from HALL, aClock("hale") from HALL, anNpc("letter") from HALL,
                aResource("rats") from HALL, anEncounter("gold") from HALL, aSecret("hall") from HALL,
            ),
            findings(effects),
        )

        val leaves = listOf(visited("dread"), clockAt("hale"), attitude("gold"), resourceAt("hall"))
        val expected = listOf(
            aScene("dread") from HALL, aClock("hale") from HALL, anNpc("gold") from HALL, aResource("hall") from HALL,
        )
        fun asked(condition: Condition) =
            findings(adventure(scenes = hallWith(choice(goto("attic"), condition = condition))))
        assertEquals(expected, asked(Condition.AllOf(leaves)))
        assertEquals(expected, asked(Condition.AnyOf(leaves)))
        assertEquals(expected.map(::listOf), leaves.map(::asked))
    }

    // The "everywhere" row: an unknown name, numbered as written, in every place an adventure can name something,
    // at the start, in the middle and at the end of each list, and three of them (x7, x12, x18) twice. The middle
    // beat's scene is known and its condition is not.
    @Test
    fun findsEveryUnknownNameInTheOrderTypeScriptDoes() {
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
                beat("x22", attitude("x23")),
                beat("attic", clockAt("x31")),
                beat("x24", Condition.AllOf(listOf(visited("x25")))),
            ),
            encounters = listOf(
                encounter("rats", effects(goto("x26")), effects(goto("x27")), effects(goto("x28"))),
                encounter("ghost"),
                encounter("mob", onVictory = effects(goto("x30")), onFlee = effects(goto("x29"))),
            ),
        )
        val dread = InClock(clockId("dread"))
        val rats = AfterEncounter(EncounterId("rats"))
        val mob = AfterEncounter(EncounterId("mob"))
        val hale = KnownBy(npcId("hale"))
        val crow = KnownBy(npcId("crow"))
        val letter = ClueOf(secretId("letter"))
        val well = ClueOf(secretId("well"))
        val cellar = InScene(sceneId("cellar"))
        assertEquals(
            listOf(
                aClock("x13") from dread, anNpc("x14") from dread, aResource("x15") from InClock(clockId("dusk")),
                anEncounter("x19") from InVariant, anEncounter("x20") from InVariant, aSecret("x21") from InVariant,
                aScene("x26") from rats, aScene("x27") from rats, aScene("x28") from rats,
                aScene("x30") from mob, aScene("x29") from mob,
                aSecret("x10") from hale, aSecret("x11") from hale, aSecret("x12") from crow, aSecret("x12") from crow,
                aScene("x16") from letter, aScene("x17") from letter, aScene("x18") from well, aScene("x18") from well,
                aScene("x22") from InBeat, anNpc("x23") from InBeat, aClock("x31") from InBeat,
                aScene("x24") from InBeat, aScene("x25") from InBeat,
                aScene("x3") from HALL, aScene("x1") from HALL, aScene("x2") from HALL,
                aClock("x5") from HALL, anNpc("x6") from HALL, aScene("x4") from HALL,
                aResource("x8") from cellar, aScene("x9") from cellar, aSecret("x7") from cellar,
                aSecret("x7") from cellar,
                aScene("x-start") from StartScene,
            ),
            findings(everywhere),
        )
    }

    // "encounter ids differ by case or spaces" row: an encounter's id is the system's text, compared as written.
    // Kotlin is looser than TypeScript in one way, on purpose: the effect names an encounter by the kernel's
    // EncounterId, which a system may fill with any text, where StoryEffectSchema wants a slug and so could never
    // start "Road Side" ("encounter id not a slug" rows: TypeScript refuses the effect).
    @Test
    fun anEncounterIsKnownByItsExactId() {
        val inexact = adventure(
            scenes = hallWith(choice(start("rats"), start("mob"), start("Road Side"), start("ghost"))),
            encounters = listOf(encounter("Rats"), encounter("mob "), encounter("Road Side"), encounter("ghost")),
        )
        assertEquals(listOf(anEncounter("rats") from HALL, anEncounter("mob") from HALL), findings(inexact))
    }

    // "repeated parts" row: a part listed twice is checked twice, down to one effect or one leaf used twice. The
    // one difference: TypeScript keeps encounter outcomes by id, so it reports x3 once where Kotlin, which leaves
    // duplicate ids to their own check, reports it for each listing.
    @Test
    fun aPartListedTwiceIsCheckedTwice() {
        val advance = advance("x1")
        val threshold = ClockThreshold(1, effects(advance, advance))
        val dread = Clock(clockId("dread"), 3, listOf(threshold, threshold))
        val option = VariantOption(1, effects(reveal("x2")))
        val variant = Variant(listOf(option, option))
        val rats = encounter("rats", onVictory = effects(goto("x3")))
        val hale = npc("hale", "x4")
        val letter = secret("letter", "x5", "x5")
        val tide = clockAt("x6")
        val beat = beat("attic", Condition.AllOf(listOf(tide, tide)))
        val mood = attitude("x7")
        val choice = choice(goto("hall"), condition = Condition.AnyOf(listOf(mood, mood)))
        val hall = scene("hall", choice, choice)
        val repeated = adventure(
            scenes = listOf(hall, hall, scene("attic")),
            npcs = listOf(hale, hale),
            clocks = listOf(dread, dread),
            secrets = listOf(letter, letter),
            variants = listOf(variant, variant),
            beats = listOf(beat, beat),
            encounters = listOf(rats, rats),
        )
        assertEquals(
            List(8) { aClock("x1") from InClock(clockId("dread")) } +
                List(4) { aSecret("x2") from InVariant } +
                List(2) { aScene("x3") from AfterEncounter(EncounterId("rats")) } +
                List(2) { aSecret("x4") from KnownBy(npcId("hale")) } +
                List(4) { aScene("x5") from ClueOf(secretId("letter")) } +
                List(4) { aClock("x6") from InBeat } +
                List(8) { anNpc("x7") from HALL },
            findings(repeated),
        )
    }

    // "flags are never declared" rows of oracle-story5.ts: validateAdventure asks nothing of a flag, wherever it
    // stands among the leaves, and still reports the leaves around it.
    @Test
    fun aFlagIsNeverDeclared() {
        fun asked(condition: Condition, beat: Condition? = null) = findings(
            adventure(
                scenes = hallWith(choice(goto("attic"), condition = condition)),
                beats = listOfNotNull(beat?.let { beat("attic", it) }),
            ),
        )
        val around = listOf(aClock("x1") from HALL, aClock("x2") from HALL)
        assertNull(asked(flagIs("nobody-declared-me")))
        assertEquals(
            around,
            asked(Condition.AllOf(listOf(flagIs("f1"), clockAt("x1"), flagIs("f2"), clockAt("x2"), flagIs("f3")))),
        )
        assertEquals(around, asked(Condition.AnyOf(listOf(clockAt("x1"), flagIs("f1"), clockAt("x2")))))
        assertEquals(
            listOf(aClock("x3") from InBeat),
            asked(flagIs("f0"), beat = Condition.AllOf(listOf(flagIs("f1"), clockAt("x3")))),
        )
    }

    // The adventure is checked and kept as its own copies: what the caller does to its collections afterwards
    // reaches neither the NPCs nor the resources the story begins with.
    @Test
    fun keepsItsPartsWhenTheCallersCollectionsChange() {
        val npcs = mutableListOf(npcAt("hale", 2), npcAt("finch", -1))
        val resources = mutableMapOf(resourceId("gold") to 4)
        val adventure = built(
            Adventure.of(
                sceneId("hall"), resources, listOf(scene("hall")), npcs, emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(),
            ),
        )
        npcs[0] = npcAt("hale", 7)
        npcs.removeLast()
        npcs += npcAt("crow", 3)
        resources[resourceId("gold")] = 9
        resources[resourceId("food")] = 1

        val story = adventure.begin()
        assertEquals(listOf(2, -1, 0), listOf("hale", "finch", "crow").map { story.attitude(npcId(it)) })
        assertEquals(listOf(4, 0), listOf("gold", "food").map { story.resource(resourceId(it)) })
    }
}
