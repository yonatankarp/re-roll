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

private fun aScene(id: String) = Reference.Scene(sceneId(id))

private fun aClock(id: String) = Reference.Clock(clockId(id))

private fun anNpc(id: String) = Reference.Npc(npcId(id))

private fun aResource(id: String) = Reference.Resource(resourceId(id))

private fun anEncounter(id: String) = Reference.Encounter(EncounterId(id))

private fun aSecret(id: String) = Reference.Secret(secretId(id))

private infix fun Reference.from(origin: ReferenceOrigin) = UnknownReference(this, origin)

private val HALL = InScene(sceneId("hall"))

// What is found, and in what order, is what validateAdventure in engine/story/adventure.ts reports for the same
// adventure (oracle-story6.ts, section "AdventureTest", the row named in each comment): its `unknown clock "x13"` is
// aClock("x13") here. Where each comes from is the part the test data puts it in, which TypeScript only gives as a
// file name.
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

    // "world" and "every known name" rows: the first, middle and last of each kind, one of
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
        assertNull(findings(adventure()))
    }

    // "other kinds, …" rows: each kind is asked for a name that only another kind knows.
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
            listOf<Finding>(
                aScene("dread") from HALL, aClock("hale") from HALL, anNpc("letter") from HALL,
                aResource("rats") from HALL, anEncounter("gold") from HALL, aSecret("hall") from HALL,
            ),
            findings(effects),
        )

        val leaves = listOf(visited("dread"), clockAt("hale"), attitude("gold"), resourceAt("hall"))
        val expected = listOf<Finding>(
            aScene("dread") from HALL, aClock("hale") from HALL, anNpc("gold") from HALL, aResource("hall") from HALL,
        )
        fun asked(condition: Condition) =
            findings(adventure(scenes = hallWith(choice(goto("attic"), condition = condition))))
        assertEquals(expected, asked(Condition.AllOf(leaves)))
        assertEquals(expected, asked(Condition.AnyOf(leaves)))
        assertEquals(expected.map(::listOf), leaves.map(::asked))
    }

    // "everything wrong at once" row: every rule broken in one adventure, and every finding reported, in
    // TypeScript's order. Ids taken twice of each kind (the second cellar, finch, dread, house, knock, ghost, omen
    // and b1); an unknown name, numbered as written, in every place an adventure can name something, at the start,
    // in the middle and at the end of each list, three of them (x7, x12, x18) twice; two checks that miss, repeat
    // and invent outcomes, standing between their condition's names and their results'; a tower and a shore nothing
    // leads to, the tower pointing back at the hall; and no ending but that shore. The middle beat's scene is known
    // and its condition is not.
    @Test
    fun findsEverythingWrongAtOnceInTheOrderTypeScriptDoes() {
        val everythingWrong = adventure(
            startScene = "x-start",
            resources = mapOf("gold" to 1),
            scenes = listOf(
                scene(
                    "hall",
                    choice(goto("x1"), goto("attic"), goto("x2"), condition = visited("x3")),
                    check(
                        "nope" to effects(goto("x33")), "notMiss" to effects(goto("cellar")),
                        "hit" to effects(reveal("x34")),
                        condition = clockAt("x32"),
                    ),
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
                scene("tower", choice(goto("hall"))),
                scene(
                    "cellar",
                    check(
                        "hit" to effects(goto("attic")), "zz" to effects(goto("hall")), "aa" to effects(goto("hall")),
                    ),
                ),
                scene("shore"),
            ),
            npcs = listOf(
                npc("hale", "x10", "letter", "x11"), npc("finch", "knock"), npc("crow", "x12", "x12"), npc("finch"),
            ),
            factions = listOf(
                faction(
                    "house",
                    clock(
                        "dread",
                        effects(advance("x13"), advance("tide")), effects(goto("hall")), effects(adjustAttitude("x14")),
                    ),
                    clock("tide"),
                ),
                faction("sea", clock("dusk", effects(adjustResource("x15"))), clock("dread")),
                faction("house"),
            ),
            secrets = listOf(
                secret("letter", "x16", "hall", "x17"),
                secret("knock", "hall", "attic"),
                secret("well", "cellar", "x18", "x18"),
                secret("knock", "hall", "hall"),
            ),
            variants = listOf(
                variant("omen", effects(start("x19")), effects(goto("hall")), effects(start("x20"))),
                variant("weather", effects(goto("hall")), effects(reveal("x21"))),
                variant("omen", effects(goto("hall")), effects(goto("attic"))),
            ),
            beats = listOf(
                beat("b1", "x22", attitude("x23")),
                beat("b2", "attic", clockAt("x31")),
                beat("b1", "x24", Condition.AllOf(listOf(visited("x25")))),
            ),
            encounters = listOf(
                encounter("rats", effects(goto("x26")), effects(goto("x27")), effects(goto("x28"))),
                encounter("ghost"),
                encounter("mob", onVictory = effects(goto("x30")), onFlee = effects(goto("x29"))),
                encounter("ghost"),
            ),
        )
        val dread = InClock(clockId("dread"))
        val omen = InVariant(variantId("omen"))
        val rats = AfterEncounter(EncounterId("rats"))
        val mob = AfterEncounter(EncounterId("mob"))
        val hale = KnownBy(npcId("hale"))
        val crow = KnownBy(npcId("crow"))
        val letter = ClueOf(secretId("letter"))
        val well = ClueOf(secretId("well"))
        val b1 = InBeat(beatId("b1"))
        val cellar = InScene(sceneId("cellar"))
        assertEquals(
            listOf(
                Duplicate.Scene(sceneId("cellar")), Duplicate.Npc(npcId("finch")), Duplicate.Clock(clockId("dread")),
                Duplicate.Faction(FactionId(slug("house"))), Duplicate.Secret(secretId("knock")),
                Duplicate.Encounter(EncounterId("ghost")), Duplicate.Variant(variantId("omen")),
                Duplicate.Beat(beatId("b1")),
                aClock("x13") from dread, anNpc("x14") from dread, aResource("x15") from InClock(clockId("dusk")),
                anEncounter("x19") from omen, anEncounter("x20") from omen,
                aSecret("x21") from InVariant(variantId("weather")),
                aScene("x26") from rats, aScene("x27") from rats, aScene("x28") from rats,
                aScene("x30") from mob, aScene("x29") from mob,
                aSecret("x10") from hale, aSecret("x11") from hale, aSecret("x12") from crow, aSecret("x12") from crow,
                aScene("x16") from letter, aScene("x17") from letter, aScene("x18") from well, aScene("x18") from well,
                aScene("x22") from b1, anNpc("x23") from b1, aClock("x31") from InBeat(beatId("b2")),
                aScene("x24") from b1, aScene("x25") from b1,
                aScene("x3") from HALL, aScene("x1") from HALL, aScene("x2") from HALL,
                aClock("x32") from HALL, undeclared("nope"), twice("hit"), uncovered("miss"),
                aScene("x33") from HALL, aSecret("x34") from HALL,
                aClock("x5") from HALL, anNpc("x6") from HALL, aScene("x4") from HALL,
                aResource("x8") from cellar, aScene("x9") from cellar, aSecret("x7") from cellar,
                aSecret("x7") from cellar,
                undeclared("zz", "cellar"), undeclared("aa", "cellar"), uncovered("mixed", "cellar"),
                uncovered("miss", "cellar"),
                aScene("x-start") from StartScene,
                unreachable("tower"), unreachable("shore"), NoReachableEnding,
            ),
            findings(everythingWrong),
        )
    }

    // "inexact encounters" row: an encounter's id is the system's text, compared as written.
    // Kotlin is looser than TypeScript in one way, on purpose: the effect names an encounter by the kernel's
    // EncounterId, which a system may fill with any text, where StoryEffectSchema wants a slug and so could never
    // start "Road Side" ("encounter id not a slug" rows: TypeScript refuses the effect).
    @Test
    fun anEncounterIsKnownByItsExactId() {
        val inexact = adventure(
            scenes = hallWith(choice(start("rats"), start("mob"), start("Road Side"), start("ghost"))),
            encounters = listOf(encounter("Rats"), encounter("mob "), encounter("Road Side"), encounter("ghost")),
        )
        assertEquals(listOf<Finding>(anEncounter("rats") from HALL, anEncounter("mob") from HALL), findings(inexact))
    }

    // "repeated parts" row: a part listed twice is a duplicate, and is still checked twice, down to one effect or
    // one leaf used twice and one list of effects under all three results of a check. The one difference:
    // TypeScript keeps encounter outcomes by id, so it reports x3 once where Kotlin, which leaves duplicate ids to
    // their own check, reports it for each listing.
    @Test
    fun aPartListedTwiceIsCheckedTwice() {
        val advance = advance("x1")
        val threshold = ClockThreshold(1, effects(advance, advance))
        val house = faction("house", Clock(clockId("dread"), 3, listOf(threshold, threshold)))
        val option = VariantOption(1, effects(reveal("x2")))
        val omen = Variant(variantId("omen"), listOf(option, option))
        val rats = encounter("rats", onVictory = effects(goto("x3")))
        val hale = npc("hale", "x4")
        val letter = secret("letter", "x5", "x5")
        val tide = clockAt("x6")
        val beat = beat("b", "attic", Condition.AllOf(listOf(tide, tide)))
        val mood = attitude("x7")
        val choice = choice(goto("hall"), condition = Condition.AnyOf(listOf(mood, mood)))
        val shared = effects(reveal("x8"))
        val hall = scene("hall", choice, choice, check("hit" to shared, "mixed" to shared, "miss" to shared))
        val repeated = adventure(
            scenes = listOf(hall, hall, scene("attic")),
            npcs = listOf(hale, hale),
            factions = listOf(house, house),
            secrets = listOf(letter, letter),
            variants = listOf(omen, omen),
            beats = listOf(beat, beat),
            encounters = listOf(rats, rats),
        )
        assertEquals(
            listOf(
                Duplicate.Scene(sceneId("hall")), Duplicate.Npc(npcId("hale")), Duplicate.Clock(clockId("dread")),
                Duplicate.Faction(FactionId(slug("house"))), Duplicate.Secret(secretId("letter")),
                Duplicate.Encounter(EncounterId("rats")), Duplicate.Variant(variantId("omen")),
                Duplicate.Beat(beatId("b")),
            ) +
                List(8) { aClock("x1") from InClock(clockId("dread")) } +
                List(4) { aSecret("x2") from InVariant(variantId("omen")) } +
                List(2) { aScene("x3") from AfterEncounter(EncounterId("rats")) } +
                List(2) { aSecret("x4") from KnownBy(npcId("hale")) } +
                List(4) { aScene("x5") from ClueOf(secretId("letter")) } +
                List(4) { aClock("x6") from InBeat(beatId("b")) } +
                List(2) { List(4) { anNpc("x7") from HALL } + List(3) { aSecret("x8") from HALL } }.flatten(),
            findings(repeated),
        )
    }

    // "encounters b, 1" row, where Kotlin differs on purpose. TypeScript reports x2 before x1: it keeps encounter
    // outcomes in a JavaScript object, which lists a key that looks like a number first. Kotlin keeps the
    // encounters as the adventure listed them.
    @Test
    fun encountersAreCheckedInTheOrderListed() {
        val listed = adventure(
            encounters = listOf(
                encounter("b", onVictory = effects(goto("x1"))), encounter("1", onVictory = effects(goto("x2"))),
            ),
        )
        assertEquals(
            listOf<Finding>(
                aScene("x1") from AfterEncounter(EncounterId("b")), aScene("x2") from AfterEncounter(EncounterId("1")),
            ),
            findings(listed),
        )
    }

    // "flag …" rows: validateAdventure asks nothing of a flag, wherever it
    // stands among the leaves, and still reports the leaves around it.
    @Test
    fun aFlagIsNeverDeclared() {
        fun asked(condition: Condition, beat: Condition? = null) = findings(
            adventure(
                scenes = hallWith(choice(goto("attic"), condition = condition)),
                beats = listOfNotNull(beat?.let { beat("b", "attic", it) }),
            ),
        )
        val around = listOf<Finding>(aClock("x1") from HALL, aClock("x2") from HALL)
        assertNull(asked(flagIs("nobody-declared-me")))
        assertEquals(
            around,
            asked(Condition.AllOf(listOf(flagIs("f1"), clockAt("x1"), flagIs("f2"), clockAt("x2"), flagIs("f3")))),
        )
        assertEquals(around, asked(Condition.AnyOf(listOf(clockAt("x1"), flagIs("f1"), clockAt("x2")))))
        assertEquals(
            listOf<Finding>(aClock("x3") from InBeat(beatId("b"))),
            asked(flagIs("f0"), beat = Condition.AllOf(listOf(flagIs("f1"), clockAt("x3")))),
        )
    }

    // tests/loader.test.ts, "loads both sample adventures with the test system": goblin-ambush and haunted-house
    // of tests/fixtures/adventures, as far as this model can write them down yet. It has no effect that sets a flag
    // and none of the system's own effects or predicates, so those are left out, and with them haunted-house's
    // one variant, whose options only set flags.
    @Test
    fun theStorySkeletonOfEachFixtureAdventureIsBuilt() {
        val goblinAmbush = Adventure.of(
            D6, sceneId("road"), emptyMap(),
            listOf(
                scene(
                    "road",
                    check(
                        "notMiss" to effects(goto("fight")),
                        "miss" to effects(start("roadside"), goto("fight")),
                    ),
                    choice(goto("village")),
                ),
                scene("fight", choice(goto("safe-road"))),
                scene("village"),
                scene("safe-road"),
            ),
            listOf(npc("elder", "goblin-pact")), emptyList(), listOf(secret("goblin-pact", "road", "village")),
            emptyList(), emptyList(), listOf(encounter("roadside")),
        )
        assertNull(findings(goblinAmbush))

        val dread = Clock(clockId("rising-dread"), 3, listOf(ClockThreshold(3, effects(goto("doors-seal")))))
        val hauntedHouse = Adventure.of(
            D6, sceneId("hallway"), emptyMap(),
            listOf(
                scene(
                    "hallway",
                    choice(advance("rising-dread"), goto("cellar-door")),
                    choice(
                        adjustAttitude("caretaker"), reveal("buried-letter"), goto("cellar-door"),
                        condition = attitude("caretaker", Bounds.AtLeast(-1)),
                    ),
                ),
                scene(
                    "cellar-door",
                    check(
                        "hit" to effects(goto("escape")),
                        "mixed" to effects(advance("rising-dread"), goto("escape")),
                        "miss" to effects(goto("doors-seal")),
                    ),
                ),
                scene("footsteps-above", choice(goto("cellar-door"))),
                scene("doors-seal"),
                scene("escape"),
            ),
            listOf(Npc(npcId("caretaker"), -1, listOf(secretId("buried-letter")))),
            listOf(faction("the-house", dread)),
            listOf(
                secret("buried-letter", "hallway", "cellar-door"),
                secret("what-knocks", "cellar-door", "footsteps-above"),
            ),
            emptyList(),
            listOf(beat("footsteps", "footsteps-above", Condition.AllOf(listOf(clockAt("rising-dread"))))),
            emptyList(),
        )
        assertNull(findings(hauntedHouse))
    }

    // The adventure is checked and kept as its own copies: what the caller does to its collections afterwards
    // reaches neither the NPCs nor the resources the story begins with.
    @Test
    fun keepsItsPartsWhenTheCallersCollectionsChange() {
        val npcs = mutableListOf(npcAt("hale", 2), npcAt("finch", -1))
        val resources = mutableMapOf(resourceId("gold") to 4)
        val adventure = built(
            Adventure.of(
                D6, sceneId("hall"), resources, listOf(scene("hall")), npcs, emptyList(), emptyList(), emptyList(),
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
