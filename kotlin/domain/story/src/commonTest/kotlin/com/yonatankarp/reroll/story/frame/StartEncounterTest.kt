package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.d6Encounter
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounterStarted
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.toldEnded
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.testing.d6.D6Frame
import com.yonatankarp.reroll.testing.d6.LuckChanged
import kotlin.test.Test
import kotlin.test.assertEquals

private val AFTER = listOf(setFlag("after"), setFlag("later"))
private val NOTHING = emptyList<StoryEffect<Nothing>>()

/**
 * One encounter started where a story of the ford stands, with the player's luck: what the rule system is told
 * the adventure has planned, and whether the story waits for the end to have its own say ([waits]).
 */
private class Started(
    val encounter: String,
    val story: String,
    val luck: Int?,
    val options: Encounter.Options,
    val waits: Boolean,
) {
    val name = "$encounter @ $story, luck $luck"

    /** The d6 system's part: the encounter has started, and its first round is against the one foe. */
    val made = Made(
        listOf(encounterStarted(encounter)),
        listOf(Wanted.Run(D6Frame.Round(Encounter.Id(encounter), d6Encounter(encounter, foe = encounter).foes))),
    )
}

private fun started(
    encounter: String,
    story: String,
    luck: Int?,
    canFlee: Boolean,
    standOffWins: Boolean,
    defeatContinues: Boolean,
    waits: Boolean,
) = Started(encounter, story, luck, Encounter.Options(canFlee, standOffWins, defeatContinues), waits)

// Starting each encounter of the ford. The rats have nothing planned,
// the keeper a victory, the wolves a defeat, the ghost a flight, the mob all three.
private val STARTED = listOf(
    // <started>
    started("rats", "nowhere", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = false),
    started("rats", "on the bank", null, canFlee = true, standOffWins = true, defeatContinues = false, waits = true),
    started("rats", "shut in", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = false),
    started("rats", "shut in", 0, canFlee = false, standOffWins = false, defeatContinues = false, waits = false),
    started("rats", "shut in", 1, canFlee = true, standOffWins = true, defeatContinues = false, waits = true),
    started(
        "rats", "on the far bank", null, canFlee = true, standOffWins = true, defeatContinues = false, waits = true,
    ),
    started("rats", "on the road", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = false),
    started("keeper", "nowhere", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = true),
    started("keeper", "on the bank", null, canFlee = true, standOffWins = true, defeatContinues = false, waits = true),
    started("keeper", "shut in", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = true),
    started("keeper", "shut in", 0, canFlee = false, standOffWins = false, defeatContinues = false, waits = true),
    started("keeper", "shut in", 1, canFlee = true, standOffWins = true, defeatContinues = false, waits = true),
    started(
        "keeper", "on the far bank", null, canFlee = true, standOffWins = true, defeatContinues = false, waits = true,
    ),
    started(
        "keeper", "on the road", null, canFlee = false, standOffWins = false, defeatContinues = false, waits = true,
    ),
    started("wolves", "nowhere", null, canFlee = false, standOffWins = false, defeatContinues = true, waits = true),
    started("wolves", "on the bank", null, canFlee = true, standOffWins = true, defeatContinues = true, waits = true),
    started("wolves", "shut in", null, canFlee = false, standOffWins = false, defeatContinues = true, waits = true),
    started("wolves", "shut in", 0, canFlee = false, standOffWins = false, defeatContinues = true, waits = true),
    started("wolves", "shut in", 1, canFlee = true, standOffWins = true, defeatContinues = true, waits = true),
    started(
        "wolves", "on the far bank", null, canFlee = true, standOffWins = true, defeatContinues = true, waits = true,
    ),
    started("wolves", "on the road", null, canFlee = false, standOffWins = false, defeatContinues = true, waits = true),
    started("ghost", "nowhere", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("ghost", "on the bank", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("ghost", "shut in", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("ghost", "shut in", 0, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("ghost", "shut in", 1, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started(
        "ghost", "on the far bank", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true,
    ),
    started("ghost", "on the road", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("ghost", "lost", null, canFlee = true, standOffWins = false, defeatContinues = false, waits = true),
    started("mob", "nowhere", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "on the bank", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "shut in", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "shut in", 0, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "shut in", 1, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "on the far bank", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "on the road", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    started("mob", "lost", null, canFlee = true, standOffWins = false, defeatContinues = true, waits = true),
    // </started>
)

// Every expected value is what an effect that starts an encounter gives for the ford of Ford.kt.
class StartEncounterTest {
    // The first column of each row. The party can flee where the adventure wrote what fleeing leads to, and
    // otherwise only back into a scene that still offers a choice: not from nowhere, not from an ending, and not
    // from the bank once every choice there is closed, unless the player's luck opens one. A stand-off is won only
    // where that retreat is the story's own. A defeat is carried on from only where the adventure wrote one.
    @Test
    fun `the rule system is told what the adventure has planned for the encounters end`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = STARTED.associate { it.name to listOf(it.encounter to it.options) }

        // When
        val actual = STARTED.associate { row ->
            val rules = WatchedRules(d6Rules(row.luck))
            val frame = StoryFrame.ApplyEffects(effects(start(row.encounter)))
            ford.run(frame, stories.getValue(row.story), rules, LoadedDice())
            row.name to rules.started.map { (encounter, options) -> encounter.id.value to options }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The rest of each row's first line: the rule system's event and its frame, then the story's wait for the end,
    // which is there whenever the adventure planned an end or the party can flee. Nothing was still to happen.
    @Test
    fun `the story waits for the end of an encounter it has a say in`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = STARTED.associate { row ->
            val after = StoryFrame.AfterEncounter(Encounter.Id(row.encounter), NOTHING)
            val wait = listOfNotNull(after.takeIf { row.waits })
            row.name to Came(row.made, emptyList(), wait)
        }

        // When
        val actual = STARTED.associate { row ->
            val frame = StoryFrame.ApplyEffects(effects(start(row.encounter)))
            row.name to came(ford.run(frame, stories.getValue(row.story), d6Rules(row.luck), LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // Each row's second line, with two effects after the encounter: they wait for the end where the story waits,
    // and otherwise just happen next, once the rule system's frames have run. Either way in the order written.
    @Test
    fun `what was still to happen waits for the end too`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = STARTED.associate { row ->
            val then = if (row.waits) StoryFrame.AfterEncounter(Encounter.Id(row.encounter), AFTER) else frameOf(AFTER)
            row.name to Came(row.made, emptyList(), listOf(then))
        }

        // When
        val actual = STARTED.associate { row ->
            val frame = StoryFrame.ApplyEffects(Effects(listOf(start(row.encounter)) + AFTER))
            row.name to came(ford.run(frame, stories.getValue(row.story), d6Rules(row.luck), LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The rats and the mob, each won and fled, on the far bank, with no blow and with the player's luck changed
    // between the start and the end. What the system made of the start is handed on as it came: its events, its own
    // among those every system shares, and what it asked for (a round, a wait on its cost decision, another round),
    // each in the order it gave them. Beside it stands only the story's wait for the encounter's end. Which of the
    // two goes first is not the story's to say and is not seen here.
    @Test
    fun `what the rule system makes of the start of an encounter is handed on whole beside the storys wait`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the far bank")
        val fights = listOf("rats", "mob").flatMap { encounter ->
            listOf(Encounter.Outcome.Victory, Encounter.Outcome.Flee).flatMap { outcome ->
                listOf(null, -1, 2).map { Triple(encounter, outcome, it) }
            }
        }
        val between = mapOf(
            null to emptyList(),
            -1 to listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, -1))),
            2 to listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, 2))),
        )
        val expected = fights.map { (encounter, outcome, blow) ->
            val events = listOf(encounterStarted(encounter)) + between.getValue(blow) + toldEnded(encounter, outcome)
            val wait = listOf(StoryFrame.AfterEncounter(Encounter.Id(encounter), AFTER))
            listOf(
                Came(Made(events, emptyList()), emptyList(), wait),
                Came(Made(events, ROUND_ASK_ROUND_CAME), emptyList(), wait),
            )
        }

        // When
        val actual = fights.map { (encounter, outcome, blow) ->
            val frame = StoryFrame.ApplyEffects(Effects(listOf(start(encounter)) + AFTER))
            listOf(emptyList(), ROUND_ASK_ROUND).map {
                came(ford.run(frame, story, ScriptedRules("hit", outcome, next = it, blow = blow), LoadedDice()))
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "bandits @ ..." rows: `Unknown encounter bandits`, wherever the story stands. Adventure.of refuses an
    // adventure that starts an encounter it lacks, so only a frame from elsewhere can.
    @Test
    fun `an effect can only start an encounter the adventure has`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val from = listOf("nowhere", "on the bank", "shut in", "on the far bank", "on the road", "lost")
        val frame = StoryFrame.ApplyEffects(Effects(listOf(start("bandits")) + AFTER))
        val expected = List(6) { "Unknown encounter bandits" }

        // When
        val actual = from.map { refusal { ford.run(frame, stories.getValue(it), d6Rules(), LoadedDice()) } }

        // Then
        assertEquals(expected, actual)
    }

    // "an encounter is known by its exact id", the `start` rows: part of an id, an id with more after it, and an id in
    // capitals name no encounter. The effect takes any id, a slug or not (section 6 of the plan), so the last one
    // is unknown like the others.
    @Test
    fun `an encounter is started by its exact id`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the far bank")
        val expected = mapOf(
            "rat" to "Unknown encounter rat",
            "mob-" to "Unknown encounter mob-",
            "MOB" to "Unknown encounter MOB",
        )

        // When
        val actual = expected.keys.associateWith {
            refusal { ford.run(StoryFrame.ApplyEffects(effects(start(it))), story, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "@ lost" rows: whether the party can flee is asked of the scene the story stands in, unless the adventure
    // wrote a flight of its own. A story never refuses an event, so it can stand where the adventure has no scene:
    // there findScene throws `Unknown scene cave`, but not for the ghost or the mob.
    @Test
    fun `a story that stands in a scene the adventure lacks can only start an encounter with a flight of its own`() {
        // Given
        val ford = ford()
        val lost = fordStories().getValue("lost")
        val encounters = listOf("rats", "keeper", "wolves", "ghost", "mob")
        val expected = listOf("Unknown scene cave", "Unknown scene cave", "Unknown scene cave", null, null)

        // When
        val actual = encounters.map {
            refusal { ford.run(StoryFrame.ApplyEffects(effects(start(it))), lost, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
