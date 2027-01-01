// A test walks a session by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.TryChoiceService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AvoidEndingsOnDndTest {
    private val content = dndAdventures(repository, listOf(DND_PLUGINS))

    // A run played as the bot picks, its every option tried five times before each answer if asked.
    private fun walked(prefix: String, trials: Boolean): Session {
        val started = StartRunService(content, NumberedSeeds(prefix), autosave = null)(PluginId.parse("goblin-ambush")!!, emptyMap())
        var session = (started as Started.Playing).session
        val dice = SeededDice(RngState.fromSeed("$prefix:walk"))
        val tactics = SeededDice(RngState.fromSeed("$prefix:tactics"))
        repeat(300) {
            val decision = session.pending ?: return session
            val choices = decision.options.filter { option -> session.rests.none { it.option == option.id } && session.actions.none { it.option == option.id } }
            val suggested = session.suggested(tactics)
            if (trials) {
                repeat(5) {
                    val tried = choices.map { TryChoiceService(session, it.id) }
                    // A decision the tactics answer is the rule system's, which is never tried, so never filtered.
                    if (suggested != null) tried.forEach { assertNull(it) }
                }
            }
            session = (session.answer(suggested ?: choices[dice.below(choices.size)].id) as Answered.Next).session
        }
        return session
    }

    @Test
    fun `trials leave the run, its dice and its fights as they were, and it replays the same`() {
        for (prefix in listOf("a", "b", "c")) {
            val plain = walked(prefix, trials = false)
            val tried = walked(prefix, trials = true)

            assertEquals(plain.inputs, tried.inputs)
            assertEquals(plain.rolls, tried.rolls)
            assertEquals(plain.story, tried.story)
            assertTrue((tried.replayed() as Replayed.Again).same)
        }
    }

    @Test
    fun `the command line takes every flag together, and the same seeds report the same twice`() {
        fun ran(): Pair<Int, List<String>> {
            val out = mutableListOf<String>()
            val code = botCommandLine(content)
                .run(listOf("3", "goblin-ambush", "--avoid-endings", "--smart", "--rests", "--difficulty=normal"), out::add) {}
            return code to out
        }
        val first = ran()

        assertEquals(0, first.first)
        assertEquals("goblin-ambush: 3 runs", first.second.first())
        assertEquals(first, ran())
    }
}
