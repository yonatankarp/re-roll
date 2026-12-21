// A test reads a session's choices by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.TryChoiceService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun to(label: String, scene: String) = "    - label: $label\n      effects:\n        - { kind: goto, scene: $scene }\n"

private fun scene(id: String, vararg choices: String) =
    "- id: $id\n  text: The $id.\n" + if (choices.isEmpty()) "" else "  choices:\n" + choices.joinToString("")

// The d6 rules beside three small adventures, each the shape one of the bot's promises is about.
private fun fixtures(): Path {
    val storage = createTempDirectory("fixtures")
    repository.resolve("$D6_PACKS/rules").toFile().copyRecursively(storage.resolve("packs/rules").toFile())
    val adventures = mapOf(
        "fork" to scene("start", to("End", "fell"), to("Go", "road")) + scene("road", to("On", "home")) + scene("fell") + scene("home"),
        "all-end" to scene("start", to("One", "fell"), to("Two", "home")) + scene("fell") + scene("home"),
        "loop" to scene("start", to("End", "fell"), to("Again", "start")) + scene("fell"),
    )
    for ((id, scenes) in adventures) {
        val folder = storage.resolve("packs/adventures/$id").createDirectories()
        folder.resolve("plugin.yaml").writeText(
            "id: $id\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\n" +
                "requires:\n  - { plugin: d6-override, version: ^1 }\ndistribution: shipped\n",
        )
        folder.resolve("adventure.yaml").writeText("title: $id\nstartScene: start\n")
        folder.resolve("scenes.yaml").writeText(scenes)
    }
    return storage
}

class TrialOnFixturesTest {
    private val content = d6Adventures(fixtures(), listOf("packs"))

    private fun report(adventure: String, vararg flags: String): List<String> {
        val out = mutableListOf<String>()
        val code = botCommandLine(content).run(listOf("50", adventure, *flags), out::add) {}
        assertEquals(0, code, "$out")
        return out
    }

    @Test
    fun `a trial tells an ending from going on, and a refused answer from both`() {
        val started = StartRunService(content, NumberedSeeds("trial"), autosave = null)(PluginId.parse("fork")!!, emptyMap())
        val session = (started as Started.Playing).session
        val (end, go) = session.pending!!.options.map { it.id }

        assertEquals(Trial.Ends, TryChoiceService(session, end))
        assertEquals(Trial.GoesOn, TryChoiceService(session, go))
        assertEquals(Trial.Rejected, TryChoiceService(session, Option.Id("no-such-choice")))
        assertEquals(1, session.inputs.size)
    }

    @Test
    fun `the bot takes an ending beside a way on only without the flag`() {
        assertTrue("  Final scenes: {\"home\":50}" in report("fork", "--avoid-endings"))
        assertTrue(report("fork").any { "\"fell\"" in it })
    }

    @Test
    fun `the bot takes an ending where every choice is one, and leaves a loop by it`() {
        assertTrue("  Failures: 0" in report("all-end", "--avoid-endings"))
        assertTrue("  Final scenes: {\"fell\":50}" in report("loop", "--avoid-endings"))
    }
}
