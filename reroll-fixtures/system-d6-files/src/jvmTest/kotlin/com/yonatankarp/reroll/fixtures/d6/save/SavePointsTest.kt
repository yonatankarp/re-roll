// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.fixtures.d6.save

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.fixtures.d6.yaml.PACKS
import com.yonatankarp.reroll.fixtures.d6.yaml.Screen
import com.yonatankarp.reroll.fixtures.d6.yaml.d6Adventures
import com.yonatankarp.reroll.fixtures.d6.yaml.repository
import com.yonatankarp.reroll.fixtures.d6.yaml.screen
import com.yonatankarp.reroll.fixtures.d6.yaml.shippedTable
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

// Runs of the d6 packs as they ship, saved to a file at every point, loaded from it at a table the packs open anew,
// and played on: each shows the screens, and ends with the log, of the run that never stopped.
class SavePointsTest {
    private val store = FileSaveStore(Files.createTempDirectory("saves"))
    private val save = SaveRunService(store)
    private val load = LoadRunService(d6Adventures(repository, PACKS), store)

    private fun Session.answered(option: String): Session = when (val answered = answer(Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("The answer $option was refused: ${answered.reason.said}")
    }

    private fun loaded(adventure: String, name: String): Session =
        when (val restored = load(SaveName(PluginId.of(adventure), name))) {
            is Restored.Playing -> restored.session
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
        }

    // What is seen after each answer still to give from a session, and the log the last one ends with, as saved.
    private fun Session.playedOn(answers: List<String>): Pair<List<Screen>, String> {
        val sessions = answers.runningFold(this) { session, answer -> session.answered(answer) }
        return sessions.drop(1).map { it.screen } to sessions.last().saved().text
    }

    // Each session of a run of [adventure] from [seed], the start first, then each of [answers] given in turn.
    private fun played(adventure: String, seed: String, answers: List<String>): List<Session> =
        answers.runningFold(shippedTable(adventure).start(Seed(seed), emptyMap())) { session, answer -> session.answered(answer) }

    // From each session of a run, what playing on with the answers it had still to give shows and ends with.
    private fun List<Session>.playedOnFromEach(answers: List<String>) = indices.map { this[it].playedOn(answers.drop(it)) }

    // Each session of a run of [adventure] saved, loaded, and played on with the answers it had still to give.
    private fun List<Session>.loadedAndPlayedOnFromEach(adventure: String, answers: List<String>) = indices.map { point ->
        save(this[point], "point $point")
        loaded(adventure, "point $point").playedOn(answers.drop(point))
    }

    @Test
    fun `the goblin ambush saved at each point of a fight with a cost to pay plays on as it went`() {
        // Given
        val answers = listOf("0", "takeTime", "spendLuck", "0")
        val run = played("goblin-ambush", "bot-4", answers)
        val expected = run.playedOnFromEach(answers)

        // When
        val actual = run.loadedAndPlayedOnFromEach("goblin-ambush", answers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin ambush saved at each point of a turn back to the village plays on as it went`() {
        // Given
        val answers = listOf("1")
        val run = played("goblin-ambush", "bot-0", answers)
        val expected = run.playedOnFromEach(answers)

        // When
        val actual = run.loadedAndPlayedOnFromEach("goblin-ambush", answers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house saved at each point of two ways through plays on as each went`() {
        // Given
        val ways = listOf(listOf("0", "0", "0"), listOf("1", "0"))
        val runs = ways.map { played("haunted-house", "bot-3", it) }
        val expected = runs.zip(ways) { run, answers -> run.playedOnFromEach(answers) }

        // When
        val actual = runs.zip(ways) { run, answers -> run.loadedAndPlayedOnFromEach("haunted-house", answers) }

        // Then
        assertEquals(expected, actual)
    }
}
