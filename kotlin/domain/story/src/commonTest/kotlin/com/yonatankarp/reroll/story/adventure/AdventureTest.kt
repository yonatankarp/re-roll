package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.AfterEncounter
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.ClueOf
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InBeat
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InClock
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InScene
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InVariant
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.KnownBy
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.StartScene
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.NO_ENCOUNTERS
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.after
import com.yonatankarp.reroll.story.fixtures.attitude
import com.yonatankarp.reroll.story.fixtures.beat
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.built
import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.d6Encounter
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordBeats
import com.yonatankarp.reroll.story.fixtures.fordEncounters
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.npc
import com.yonatankarp.reroll.story.fixtures.npcAt
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAt
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.slug
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.fixtures.twice
import com.yonatankarp.reroll.story.fixtures.uncovered
import com.yonatankarp.reroll.story.fixtures.undeclared
import com.yonatankarp.reroll.story.fixtures.unreachable
import com.yonatankarp.reroll.story.fixtures.variant
import com.yonatankarp.reroll.story.fixtures.variantId
import com.yonatankarp.reroll.story.fixtures.visited
import com.yonatankarp.reroll.story.frame.Offered
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.offer
import com.yonatankarp.reroll.story.frame.offered
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Bounds
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.HasLuck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun aScene(id: String) = Reference.Scene(sceneId(id))

private fun aClock(id: String) = Reference.Clock(clockId(id))

private fun anNpc(id: String) = Reference.Npc(npcId(id))

private fun aResource(id: String) = Reference.Resource(resourceId(id))

private fun anEncounter(id: String) = Reference.Encounter(Encounter.Id(id))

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
    fun `no resource starts below nothing`() {
        // Given
        val expected = mapOf(
            mapOf("gold" to -1) to "Resource gold can't start at -1",
            mapOf("gold" to 0) to null,
            mapOf("gold" to 1) to null,
            mapOf("gold" to -2, "food" to 1, "oil" to 1) to "Resource gold can't start at -2",
            mapOf("gold" to 1, "food" to -3, "oil" to 1) to "Resource food can't start at -3",
            mapOf("gold" to 1, "food" to 1, "oil" to -4) to "Resource oil can't start at -4",
        )

        // When
        val actual = expected.keys.associateWith { resources -> refusal { adventure(resources = resources) } }

        // Then
        assertEquals(expected, actual)
    }

    // "world" and "every known name" rows: the first, middle and last of each kind, one of
    // them a resource that starts at 0.
    @Test
    fun `an adventure that names only what it declares is built`() {
        // Given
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
        val namingEverything = hallWith(
            choice(*everyEffect.toTypedArray()),
            choice(goto("attic"), condition = Condition.AllOf(everyLeaf)),
        )
        val namingNothing = hallWith()
        val expected = listOf(null, null)

        // When
        val actual = listOf(namingEverything, namingNothing).map { findings(adventure(scenes = it)) }

        // Then
        assertEquals(expected, actual)
    }

    // "other kinds, …" rows: each kind is asked for a name that only another kind knows.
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

    // "everything wrong at once" row: every rule broken in one adventure, and every finding reported, in
    // TypeScript's order. Ids taken twice of each kind (the second cellar, finch, dread, house, knock, ghost, omen
    // and b1); an unknown name, numbered as written, in every place an adventure can name something, at the start,
    // in the middle and at the end of each list, three of them (x7, x12, x18) twice; two checks that miss, repeat
    // and invent outcomes, standing between their condition's names and their results'; a tower and a shore nothing
    // leads to, the tower pointing back at the hall; and no ending but that shore. The middle beat's scene is known
    // and its condition is not.
    @Test
    fun `finds everything wrong at once in the order typescript does`() {
        // Given
        val dread = InClock(clockId("dread"))
        val omen = InVariant(variantId("omen"))
        val rats = AfterEncounter(Encounter.Id("rats"))
        val mob = AfterEncounter(Encounter.Id("mob"))
        val hale = KnownBy(npcId("hale"))
        val crow = KnownBy(npcId("crow"))
        val letter = ClueOf(secretId("letter"))
        val well = ClueOf(secretId("well"))
        val b1 = InBeat(beatId("b1"))
        val cellar = InScene(sceneId("cellar"))
        val expected = listOf(
            Duplicate.Scene(sceneId("cellar")), Duplicate.Npc(npcId("finch")), Duplicate.Clock(clockId("dread")),
            Duplicate.Faction(Faction.Id(slug("house"))), Duplicate.Secret(secretId("knock")),
            Duplicate.Encounter(Encounter.Id("ghost")), Duplicate.Variant(variantId("omen")),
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
        )

        // When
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
        val actual = findings(everythingWrong)

        // Then
        assertEquals(expected, actual)
    }

    // "inexact encounters" row: an encounter's id is the system's text, compared as written.
    // Kotlin is looser than TypeScript in one way, on purpose: the effect names an encounter by the kernel's
    // Encounter.Id, which a system may fill with any text, where StoryEffectSchema wants a slug and so could never
    // start "Road Side" ("encounter id not a slug" rows: TypeScript refuses the effect).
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

    // "repeated parts" row: a part listed twice is a duplicate, and is still checked twice, down to one effect or
    // one leaf used twice and one list of effects under all three results of a check. The one difference:
    // TypeScript keeps encounter outcomes by id, so it reports x3 once where Kotlin, which leaves duplicate ids to
    // their own check, reports it for each listing.
    @Test
    fun `a part listed twice is checked twice`() {
        // Given
        val advance = advance("x1")
        val threshold = Clock.Threshold(1, effects(advance, advance))
        val house = faction("house", Clock(clockId("dread"), 3, listOf(threshold, threshold)))
        val option = Variant.Option(1, effects(reveal("x2")))
        val omen = Variant(variantId("omen"), listOf(option, option))
        val rats = encounter("rats", onVictory = effects(goto("x3")))
        val hale = npc("hale", "x4")
        val clue = clue("x5", "The same clue, written twice")
        val letter = Secret(secretId("letter"), listOf(clue, clue))
        val tide = clockAt("x6")
        val beat = beat("b", "attic", Condition.AllOf(listOf(tide, tide)))
        val mood = attitude("x7")
        val choice = choice(goto("hall"), condition = Condition.AnyOf(listOf(mood, mood)))
        val shared = effects(reveal("x8"))
        val hall = scene("hall", choice, choice, check("hit" to shared, "mixed" to shared, "miss" to shared))
        val expected = listOf(
            Duplicate.Scene(sceneId("hall")), Duplicate.Npc(npcId("hale")), Duplicate.Clock(clockId("dread")),
            Duplicate.Faction(Faction.Id(slug("house"))), Duplicate.Secret(secretId("letter")),
            Duplicate.Encounter(Encounter.Id("rats")), Duplicate.Variant(variantId("omen")),
            Duplicate.Beat(beatId("b")),
        ) +
            List(8) { aClock("x1") from InClock(clockId("dread")) } +
            List(4) { aSecret("x2") from InVariant(variantId("omen")) } +
            List(2) { aScene("x3") from AfterEncounter(Encounter.Id("rats")) } +
            List(2) { aSecret("x4") from KnownBy(npcId("hale")) } +
            List(4) { aScene("x5") from ClueOf(secretId("letter")) } +
            List(4) { aClock("x6") from InBeat(beatId("b")) } +
            List(2) { List(4) { anNpc("x7") from HALL } + List(3) { aSecret("x8") from HALL } }.flatten()

        // When
        val repeated = adventure(
            scenes = listOf(hall, hall, scene("attic")),
            npcs = listOf(hale, hale),
            factions = listOf(house, house),
            secrets = listOf(letter, letter),
            variants = listOf(omen, omen),
            beats = listOf(beat, beat),
            encounters = listOf(rats, rats),
        )
        val actual = findings(repeated)

        // Then
        assertEquals(expected, actual)
    }

    // "encounters b, 1" row, where Kotlin differs on purpose. TypeScript reports x2 before x1: it keeps encounter
    // outcomes in a JavaScript object, which lists a key that looks like a number first. Kotlin keeps the
    // encounters as the adventure listed them.
    @Test
    fun `encounters are checked in the order listed`() {
        // Given
        val encounters = listOf(
            encounter("b", onVictory = effects(goto("x1"))), encounter("1", onVictory = effects(goto("x2"))),
        )
        val expected = listOf<Finding>(
            aScene("x1") from AfterEncounter(Encounter.Id("b")), aScene("x2") from AfterEncounter(Encounter.Id("1")),
        )

        // When
        val actual = findings(adventure(encounters = encounters))

        // Then
        assertEquals(expected, actual)
    }

    // "flag …" rows: validateAdventure asks nothing of a flag, wherever it
    // stands among the leaves, and still reports the leaves around it.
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

    // "what a flag, a system effect and a system predicate name" rows of oracle-story7.ts: validateAdventure looks
    // none of them up among the adventure's own things, wherever each stands, and still reports what is around it.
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
                ),
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    // "what a scene's other texts name" rows of oracle-story7b.ts: validateAdventure looks up what each other
    // text's condition asks about, like a choice's, before the scene's choices and scene by scene; a flag and a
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
                ),
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    // tests/loader.test.ts, "loads both sample adventures with the test system": goblin-ambush and haunted-house
    // of tests/fixtures/adventures, with the d6 system's own effect and predicate where the fixtures use them.
    @Test
    fun `each fixture adventure is built`() {
        // Given
        val goblinAmbush = {
            Adventure.of(
                D6, sceneId("road"), emptyMap(),
                listOf(
                    scene(
                        "road",
                        check(
                            "notMiss" to effects(setFlag("spotted-ambush"), goto("fight")),
                            "miss" to effects(start("roadside"), goto("fight")),
                        ),
                        choice(goto("village")),
                    ),
                    Scene(
                        sceneId("fight"), "A room", emptyList(),
                        listOf(choice(system(GainLuck(1)), goto("safe-road"))),
                    ),
                    scene("village"),
                    scene("safe-road"),
                ),
                listOf(npc("elder", "goblin-pact")), emptyList(), listOf(secret("goblin-pact", "road", "village")),
                emptyList(), emptyList<Beat<Nothing>>(), listOf(encounter("roadside")),
            )
        }
        val dread = Clock(clockId("rising-dread"), 3, listOf(Clock.Threshold(3, effects(goto("doors-seal")))))
        val ghostMood = Variant(
            variantId("ghost-mood"),
            listOf(
                Variant.Option(1, effects(setFlag("ghost-mournful"))),
                Variant.Option(2, effects(setFlag("ghost-furious"))),
            ),
        )
        val footsteps = Beat(
            beatId("footsteps"), sceneId("footsteps-above"),
            Condition.AllOf(listOf(clockAt("rising-dread"), Condition.System(HasLuck(1)))), 1,
        )
        val hauntedHouse = {
            Adventure.of(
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
                listOf(ghostMood), listOf(footsteps), NO_ENCOUNTERS,
            )
        }
        val expected = listOf(null, null)

        // When
        val actual = listOf(findings(goblinAmbush()), findings(hauntedHouse()))

        // Then
        assertEquals(expected, actual)
    }

    // The adventure is checked and kept as its own copies: what the caller does to its collections afterwards
    // reaches neither the NPCs nor the resources the story begins with, nor the clue a secret is revealed by, nor
    // what a scene offers.
    @Test
    fun `keeps its parts when the callers collections change`() {
        // Given
        val npcs = mutableListOf(npcAt("hale", 2), npcAt("finch", -1))
        val resources = mutableMapOf(resourceId("gold") to 4)
        val secrets = mutableListOf(
            Secret(
                secretId("letter"),
                listOf(clue("hall", "Ash in the grate"), clue("attic", "A page under the bed")),
            ),
        )
        val scenes = mutableListOf(scene("hall", choice(goto("attic"), label = "Climb")), scene("attic"))
        val adventure = built(
            Adventure.of(
                D6, sceneId("hall"), resources, scenes, npcs, emptyList(), secrets, emptyList(), emptyList(),
                NO_ENCOUNTERS,
            ),
        )
        val expectedOffered = Offered("scene:hall", ActorId.PLAYER, "A room", listOf("0" to "Climb"))
        val expectedAttitudes = listOf(2, -1, 0)
        val expectedResources = listOf(4, 0)
        val expectedRevealed = listOf(secretRevealed("letter"), clueRevealed("letter", "Ash in the grate"))

        // When
        npcs[0] = npcAt("hale", 7)
        npcs.removeLast()
        npcs += npcAt("crow", 3)
        resources[resourceId("gold")] = 9
        resources[resourceId("food")] = 1
        secrets[0] = Secret(secretId("letter"), listOf(clue("hall", "Swapped"), clue("attic", "Swapped too")))
        scenes[0] = scene("hall", choice(goto("attic"), label = "Swapped"), choice(goto("attic")))
        scenes += scene("cellar")
        val story = adventure.begin()
        val actualOffered = offered(adventure.offer(story.after(entered("hall")), d6Rules()))
        val actualRevealed =
            adventure.run(StoryFrame.ApplyEffects(effects(reveal("letter"))), story, d6Rules(), LoadedDice()).events
        val actualAttitudes = listOf("hale", "finch", "crow").map { story.attitude(npcId(it)) }
        val actualResources = listOf("gold", "food").map { story.resource(resourceId(it)) }

        // Then
        assertEquals(expectedOffered, actualOffered)
        assertEquals(expectedAttitudes, actualAttitudes)
        assertEquals(expectedResources, actualResources)
        assertEquals(expectedRevealed, actualRevealed)
    }

    // The ford's beats and encounters, read by the director and by an encounter's start after the caller's lists
    // have changed ("on the bank, luck null, die 2" and "mob @ on the bank" rows of oracle-story8.ts). With the
    // caller's beats the storm would weigh 5 and the toll would be gone, so the die would be asked below 5 and the
    // storm would fire; with the caller's encounters the mob would have nothing planned.
    @Test
    fun `keeps its beats and encounters when the callers lists change`() {
        // Given
        val beats = fordBeats().toMutableList()
        val encounters = fordEncounters().toMutableList()
        val ford = ford(beats, encounters)
        val onTheBank = ford.begin().after(entered("bank"))
        val expectedFired = listOf(beatFired("toll"))
        val expectedAsked = listOf(3)
        val expectedOptions = listOf(Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true))

        // When
        beats[0] = Beat(beatId("storm"), sceneId("squall"), null, 5)
        beats.removeAt(1)
        encounters[4] = EncounterOutcomes(d6Encounter("mob"), null, null, null)
        encounters.removeFirst()
        val dice = LoadedDice(2)
        val actualFired = ford.run(StoryFrame.Director, onTheBank, d6Rules(), dice).events
        val actualAsked = dice.asked
        val rules = WatchedRules(d6Rules())
        ford.run(StoryFrame.ApplyEffects(effects(start("mob"))), onTheBank, rules, LoadedDice())
        val actualOptions = rules.started.map { it.second }

        // Then
        assertEquals(expectedFired, actualFired)
        assertEquals(expectedAsked, actualAsked)
        assertEquals(expectedOptions, actualOptions)
    }
}
