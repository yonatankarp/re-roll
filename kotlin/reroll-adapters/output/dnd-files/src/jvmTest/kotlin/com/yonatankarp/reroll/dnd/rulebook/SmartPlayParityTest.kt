package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.yaml.content
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.start
import com.yonatankarp.reroll.run.turn.step
import com.yonatankarp.reroll.yaml.content.Content
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The repository, whose `plugins` hold the goblin ambush and the SRD 5.2 as they ship. */
private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** The goblin ambush as it ships, under the D&D rules, read once. */
private val goblinAmbush by lazy {
    val read = repository.content(adventure = "goblin-ambush") as Content.Read
    val adventure = requireNotNull(read.adventures[PluginId.of("goblin-ambush")]) { "No goblin ambush" }
    val rulebook = (assembled(read.entries, adventure) as Assembled.Built).rulebook
    DndSystem(rulebook).let { it to Game(it, adventure) }
}

// The character choice as the recorded runs drew it: the pregens, then making a new character, then the ready heroes.
private const val CHOOSE_CHARACTER = "dnd5.5e:chooseCharacter"

// A decision the rules' tactics answer, whose options the recorded runs don't hold alike.
private fun tactical(decision: String) =
    decision.startsWith("dnd5.5e:") && decision != CHOOSE_CHARACTER && !decision.startsWith("dnd5.5e:shop")

private fun RngState.words() = listOf(a, b, c, d).joinToString(",") { it.toUInt().toString() }

/**
 * The smart run of [seed] at [difficulty], digested: its dice as it starts, each decision with the options drawn among
 * (none at a tactical one), the answer and the dice after it, and how it ended; or null when it draws a new character,
 * which these runs don't make. The bot's picks come from dice of its own, seeded from the run's seed; a scene's rests
 * and what the sheet lets the player do between its choices are never drawn.
 */
private fun smartRun(seed: String, difficulty: String): String? {
    val (system, game) = goblinAmbush
    val dice = SeededDice(RngState.fromSeed("$seed:bot"))
    val turn = game.start(Seed(seed), Input.Start(mapOf(SystemSetting.Id("difficulty") to Option.Id(difficulty))))
    var state = turn.state
    var pending = turn.pending
    val lines = mutableListOf("# ${state.dice.words()}")
    var answered = 0
    while (answered < 5000) {
        val asked = pending ?: break
        val (decision, drawn) = when (asked) {
            is Pending.OfStory ->
                asked.decision to asked.decision.options.filter { it.id !in asked.rests && it.id !in asked.actions }
            is Pending.OfSystem -> asked.decision to asked.decision.options
        }
        val suggested = (asked as? Pending.OfSystem)?.let { system.tactical(it.decision, state.system, dice) }
        val id = when {
            suggested != null -> suggested
            decision.id == CHOOSE_CHARACTER -> {
                val pregens = drawn.count { it.id.value.startsWith("srd52:pregen/") }
                val draw = dice.below(drawn.size + 1)
                if (draw == pregens) return null
                drawn[if (draw < pregens) draw else draw - 1].id
            }
            else -> drawn[dice.below(drawn.size)].id
        }
        val taken = game.step(state, Input.Answer(decision.id, id)) as Step.Taken
        state = taken.turn.state
        pending = taken.turn.pending
        val options = if (tactical(decision.id)) "" else drawn.joinToString(" ") { it.id.value }
        lines += "${decision.id} | $options | ${id.value} | ${state.dice.words()}"
        answered++
    }
    val ended = if (pending != null) "tooLong" else state.story.ended.toString().lowercase()
    lines += "= $ended ${state.story.scene ?: "none"}"
    val digest = MessageDigest.getInstance("SHA-256").digest(lines.joinToString("\n").toByteArray())
    return digest.joinToString("") { "%02x".format(it) }.take(16)
}

// The recorded smart runs at [difficulty], each seed's digest.
private fun recorded(difficulty: String): Map<String, String> =
    requireNotNull(object {}.javaClass.getResource("/smart-play/goblin-ambush-$difficulty.txt")) { "No runs" }
        .readText().lines().filter { it.isNotBlank() }.associate { it.substringBefore(' ') to it.substringAfter(' ') }

// The seeds of two hundred smart runs from bot-0 at [difficulty] that play as recorded, step for step.
private fun alike(difficulty: String): Set<Int> {
    val recorded = recorded(difficulty)
    return (0 until 200).filter { recorded["bot-$it"] == smartRun("bot-$it", difficulty) }.toSet()
}

private fun seeds(numbers: String) = numbers.trim().split(Regex("\\s+")).map(String::toInt).toSet()

// The smart bot's runs of the goblin ambush from bot-0, against smart runs recorded on the same seeds with the
// character drawn as they drew it: the seeds that play alike, decision for decision, dice for dice, to the same end.
class SmartPlayParityTest {
    @Test
    fun `smart runs on story play as recorded on these 133 seeds`() {
        // Given
        val expected = seeds(
            """
            4 5 6 7 8 9 11 12 13 14 15 16 17 18 20 22 23 24 25 26 27 28 29 30 34 35 36 37 38 39 40 41 42 43 44 45 46 47 48
            49 50 51 52 53 54 55 56 57 58 59 60 65 66 68 69 70 72 73 74 76 77 78 83 84 85 86 87 89 91 92 93 95 97 101 103
            108 109 110 111 112 113 114 116 117 119 120 121 122 123 124 127 130 132 134 135 136 137 141 143 145 147 148
            149 150 151 152 154 157 158 160 161 164 165 166 168 169 170 171 172 173 175 177 178 179 182 183 185 188 189
            190 191 195 197
            """,
        )

        // When
        val actual = alike("story")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `smart runs on normal play as recorded on these 131 seeds`() {
        // Given
        val expected = seeds(
            """
            4 5 6 7 8 9 11 12 13 14 15 16 17 18 20 22 24 25 26 27 28 29 30 34 35 36 37 38 39 40 41 42 43 44 45 47 48 49 50
            51 52 53 54 55 56 57 58 59 60 65 66 68 69 70 72 73 74 76 77 78 84 85 86 87 89 91 92 93 95 97 101 103 108 109
            110 111 112 113 114 116 117 119 120 121 122 123 124 127 130 132 134 135 136 137 141 143 145 147 148 149 150
            151 152 154 157 158 160 161 162 164 165 166 168 169 170 171 173 175 177 178 179 182 183 185 186 188 189 190
            191 195 197
            """,
        )

        // When
        val actual = alike("normal")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `smart runs on hard play as recorded on these 129 seeds`() {
        // Given
        val expected = seeds(
            """
            0 4 5 6 7 8 9 11 12 13 14 15 16 17 18 20 22 24 25 26 27 28 29 30 34 35 36 37 38 39 40 41 42 43 44 45 46 47 48 49
            50 51 52 53 54 56 57 58 59 65 66 68 69 70 72 73 74 76 77 78 83 84 85 86 87 89 91 92 93 95 101 103 108 109 110
            111 112 113 114 116 117 119 120 121 122 123 124 127 130 132 134 135 136 137 141 143 145 147 148 149 150 152
            154 157 158 160 161 162 164 165 166 168 169 170 171 172 173 175 177 178 179 182 183 185 188 189 190 191 195
            """,
        )

        // When
        val actual = alike("hard")

        // Then
        assertEquals(expected, actual)
    }
}
