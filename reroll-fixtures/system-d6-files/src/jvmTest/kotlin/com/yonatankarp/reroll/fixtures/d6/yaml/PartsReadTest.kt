// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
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

// The run of the adventure a in this storage from [seed] once its choice L is taken.
private fun Path.afterL(seed: String): Session {
    val table = when (val opened = d6Adventures(this, "plugins").open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
    return when (val answered = table.start(Seed(seed), emptyMap()).answer(Option.Id("0"))) {
        is Answered.Next -> answered.session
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

// The adventure a whose choice L gains the most luck an amount may be, then offers G, open only to the player with
// that much luck, and N.
private fun gainingTheMost(): Path = anAdventure(
    mapOf(
        "scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - label: L\n      effects:\n" +
            "        - { kind: system, effect: \"d6:gainLuck\", args: { amount: 2147483647 } }\n" +
            "        - { kind: goto, scene: mid }\n- id: mid\n  text: M\n  choices:\n    - label: G\n" +
            "      when: { kind: system, predicate: \"d6:hasLuck\", args: { atLeast: 2147483647 } }\n" +
            "      effects: [{ kind: goto, scene: end }]\n    - label: N\n      effects: [{ kind: goto, scene: end }]\n" +
            "- { id: end, text: E }\n",
    ),
)

// What d6 reads of its parts of an adventure is what is written.
class PartsReadTest {
    @Test
    fun `luck is gained by the amount written`() {
        // Given
        val amounts = listOf("3" to 3, "0o5" to 5, "0o12" to 10, "0x10" to 16, "2147483647" to Int.MAX_VALUE)
        val expected = amounts.map { (_, amount) ->
            listOf(Effects(listOf(StoryEffect.System(GainLuck(amount)), StoryEffect.Goto(scene("end")))))
        }

        // When
        val actual = amounts.map { (written, _) -> gainingLuck("{ amount: $written }").choiceL().branches }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked for as much luck as written`() {
        // Given
        val written = listOf("3", "0x3", "0o3")
        val expected = written.map { false to listOf(HasLuck(3)) }

        // When
        val actual = written.map {
            val luck = AskedLuck(2)
            val adventure = askingLuck("{ atLeast: $it }").adventure()
            adventure.scene(scene("start")).choices.single().isOpen(adventure.begin(), luck) to luck.asked
        }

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
        val actual = seeds.map { aCheckOf("low").afterL(it).scene } to seeds.map { aCheckOf("high").afterL(it).scene }

        // Then
        assertEquals(expected, actual)
    }

    // From most of these seeds the player starts with luck, so gaining the most an amount may be counts past it.
    @Test
    fun `luck gained past the most an amount may be still opens a choice asking for the most`() {
        // Given
        val seeds = listOf("1", "2", "3", "4", "5", "6")
        val expected = seeds.map { listOf("G", "N") }

        // When
        val actual = seeds.map { seed -> gainingTheMost().afterL(seed).pending?.options?.map { it.label } }

        // Then
        assertEquals(expected, actual)
    }
}
