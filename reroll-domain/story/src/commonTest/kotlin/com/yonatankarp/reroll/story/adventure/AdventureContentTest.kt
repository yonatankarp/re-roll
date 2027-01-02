package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.Lure
import com.yonatankarp.reroll.story.fixtures.Trail
import com.yonatankarp.reroll.story.fixtures.caravan
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.foe
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.lure
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import kotlin.test.Test
import kotlin.test.assertEquals

class AdventureContentTest {
    // The caravan names a foe wherever an adventure can, and each is listed as often as it is named: the foes of
    // each encounter as listed (the bandits', the wolves', the ambush's); then what its own effects lure, at the
    // alarm's two thresholds, in the guard's and the cargo's options, and after the bandits (won, fled), the wolves
    // (won, fled: the same pup both times) and the ambush (won, lost, fled); then who the guide, the porter and the
    // rival are, the cook being nobody the rules know; then what the choices lure, scene by scene and choice by
    // choice, the inn's one way on listed twice, a check's results in the order written, and the three foes of one
    // lure in the order it calls them, the hawk twice.
    @Test
    fun `an adventure names the rule systems content in the order it comes to it`() {
        // Given
        val caravan = caravan()
        val expected = listOf(
            "bandit", "chief", "wolf", "bandit",
            "scout", "chief", "sentry", "rat", "crow", "hound", "pup", "pup", "raven", "vulture", "fox", "scout",
            "guide", "guide", "rival",
            "cat", "cat", "mule", "jackal", "vulture", "hawk", "jackal", "hawk", "hound",
        ).map(::foe)

        // When
        val actual = caravan.references

        // Then
        assertEquals(expected, actual)
    }

    // At the gate the party follows a wolf's tracks, and catching up lures a hawk: the check's wolf comes before what
    // its results lure.
    @Test
    fun `an adventure names what a scenes check names before what its results name`() {
        // Given
        val followed = effects(lure("hawk"), goto("gate"))
        val lost = effects<Lure>(goto("gate"))
        val results = mapOf(Outcomes.Name("hit") to followed, Outcomes.Name("mixed") to lost, Outcomes.Name("miss") to lost)
        val gate = Scene<Lure, Nothing, Trail>(
            sceneId("gate"), "The gate.", emptyList(),
            listOf(Choice.Check(null, "Follow the tracks", null, Trail(foe("wolf")), results)),
        )
        val expected = listOf("wolf", "hawk").map(::foe)

        // When
        val result = Adventure.of<Lure, Nothing, Trail, D6Encounter>(
            D6, sceneId("gate"), emptyMap(), listOf(gate), emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList<Beat<Nothing>>(), emptyList(), Party(),
        )
        val actual = when (result) {
            is AdventureResult.Refused -> result.references
            is AdventureResult.Built -> result.adventure.references
        }

        // Then
        assertEquals(expected, actual)
    }

    // The gate's one way on lures a jackal and a hawk to a scene the adventure has none of; the pack is wolves, and
    // the guide is who the rules say.
    @Test
    fun `an adventure that does not hold together names the rule systems content all the same`() {
        // Given
        val gate = Scene<Lure, Nothing, D6Check>(
            sceneId("gate"), "The gate.", emptyList(),
            listOf(Choice.Direct(null, "Set out", null, effects(lure("jackal", "hawk"), goto("nowhere")))),
        )
        val pack = EncounterOutcomes<Lure, D6Encounter>(D6Encounter(Encounter.Id("pack"), listOf(foe("wolf"))), null, null, null)
        val guide = Npc(npcId("guide"), 0, emptyList(), foe("guide"), name = "Someone", pronouns = "they/them", motive = "To get by.")
        val expected = listOf("wolf", "guide", "jackal", "hawk").map(::foe)

        // When
        val result = Adventure.of<Lure, Nothing, D6Check, D6Encounter>(
            D6, sceneId("gate"), emptyMap(), listOf(gate), listOf(guide), emptyList(), emptyList(), emptyList(),
            emptyList<Beat<Nothing>>(), listOf(pack), Party(),
        )
        val actual = when (result) {
            is AdventureResult.Refused -> result.references
            is AdventureResult.Built -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }
}
