package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.AfterEncounter
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.ClueOf
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InBeat
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InClock
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InScene
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.InVariant
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.KnownBy
import com.yonatankarp.reroll.story.finding.ReferenceOrigin.StartScene
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.attitude
import com.yonatankarp.reroll.story.fixtures.beat
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.clue
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.npc
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.resourceAt
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.slug
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.twice
import com.yonatankarp.reroll.story.fixtures.uncovered
import com.yonatankarp.reroll.story.fixtures.undeclared
import com.yonatankarp.reroll.story.fixtures.unreachable
import com.yonatankarp.reroll.story.fixtures.variant
import com.yonatankarp.reroll.story.fixtures.variantId
import com.yonatankarp.reroll.story.fixtures.visited
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant
import kotlin.test.Test
import kotlin.test.assertEquals

// What is found of an adventure with several things wrong, and in what order.
class AdventureFindingsOrderTest {
    // Every rule broken in one adventure, and every finding reported, in the order the checks are made.
    // Ids taken twice of each kind (the second cellar, finch, dread, house, knock, ghost, omen
    // and b1); an unknown name, numbered as written, in every place an adventure can name something, at the start,
    // in the middle and at the end of each list, three of them (x7, x12, x18) twice; two checks that miss, repeat
    // and invent outcomes, standing between their condition's names and their results'; a tower and a shore nothing
    // leads to, the tower pointing back at the hall; and no ending but that shore. The middle beat's scene is known
    // and its condition is not.
    @Test
    fun `finds everything wrong at once in the order it looks`() {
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

    // A part listed twice is a duplicate, and is still checked twice, down to one effect or
    // one leaf used twice and one list of effects under all three results of a check. Duplicate ids are left to
    // their own check, so x3 is reported for each listing of its encounter.
    @Test
    fun `a part listed twice is checked twice`() {
        // Given
        val advance = advance("x1")
        val threshold = Clock.Threshold(1, effects(advance, advance))
        val house = faction("house", Clock(clockId("dread"), 3, listOf(threshold, threshold), label = "A count"))
        val option = Variant.Option(1, effects(reveal("x2")))
        val omen = Variant(variantId("omen"), listOf(option, option))
        val rats = encounter("rats", onVictory = effects(goto("x3")))
        val hale = npc("hale", "x4")
        val clue = clue("x5", "The same clue, written twice")
        val letter = Secret(secretId("letter"), listOf(clue, clue), truth = "What is so.")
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

    // The encounters are kept as the adventure listed them, an id that looks like a number no sooner than another:
    // x1 is reported before x2.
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
}
