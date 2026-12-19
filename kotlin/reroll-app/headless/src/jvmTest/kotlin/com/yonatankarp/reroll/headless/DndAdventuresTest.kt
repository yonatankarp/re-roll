// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as it ships opens under D&D, its rules put together from the run's content, and shows its runs in
// the words that content gives: the classes by their names, and a pregen's hero by the name the pregen plays it as.
// Content the rules cannot play is refused, for what keeps it from playing.
class DndAdventuresTest {
    private fun aGoblinAmbush(): Session =
        when (val started = StartRunService(dndAdventures(repository, listOf(DND_PLUGINS)), NumberedSeeds("bot"), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
            is Started.Playing -> started.session
            is Started.Refused -> error("Refused: ${started.issues}")
        }

    @Test
    fun `the choice of character is worded in the names the content gives`() {
        // Given
        val expected = listOf(
            "srd52:pregen/cleric" to "Human Cleric", "srd52:pregen/fighter" to "Human Fighter",
            "srd52:pregen/rogue" to "Human Rogue", "srd52:pregen/wizard" to "Human Wizard",
            "ready:srd52:class/barbarian" to "Ready hero: Barbarian", "ready:srd52:class/bard" to "Ready hero: Bard",
            "ready:srd52:class/cleric" to "Ready hero: Cleric", "ready:srd52:class/druid" to "Ready hero: Druid",
            "ready:srd52:class/fighter" to "Ready hero: Fighter", "ready:srd52:class/monk" to "Ready hero: Monk",
            "ready:srd52:class/paladin" to "Ready hero: Paladin", "ready:srd52:class/ranger" to "Ready hero: Ranger",
            "ready:srd52:class/rogue" to "Ready hero: Rogue", "ready:srd52:class/sorcerer" to "Ready hero: Sorcerer",
            "ready:srd52:class/warlock" to "Ready hero: Warlock", "ready:srd52:class/wizard" to "Ready hero: Wizard",
            "build" to "Build a hero yourself",
        )

        // When
        val actual = aGoblinAmbush().choices.flatMap { it.choices }.map { it.option.value to it.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard chosen is shown as the hero its pregen plays`() {
        // Given
        val session = aGoblinAmbush()
        val expected = "Corin Vale"

        // When
        val actual = when (val answered = session.answer(Option.Id("srd52:pregen/wizard"))) {
            is Answered.Next -> answered.session.party.first().title
            is Answered.Refused -> answered.reason.toString()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that brings no hero to play is refused for it`() {
        // Given
        val storage = anAdventureWithNoRules()
        val expected = listOf(Issue("a", null, "there is no pregen to choose and nothing to make a hero from"))

        // When
        val actual = when (val opened = dndAdventures(storage, listOf(DND_PLUGINS)).open(PluginId.of("a"))) {
            is Opened.Refused -> opened.issues
            is Opened.Ready -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }
}

/** A storage holding one D&D adventure, a, of a single scene, which requires no rules, so no pregen comes with it. */
private fun anAdventureWithNoRules(): Path {
    val storage = Files.createTempDirectory("storage").toRealPath()
    val adventure = storage.resolve("$DND_PLUGINS/adventures/a").createDirectories()
    adventure.resolve("plugin.yaml").writeText(
        "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n",
    )
    adventure.resolve("adventure.yaml").writeText("title: A\nstartScene: start\n")
    adventure.resolve("scenes.yaml").writeText("- { id: start, text: S }\n")
    return storage
}
