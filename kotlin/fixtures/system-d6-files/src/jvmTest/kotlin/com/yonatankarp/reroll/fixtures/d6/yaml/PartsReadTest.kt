package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private fun scene(name: String) = Scene.Id(requireNotNull(Slug.parse(name)))

// The adventure a in this storage, as d6 read it.
private fun Path.adventure() = D6Tables().also { d6Adventures(this, "plugins", tables = it).open(PluginId.of("a")) }
    .adventures.single()

// The choice L of the adventure a in this storage, as d6 read it.
private fun Path.choiceL() = adventure().scene(scene("start")).choices.single()

// The scene the story of the adventure a in this storage comes to when its choice L is taken in a run from [seed].
private fun Path.afterL(seed: String): String? {
    val table = when (val opened = d6Adventures(this, "plugins").open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
    return when (val answered = table.start(Seed(seed), emptyMap()).answer(Option.Id("0"))) {
        is Answered.Next -> answered.session.scene
        is Answered.Refused -> error("Refused: ${answered.reason.said}")
    }
}

// The adventure a whose choice L asks d6 for a check of [risk]: a hit reads H, a mixed result M, and a miss X.
private fun aCheckOf(risk: String): Path = anAdventure(
    mapOf(
        "scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - label: L\n      check: { risk: $risk }\n" +
            "      results:\n        hit: [{ kind: goto, scene: hit }]\n        mixed: [{ kind: goto, scene: mixed }]\n" +
            "        miss: [{ kind: goto, scene: miss }]\n- { id: hit, text: H }\n- { id: mixed, text: M }\n" +
            "- { id: miss, text: X }\n",
    ),
)

// What d6 reads of its parts of an adventure is what is written.
class PartsReadTest {
    @Test
    fun `luck is gained by the amount written`() {
        // Given
        val amounts = listOf(3, Int.MAX_VALUE)
        val expected = amounts.map { listOf(Effects(listOf(StoryEffect.System(GainLuck(it)), StoryEffect.Goto(scene("end"))))) }

        // When
        val actual = amounts.map { gainingLuck("{ amount: $it }").choiceL().branches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked for as much luck as written`() {
        // Given
        val luck = AskedLuck(2)
        val adventure = askingLuck("{ atLeast: 3 }").adventure()
        val expected = false to listOf(HasLuck(3))

        // When
        val actual = adventure.scene(scene("start")).choices.single().isOpen(adventure.begin(), luck) to luck.asked

        // Then
        assertEquals(expected, actual)
    }

    // A high risk takes one from the roll: from these seeds a low risk hits, is mixed and hits, a high one is mixed,
    // misses and hits.
    @Test
    fun `a check is rolled at the risk written`() {
        // Given
        val seeds = listOf("seed-0", "seed-3", "seed-4")
        val expected = listOf("H", "M", "H") to listOf("M", "X", "H")

        // When
        val actual = seeds.map { aCheckOf("low").afterL(it) } to seeds.map { aCheckOf("high").afterL(it) }

        // Then
        assertEquals(expected, actual)
    }
}
