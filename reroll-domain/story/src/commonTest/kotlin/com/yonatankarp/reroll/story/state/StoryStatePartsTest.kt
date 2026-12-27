package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.busy
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.flagId
import com.yonatankarp.reroll.story.fixtures.npcId
import com.yonatankarp.reroll.story.fixtures.resourceId
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A story written down part by part and built again from its parts, as a save keeps one. The busy story: the hall
// visited twice and the attic once, ending in the hall, the lamp lit, the dread at 2, the crow at 5 and the others
// as they began, the oil at 1, the knock out, the toll fired, and the last fight fled.
class StoryStatePartsTest {
    private fun theBusyStoryBuilt(
        visits: Map<Scene.Id, Int> = mapOf(sceneId("hall") to 2, sceneId("attic") to 1),
        clocks: Map<Clock.Id, Int> = mapOf(clockId("dread") to 2),
        resources: Map<ResourceId, Int> = mapOf(resourceId("gold") to 0, resourceId("food") to 2, resourceId("oil") to 1),
    ) = StoryState(
        sceneId("hall"), visits, mapOf(flagId("lit") to true), clocks,
        mapOf(npcId("hale") to 2, npcId("finch") to -1, npcId("crow") to 5), resources, setOf(secretId("knock")),
        setOf(beatId("toll")), Encounter.Outcome.Flee, null,
    )

    @Test
    fun `a story built from the parts of one played stands where it stood`() {
        // Given
        val expected = busy()

        // When
        val actual = theBusyStoryBuilt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story read part by part gives each part as it was played`() {
        // Given
        val story = busy()
        val expected = listOf(
            sceneId("hall"), mapOf(sceneId("hall") to 2, sceneId("attic") to 1), mapOf(flagId("lit") to true),
            mapOf(clockId("dread") to 2), mapOf(npcId("hale") to 2, npcId("finch") to -1, npcId("crow") to 5),
            mapOf(resourceId("gold") to 0, resourceId("food") to 2, resourceId("oil") to 1), setOf(secretId("knock")),
            setOf(beatId("toll")), Encounter.Outcome.Flee, null,
        )

        // When
        val actual = listOf(
            story.scene, story.visits, story.flags, story.clocks, story.attitudes, story.resources, story.revealed,
            story.fired, story.lastEncounter, story.ended,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story built from parts keeps them when the callers collections change`() {
        // Given
        val visits = mutableMapOf(sceneId("hall") to 2, sceneId("attic") to 1)
        val flags = mutableMapOf(flagId("lit") to true)
        val clocks = mutableMapOf(clockId("dread") to 2)
        val attitudes = mutableMapOf(npcId("hale") to 2, npcId("finch") to -1, npcId("crow") to 5)
        val resources = mutableMapOf(resourceId("gold") to 0, resourceId("food") to 2, resourceId("oil") to 1)
        val revealed = mutableSetOf(secretId("knock"))
        val fired = mutableSetOf(beatId("toll"))
        val built = StoryState(
            sceneId("hall"), visits, flags, clocks, attitudes, resources, revealed, fired, Encounter.Outcome.Flee, null,
        )
        val expected = busy()

        // When
        visits[sceneId("cellar")] = 4
        flags[flagId("dark")] = true
        clocks[clockId("dawn")] = 1
        attitudes[npcId("wren")] = 3
        resources[resourceId("salt")] = 2
        revealed += secretId("bell")
        fired += beatId("dawn")
        val actual = built

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story built from parts carries on from them as the played one does`() {
        // Given
        val expected = busy().apply(beatFired("dawn"))

        // When
        val actual = theBusyStoryBuilt().apply(beatFired("dawn"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story cannot be built with a scene visited no times`() {
        // Given
        val expected = "Scene attic can't have been visited 0 times"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            theBusyStoryBuilt(visits = mapOf(sceneId("hall") to 2, sceneId("attic") to 0))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story cannot be built with a clock that stands at nothing`() {
        // Given
        val expected = "Clock dread can't stand at 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            theBusyStoryBuilt(clocks = mapOf(clockId("dread") to 0))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story cannot be built with the party owing a resource`() {
        // Given
        val expected = "The party can't owe: resource oil can't be at -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            theBusyStoryBuilt(resources = mapOf(resourceId("food") to 2, resourceId("oil") to -1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    // The least each part may hold: one visit, a clock at 1, and nothing of a resource.
    @Test
    fun `a story can be built with a scene visited once a clock at one and none of a resource`() {
        // Given
        val expected = listOf(mapOf(sceneId("hall") to 1), mapOf(clockId("dread") to 1), mapOf(resourceId("oil") to 0))

        // When
        val built = theBusyStoryBuilt(
            visits = mapOf(sceneId("hall") to 1),
            clocks = mapOf(clockId("dread") to 1),
            resources = mapOf(resourceId("oil") to 0),
        )
        val actual = listOf(built.visits, built.clocks, built.resources)

        // Then
        assertEquals(expected, actual)
    }
}
