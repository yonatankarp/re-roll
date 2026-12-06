package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.story.fixtures.GM_OPPORTUNITY
import com.yonatankarp.reroll.story.fixtures.Gate
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.Logged
import com.yonatankarp.reroll.story.fixtures.Toll
import com.yonatankarp.reroll.story.fixtures.TollPaid
import com.yonatankarp.reroll.story.fixtures.TollRules
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.Winch
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.log
import com.yonatankarp.reroll.story.fixtures.manor
import com.yonatankarp.reroll.story.fixtures.manorStories
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.LuckChanged
import kotlin.test.Test
import kotlin.test.assertEquals

private fun gainLuck(amount: Int) = system(GainLuck(amount))

private fun luckChanged(by: Int) = Occurrence.Own(LuckChanged(ActorId.PLAYER, by))

private val AFTER = setFlag("after")

/**
 * One effect run where a story of [manorStories] stands: what the rule system made of it, when it is the system's,
 * the story's events it gives, and the effects it sets off.
 */
private class Row(
    val effect: StoryEffect<GainLuck>,
    val story: String,
    val made: Made?,
    val events: List<StoryEvent>,
    val setsOff: List<StoryEffect<Nothing>>,
) {
    val name = "$effect @ $story"
}

private fun row(effect: StoryEffect<GainLuck>, story: String, vararg events: StoryEvent) =
    Row(effect, story, null, events.toList(), emptyList())

/** A row of the rule system's own effect: the system says what happened and asks for nothing. */
private fun made(effect: StoryEffect<GainLuck>, story: String, vararg events: Occurrence<LuckChanged>) =
    Row(effect, story, Made(events.toList(), emptyList()), emptyList(), emptyList())

private infix fun Row.settingOff(effects: List<StoryEffect<Nothing>>) = Row(effect, story, made, events, effects)

private val TWO = listOf(setFlag("two"), adjustResource("oil", -1), goto("attic"))
private val DIM = listOf(setFlag("dim"), setFlag("dim"), adjustResource("food", -1))
private val PAGE = "A page under the bed"
private val ASH = "Ash in the grate"
private val SCRATCHES = "Scratches on the door"

// One effect, alone and with one after it, in the manor of Manor.kt.
// Dread stops at 5, tide at 3, dusk at 1; the busy story has dread at 2, crow at 5,
// oil at 1 and stands in the hall.
private val ROWS = listOf(
    // A flag is set to what the effect says, whatever it was. Nothing about an effect asks whether the story is
    // over: the "@ ended" rows give what the busy ones do.
    row(setFlag("lit"), "fresh", flagSet("lit", true)),
    row(setFlag("lit"), "busy", flagSet("lit", true)),
    row(setFlag("lit"), "ended", flagSet("lit", true)),
    row(setFlag("lit", false), "fresh", flagSet("lit", false)),
    row(setFlag("lit", false), "busy", flagSet("lit", false)),
    row(setFlag("barred"), "fresh", flagSet("barred", true)),
    row(setFlag("barred"), "busy", flagSet("barred", true)),
    // A clock below, at and past each threshold, and below, at and past its max.
    row(advance("dread", 1), "fresh", clockAdvanced("dread", 1)),
    row(advance("dread", 1), "busy", clockAdvanced("dread", 3)),
    row(advance("dread", 1), "ended", clockAdvanced("dread", 3)),
    row(advance("dread", 1), "dread 4", clockAdvanced("dread", 5)) settingOff listOf(advance("tide")),
    row(advance("dread", 1), "dread 5", clockAdvanced("dread", 5)),
    row(advance("dread", 2), "fresh", clockAdvanced("dread", 2)) settingOff TWO,
    row(advance("dread", 2), "busy", clockAdvanced("dread", 4)) settingOff listOf(setFlag("late")),
    row(advance("dread", 2), "dread 4", clockAdvanced("dread", 5)) settingOff listOf(advance("tide")),
    row(advance("dread", 3), "fresh", clockAdvanced("dread", 3)) settingOff TWO,
    row(advance("dread", 3), "busy", clockAdvanced("dread", 5)) settingOff listOf(setFlag("late"), advance("tide")),
    row(advance("dread", 9), "fresh", clockAdvanced("dread", 5)) settingOff
        listOf(setFlag("late"), setFlag("two"), adjustResource("oil", -1), advance("tide"), goto("attic")),
    row(advance("dread", 9), "busy", clockAdvanced("dread", 5)) settingOff listOf(setFlag("late"), advance("tide")),
    row(advance("tide", 1), "fresh", clockAdvanced("tide", 1)) settingOff listOf(setFlag("wet")),
    row(advance("tide", 1), "tide 1", clockAdvanced("tide", 2)),
    row(advance("tide", 1), "tide 2", clockAdvanced("tide", 3)) settingOff listOf(goto("cellar")),
    row(advance("tide", 2), "tide 1", clockAdvanced("tide", 3)) settingOff listOf(goto("cellar")),
    row(advance("tide", 3), "fresh", clockAdvanced("tide", 3)) settingOff listOf(setFlag("wet"), goto("cellar")),
    row(advance("dusk", 1), "fresh", clockAdvanced("dusk", 1)) settingOff DIM,
    row(advance("dusk", 1), "dusk 1", clockAdvanced("dusk", 1)),
    row(advance("dusk", 2), "fresh", clockAdvanced("dusk", 1)) settingOff DIM,
    // An attitude has no floor, and an NPC the story has not heard of starts at 0.
    row(adjustAttitude("crow", 2), "fresh", attitudeAdjusted("crow", 2)),
    row(adjustAttitude("crow", 2), "busy", attitudeAdjusted("crow", 7)),
    row(adjustAttitude("crow", 2), "ended", attitudeAdjusted("crow", 7)),
    row(adjustAttitude("crow", 4), "busy", attitudeAdjusted("crow", 9)),
    row(adjustAttitude("crow", -3), "fresh", attitudeAdjusted("crow", -3)),
    row(adjustAttitude("crow", -3), "busy", attitudeAdjusted("crow", 2)),
    row(adjustAttitude("crow", -5), "fresh", attitudeAdjusted("crow", -5)),
    row(adjustAttitude("finch", -1), "fresh", attitudeAdjusted("finch", -2)),
    row(adjustAttitude("hale", 0), "fresh", attitudeAdjusted("hale", 2)),
    row(adjustAttitude("stranger", 1), "fresh", attitudeAdjusted("stranger", 1)),
    // A resource to just above 0, to 0 and past it: it can't go below zero.
    row(adjustResource("oil", -1), "fresh", resourceAdjusted("oil", 2)),
    row(adjustResource("oil", -1), "busy", resourceAdjusted("oil", 0)),
    row(adjustResource("oil", -1), "ended", resourceAdjusted("oil", 0)),
    row(adjustResource("oil", -2), "busy", resourceAdjusted("oil", 0)),
    row(adjustResource("oil", -3), "fresh", resourceAdjusted("oil", 0)),
    row(adjustResource("oil", -4), "fresh", resourceAdjusted("oil", 0)),
    row(adjustResource("oil", 2), "busy", resourceAdjusted("oil", 3)),
    row(adjustResource("gold", -1), "fresh", resourceAdjusted("gold", 0)),
    row(adjustResource("gold", 7), "fresh", resourceAdjusted("gold", 7)),
    row(adjustResource("favor", 1), "fresh", resourceAdjusted("favor", 1)),
    row(adjustResource("favor", -1), "fresh", resourceAdjusted("favor", 0)),
    // The clue is the first one in the scene the story stands in, or the secret's first.
    row(reveal("letter"), "fresh", secretRevealed("letter"), clueRevealed("letter", PAGE)),
    row(reveal("letter"), "busy", secretRevealed("letter"), clueRevealed("letter", ASH)),
    row(reveal("letter"), "ended", secretRevealed("letter"), clueRevealed("letter", ASH)),
    row(reveal("letter"), "in attic", secretRevealed("letter"), clueRevealed("letter", PAGE)),
    row(reveal("letter"), "in cellar", secretRevealed("letter"), clueRevealed("letter", PAGE)),
    row(reveal("knock"), "busy", secretRevealed("knock"), clueRevealed("knock", SCRATCHES)),
    row(reveal("knock"), "in attic", secretRevealed("knock"), clueRevealed("knock", "A loose board")),
    row(reveal("knock"), "in cellar", secretRevealed("knock"), clueRevealed("knock", SCRATCHES)),
    // The rule system's own effect: the d6 system's GainLuck.
    made(gainLuck(2), "fresh", luckChanged(2)),
    made(gainLuck(2), "busy", luckChanged(2)),
    made(gainLuck(2), "ended", luckChanged(2)),
    made(gainLuck(1), "fresh", luckChanged(1)),
    made(gainLuck(1), "busy", luckChanged(1)),
)

/** Effects run from a story of [manorStories] until nothing is left to run, and every event of that, in order. */
private class Trail(
    val name: String,
    val story: String,
    val effects: List<StoryEffect<GainLuck>>,
    val events: List<Logged>,
)

private fun trail(name: String, story: String, effects: List<StoryEffect<GainLuck>>, events: List<Logged>) =
    Trail("$name @ $story", story, effects, events)

private fun trail(name: String, story: String, effects: List<StoryEffect<GainLuck>>, vararg events: StoryEvent) =
    trail(name, story, effects, log(*events))

private val FIRST = setFlag("first")
private val SECOND = setFlag("second")
private val FLAGGED = arrayOf<StoryEvent>(flagSet("first", true), flagSet("second", true), entered("attic"))

// Trails: a frame of effects, then every frame it sets off until none waits, each event folded into the story before
// the next frame runs.
private val TRAILS = listOf(
    trail("goto first", "fresh", listOf(goto("attic"), FIRST, SECOND), *FLAGGED),
    trail("goto middle", "busy", listOf(FIRST, goto("attic"), SECOND), *FLAGGED),
    trail("goto last", "fresh", listOf(FIRST, SECOND, goto("attic")), *FLAGGED),
    trail("two gotos", "busy", listOf(goto("cellar"), FIRST, goto("attic"), SECOND), *FLAGGED),
    trail("only gotos", "fresh", listOf(goto("attic"), goto("cellar")), entered("cellar")),
    trail(
        "no goto", "busy", listOf(FIRST, adjustResource("oil", -1), SECOND),
        flagSet("first", true), resourceAdjusted("oil", 0), flagSet("second", true),
    ),
    // A clock's threshold fires once, and its goto beats the choice's own; the story doesn't pass through the
    // choice's scene when a threshold overrules it: the cellar is never entered.
    trail(
        "threshold goto beats the choice's", "fresh", listOf(advance("dread", 2), goto("cellar")),
        clockAdvanced("dread", 2), flagSet("two", true), resourceAdjusted("oil", 2), entered("attic"),
    ),
    // From 2 to 4 only the threshold at 4 fires, and it has no goto.
    trail(
        "threshold goto beats the choice's", "busy", listOf(advance("dread", 2), goto("cellar")),
        clockAdvanced("dread", 4), flagSet("late", true), entered("cellar"),
    ),
    // What the choice still had to do comes before what the threshold set off.
    trail(
        "effects after a threshold fires", "fresh",
        listOf(advance("dread", 2), FIRST, adjustResource("oil", -3), adjustResource("oil", 1)),
        clockAdvanced("dread", 2), flagSet("first", true), resourceAdjusted("oil", 0), resourceAdjusted("oil", 1),
        flagSet("two", true), resourceAdjusted("oil", 0), entered("attic"),
    ),
    trail(
        "effects after a threshold fires", "busy",
        listOf(advance("dread", 2), FIRST, adjustResource("oil", -3), adjustResource("oil", 1)),
        clockAdvanced("dread", 4), flagSet("first", true), resourceAdjusted("oil", 0), resourceAdjusted("oil", 1),
        flagSet("late", true),
    ),
    // A threshold's effects are applied when the choice has nothing left to do.
    trail(
        "threshold with nothing after", "fresh", listOf(advance("dread", 2)),
        clockAdvanced("dread", 2), flagSet("two", true), resourceAdjusted("oil", 2), entered("attic"),
    ),
    trail(
        "a threshold advances another clock", "fresh", listOf(advance("dread", 9), FIRST),
        clockAdvanced("dread", 5), flagSet("first", true), flagSet("late", true), flagSet("two", true),
        resourceAdjusted("oil", 2), clockAdvanced("tide", 1), flagSet("wet", true), entered("attic"),
    ),
    // The tide's own goto, set off last, replaces the one dread's threshold left waiting.
    trail(
        "a threshold advances another clock", "tide 2", listOf(advance("dread", 9), FIRST),
        clockAdvanced("dread", 5), flagSet("first", true), flagSet("late", true), flagSet("two", true),
        resourceAdjusted("oil", 2), clockAdvanced("tide", 3), entered("cellar"),
    ),
    trail(
        "two clocks, each with a goto", "fresh", listOf(advance("tide", 3), advance("dread", 2)),
        clockAdvanced("tide", 3), clockAdvanced("dread", 2), flagSet("wet", true), flagSet("two", true),
        resourceAdjusted("oil", 2), entered("attic"),
    ),
    trail(
        "two clocks, the other way", "fresh", listOf(advance("dread", 2), advance("tide", 3)),
        clockAdvanced("dread", 2), clockAdvanced("tide", 3), flagSet("two", true), resourceAdjusted("oil", 2),
        flagSet("wet", true), entered("cellar"),
    ),
    trail(
        "one clock twice", "fresh", listOf(advance("tide", 1), advance("tide", 1), advance("tide", 1)),
        clockAdvanced("tide", 1), clockAdvanced("tide", 2), clockAdvanced("tide", 3), flagSet("wet", true),
        entered("cellar"),
    ),
    trail(
        "one clock twice", "tide 1", listOf(advance("tide", 1), advance("tide", 1), advance("tide", 1)),
        clockAdvanced("tide", 2), clockAdvanced("tide", 3), clockAdvanced("tide", 3), entered("cellar"),
    ),
    trail(
        "system effects in between", "fresh", listOf(gainLuck(2), FIRST, gainLuck(1), goto("attic")),
        log(luckChanged(2)) + log(flagSet("first", true)) + log(luckChanged(1)) + log(entered("attic")),
    ),
    // Both clues are found where the story stood before the goto landed.
    trail(
        "reveal before the goto lands", "busy", listOf(reveal("letter"), goto("attic"), reveal("knock")),
        secretRevealed("letter"), clueRevealed("letter", ASH), secretRevealed("knock"),
        clueRevealed("knock", SCRATCHES), entered("attic"),
    ),
    trail(
        "floor then gain", "busy", listOf(adjustResource("oil", -9), adjustResource("oil", 2)),
        resourceAdjusted("oil", 0), resourceAdjusted("oil", 2),
    ),
    trail(
        "gain then floor", "fresh", listOf(adjustResource("oil", 2), adjustResource("oil", -9)),
        resourceAdjusted("oil", 5), resourceAdjusted("oil", 0),
    ),
    trail(
        "attitude there and back", "busy", listOf(adjustAttitude("crow", -7), adjustAttitude("crow", 3)),
        attitudeAdjusted("crow", -2), attitudeAdjusted("crow", 1),
    ),
)

class RunFrameTest {
    @Test
    fun `an effect says what came of it and what it sets off`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val rules = d6Rules()
        val expected = ROWS.associate { row ->
            row.name to Came(row.made, row.events, listOfNotNull(row.setsOff.ifEmpty { null }?.let(::frameOf)))
        }

        // When
        val actual = ROWS.associate { row ->
            val frame = StoryFrame.ApplyEffects(effects(row.effect))
            row.name to came(manor.run(frame, stories.getValue(row.story), rules, LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The "then after" line under each row: what was still to happen comes before what the effect set off, and a
    // goto among the latter still goes last.
    @Test
    fun `what was still to happen waits in a frame behind the first effect`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val rules = d6Rules()
        val expected =
            ROWS.associate { it.name to Came(it.made, it.events, listOf(frameOf(listOf(AFTER) + it.setsOff))) }

        // When
        val actual = ROWS.associate { row ->
            val frame = StoryFrame.ApplyEffects(effects(row.effect, AFTER))
            row.name to came(manor.run(frame, stories.getValue(row.story), rules, LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // "goto" rows: a goto gives no event of its own, only the frame that enters the scene.
    @Test
    fun `a goto only asks for the scene to be entered`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val frame = StoryFrame.ApplyEffects(effects(goto("attic")))
        val from = listOf("fresh", "busy", "ended")
        val expected = List(3) { Came(null, emptyList(), listOf(StoryFrame.EnterScene(sceneId("attic")))) }

        // When
        val actual = from.map { came(manor.run(frame, stories.getValue(it), d6Rules(), LoadedDice())) }

        // Then
        assertEquals(expected, actual)
    }

    // The director has its turn after every entry, whatever the scene, even one the adventure lacks.
    @Test
    fun `entering a scene says so and gives the director its turn`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val entries = listOf(
            "attic" to "fresh", "hall" to "fresh", "attic" to "busy", "hall" to "busy", "attic" to "ended",
            "hall" to "ended", "vault" to "fresh",
        )
        val expected =
            entries.map { (scene, _) -> Came(null, listOf(entered(scene)), listOf(StoryFrame.Director)) }

        // When
        val actual = entries.map { (scene, story) ->
            came(manor.run(StoryFrame.EnterScene(sceneId(scene)), stories.getValue(story), d6Rules(), LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The effect lists two events, has the gate raised, waits on a decision of its own and has the gate lowered. The
    // story hands that answer on as it came, events and what the system wants next each in the system's order, and
    // beside it only what was still to happen, in a frame of the story's own. Which of the two goes first is not the
    // story's to say and is not seen here.
    @Test
    fun `what the rule system makes of its own effect is handed on whole beside what was still to happen`() {
        // Given
        val manor = manor()
        val stories = listOf("fresh", "busy").map(manorStories()::getValue)
        val frames =
            listOf(effects(system(Toll(3))), effects(system(Toll(3)), AFTER)).map { StoryFrame.ApplyEffects(it) }
        val paid = listOf(Occurrence.Own(TollPaid(3)), GM_OPPORTUNITY)
        val winch = Offered(
            "toll:winch", ActorId.PLAYER, "The gate sticks. Which way?", listOf("raise" to "Up", "lower" to "Down"),
        )
        val toll = Made(paid, listOf(Wanted.Run(Gate.Raise), Wanted.Waiting(winch, Winch), Wanted.Run(Gate.Lower)))
        val afterwards = listOf(frameOf(listOf(AFTER)))
        val expected =
            List(2) { listOf(Came(toll, emptyList(), emptyList()), Came(toll, emptyList(), afterwards)) }

        // When
        val actual = stories.map { story -> frames.map { came(manor.run(it, story, TollRules, LoadedDice())) } }

        // Then
        assertEquals(expected, actual)
    }

    // Each frame of effects played until nothing waits: the system's effect alone, first, in the middle and last.
    // Wherever it stands the system is handed it once, and never the story's own effects around it.
    @Test
    fun `the rule system is handed its own effect once wherever it stands among the others`() {
        // Given
        val manor = manor()
        val story = manorStories().getValue("fresh")
        val standing = mapOf(
            "alone" to listOf(gainLuck(2)),
            "first" to listOf(gainLuck(3), FIRST, SECOND),
            "in the middle" to listOf(FIRST, gainLuck(4), SECOND),
            "last" to listOf(FIRST, SECOND, gainLuck(5)),
            "first and last" to listOf(gainLuck(1), FIRST, gainLuck(6)),
        )
        val expected = mapOf(
            "alone" to listOf(GainLuck(2)),
            "first" to listOf(GainLuck(3)),
            "in the middle" to listOf(GainLuck(4)),
            "last" to listOf(GainLuck(5)),
            "first and last" to listOf(GainLuck(1), GainLuck(6)),
        )

        // When
        val actual = standing.mapValues { (_, effects) ->
            val rules = WatchedRules(d6Rules())
            manor.play(StoryFrame.ApplyEffects(Effects(effects)), story, rules, LoadedDice())
            rules.applied
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `effects happen in order each seeing what the ones before it did and the goto last`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val rules = d6Rules()
        val expected = TRAILS.associate { it.name to it.events }

        // When
        val actual = TRAILS.associate { trail ->
            val frame = StoryFrame.ApplyEffects(Effects(trail.effects))
            trail.name to manor.play(frame, stories.getValue(trail.story), rules, LoadedDice())
        }

        // Then
        assertEquals(expected, actual)
    }

    // "unknown" rows: a clock or a secret the adventure lacks is refused by name. Adventure.of refuses an adventure
    // that names what it lacks, so only a frame from elsewhere can.
    @Test
    fun `an effect can only move a clock or reveal a secret the adventure has`() {
        // Given
        val manor = manor()
        val story = manorStories().getValue("fresh")
        val effects = listOf(advance("storm"), reveal("well"))
        val expected = listOf("Unknown clock storm", "Unknown secret well")

        // When
        val actual = effects.map {
            refusal { manor.run(StoryFrame.ApplyEffects(effects(it)), story, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
