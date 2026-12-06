package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.beat
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clock
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounter
import com.yonatankarp.reroll.story.fixtures.faction
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.npc
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secret
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.slug
import com.yonatankarp.reroll.story.fixtures.variant
import com.yonatankarp.reroll.story.fixtures.variantId
import com.yonatankarp.reroll.story.scene.Faction
import kotlin.test.Test
import kotlin.test.assertEquals

// Each verdict is what validateAdventure reports for the same adventure (oracle-story6.ts, section
// "DuplicateIdsTest", the row named in each comment): its `duplicate id "hale"` among the NPCs is
// Duplicate.Npc(hale) here.
class DuplicateIdsTest {
    // "npcs …" rows: the id taken first, in the middle and last; found once for each time it comes again, in the
    // order they come, so three of one id are two findings and two ids repeating by turns are found by turns.
    @Test
    fun `an id already taken is found each time it comes again`() {
        // Given
        val rows = mapOf(
            listOf("hale", "hale", "finch", "crow") to listOf("hale"),
            listOf("hale", "finch", "hale", "crow") to listOf("hale"),
            listOf("hale", "finch", "crow", "hale") to listOf("hale"),
            listOf("finch", "crow", "hale", "hale") to listOf("hale"),
            listOf("finch", "crow", "finch", "crow", "finch") to listOf("finch", "crow", "finch"),
            listOf("hale", "hale", "hale") to listOf("hale", "hale"),
            listOf("hale", "finch", "crow") to null,
        )
        val expected = rows.mapValues { (_, again) -> again?.map { Duplicate.Npc(npcId(it)) } }

        // When
        val actual = rows.keys.associateWith { ids -> findings(adventure(npcs = ids.map { npc(it) })) }

        // Then
        assertEquals(expected, actual)
    }

    // "every kind" row: in each kind one id taken three times and then another twice, the later-sorting one first,
    // kind after kind in TypeScript's order. The clocks tide and dusk come again in other factions than their
    // first, in the order their factions and then each faction's clocks are listed.
    @Test
    fun `every kind of thing is checked`() {
        // Given
        val options = arrayOf(effects(goto("hall")), effects(goto("attic")))
        val expected = listOf(
            listOf("cellar", "cellar", "attic").map { Duplicate.Scene(sceneId(it)) },
            listOf("finch", "finch", "crow").map { Duplicate.Npc(npcId(it)) },
            listOf("tide", "tide", "dusk").map { Duplicate.Clock(clockId(it)) },
            listOf("sea", "sea", "moon").map { Duplicate.Faction(Faction.Id(slug(it))) },
            listOf("well", "well", "knock").map { Duplicate.Secret(secretId(it)) },
            listOf("mob", "mob", "ghost").map { Duplicate.Encounter(Encounter.Id(it)) },
            listOf("weather", "weather", "mood").map { Duplicate.Variant(variantId(it)) },
            listOf("third", "third", "second").map { Duplicate.Beat(beatId(it)) },
        ).flatten()

        // When
        val actual = findings(
            adventure(
                scenes = listOf(
                    scene("hall", choice(goto("attic")), choice(goto("cellar"))),
                    scene("cellar"), scene("attic"), scene("cellar"), scene("cellar"), scene("attic"),
                ),
                npcs = listOf("hale", "finch", "crow", "finch", "finch", "crow").map { npc(it) },
                factions = listOf(
                    faction("house", clock("dread"), clock("tide")), faction("sea", clock("dusk")), faction("moon"),
                    faction("sea", clock("tide")), faction("sea"), faction("moon", clock("tide"), clock("dusk")),
                ),
                secrets =
                    listOf("letter", "well", "knock", "well", "well", "knock").map { secret(it, "hall", "attic") },
                encounters = listOf("rats", "mob", "ghost", "mob", "mob", "ghost").map { encounter(it) },
                variants =
                    listOf("omen", "weather", "mood", "weather", "weather", "mood").map { variant(it, *options) },
                beats = listOf("first", "third", "second", "third", "third", "second").map { beat(it, "attic") },
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    // "one id for one of each kind" row, the accepted neighbour of the refused rows above: an id is taken among
    // its own kind only, so the one id "hall" names a scene, an NPC, a faction, a clock, a secret, an encounter, a
    // variant and a beat.
    @Test
    fun `things of different kinds may share an id`() {
        // Given
        val expected: List<Finding>? = null

        // When
        val actual = findings(
            adventure(
                npcs = listOf(npc("hall")),
                factions = listOf(faction("hall", clock("hall"))),
                secrets = listOf(secret("hall", "hall", "hall")),
                encounters = listOf(encounter("hall")),
                variants = listOf(variant("hall", effects(goto("hall")), effects(goto("attic")))),
                beats = listOf(beat("hall", "hall")),
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    // A finding is read by whoever wrote the adventure, so each kind of id prints as the slug they wrote.
    @Test
    fun `a finding prints the id as it was written`() {
        // Given
        val expected = listOf(
            "Scene(id=attic)", "Npc(id=finch)", "Clock(id=tide)", "Faction(id=sea)", "Secret(id=well)",
            "Encounter(id=mob)", "Variant(id=weather)", "Beat(id=third)",
        )

        // When
        val actual = listOf(
            Duplicate.Scene(sceneId("attic")), Duplicate.Npc(npcId("finch")), Duplicate.Clock(clockId("tide")),
            Duplicate.Faction(Faction.Id(slug("sea"))), Duplicate.Secret(secretId("well")),
            Duplicate.Encounter(Encounter.Id("mob")), Duplicate.Variant(variantId("weather")),
            Duplicate.Beat(beatId("third")),
        ).map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
