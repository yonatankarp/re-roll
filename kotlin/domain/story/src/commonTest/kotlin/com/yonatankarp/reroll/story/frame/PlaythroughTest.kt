package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.checkResolved
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.encounterEnded
import com.yonatankarp.reroll.story.fixtures.encounterStarted
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.LuckChanged
import com.yonatankarp.reroll.testing.d6.Risk
import kotlin.test.Test
import kotlin.test.assertEquals

// What each scene of the ford reads as, and each of its choices by the id an answer names it by.
private val PLACES = mapOf(
    "bank" to (
        "The river runs high." to mapOf(
            "0" to "Wade across", "leap" to "Leap the stones", "pray" to "Ask the river", "3" to "Fight the keeper",
        )
        ),
    "far" to (
        "The far bank." to mapOf(
            "0" to "Walk on", "hunt" to "Hunt the wolves", "2" to "Face the mob", "rats" to "Clear the rats",
            "4" to "Lay the ghost",
        )
        ),
    "camp" to ("A cold camp." to mapOf("0" to "Back to the river")),
    "squall" to ("Rain comes down." to mapOf("0" to "Wait it out")),
    "tollgate" to ("A gate across the path." to mapOf("0" to "Pay")),
    "shrine" to ("A shrine by the water." to mapOf("0" to "Go on")),
)

private fun luckChanged(by: Int) = LuckChanged(ActorId.PLAYER, by)

/** What [scene] offers while these of its choices are [open]. */
private fun at(scene: String, vararg open: String): Offered {
    val (text, labels) = PLACES.getValue(scene)
    return Offered("scene:$scene", ActorId.PLAYER, text, open.map { it to labels.getValue(it) })
}

/**
 * One trail of oracle-story8.ts: where it starts, the player's luck, how every check comes out and every fight
 * ends, what the die answers each time it is rolled, and the answers given. A trail that starts nowhere first
 * enters the adventure's start scene, as a run does.
 */
private class Told(
    val from: String,
    val luck: Int?,
    val check: String,
    val fight: Encounter.Outcome,
    val dice: List<Int>,
    val answers: List<String>,
)

private val TRAILS = mapOf(
    "two beats on the way in, a won fight, a wade" to
        Told("nowhere", null, "mixed", Encounter.Outcome.Victory, listOf(2, 1), listOf("0", "3", "0", "0", "0")),
    "a won fight said to be won" to
        Told("on the far bank", null, "hit", Encounter.Outcome.Victory, listOf(0, 0), listOf("2", "0", "0")),
    "beaten" to
        Told("on the far bank", null, "miss", Encounter.Outcome.Defeat, listOf(2, 0), listOf("hunt", "0", "leap", "3")),
    "beaten by the mob, the rats, the ghost and the wolves" to Told(
        "on the far bank", null, "miss", Encounter.Outcome.Defeat, listOf(1, 0), listOf("2", "0", "rats", "4", "hunt"),
    ),
    "fled" to Told(
        "on the far bank", 2, "hit", Encounter.Outcome.Flee, listOf(5, 2, 0), listOf("rats", "0", "0", "4", "2", "0"),
    ),
    "fled from the keeper" to
        Told("on the bank", null, "miss", Encounter.Outcome.Flee, listOf(1), listOf("3", "0", "leap")),
    "misses, then the late beat" to
        Told("on the bank", null, "miss", Encounter.Outcome.Victory, listOf(2, 0), listOf("0", "0", "3")),
    "leaping across" to
        Told("everything passed", null, "hit", Encounter.Outcome.Victory, emptyList(), listOf("leap", "0")),
)

/** A trail played: each turn, each count the die was asked to roll below, each encounter and each check handed over. */
private class Played(
    val turns: List<Turn>,
    val asked: List<Int>,
    val started: List<Pair<String, Encounter.Options>>,
    val checks: List<D6Check>,
)

private fun played(trail: Told): Played {
    val rules = ScriptedRules(trail.check, trail.fight, luck = trail.luck)
    val dice = LoadedDice(*trail.dice.toIntArray())
    val playthrough = Playthrough(ford(), fordStories().getValue(trail.from), rules, dice)
    val arrival =
        if (trail.from == "nowhere") listOf(playthrough.turn(StoryFrame.EnterScene(sceneId("bank")))) else emptyList()
    return Played(arrival + trail.answers.map(playthrough::answer), dice.asked, rules.started, rules.checks)
}

private val TURNS = mapOf(
    // <turns>
    "two beats on the way in, a won fight, a wade" to listOf(
        Turn(
            listOf(
                entered("bank"), beatFired("toll"), entered("tollgate"), beatFired("storm"), entered("squall"),
            ),
            at("squall", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "0", "leap", "3")),
        Turn(
            listOf(
                flagSet("fought", true), encounterStarted("keeper"),
                encounterEnded("keeper", Encounter.Outcome.Victory), attitudeAdjusted("keeper", -1),
                flagSet("won", true), resourceAdjusted("gold", 1), entered("camp"),
            ),
            at("camp", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "0", "leap")),
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("mixed"), resourceAdjusted("rope", 0),
                entered("far"),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(listOf(entered("road")), StoryDecision.Ending),
    ),
    "a won fight said to be won" to listOf(
        Turn(
            listOf(
                encounterStarted("mob"), encounterEnded("mob", Encounter.Outcome.Victory), resourceAdjusted("gold", 1),
                resourceAdjusted("gold", 3), flagSet("feared", true), entered("camp"), beatFired("storm"),
                entered("squall"), beatFired("toll"), entered("tollgate"),
            ),
            at("tollgate", "0"),
        ),
        Turn(listOf(entered("far")), at("far", "0", "hunt", "2", "rats", "4")),
        Turn(listOf(entered("road")), StoryDecision.Ending),
    ),
    "beaten" to listOf(
        Turn(
            listOf(
                encounterStarted("wolves"), encounterEnded("wolves", Encounter.Outcome.Defeat), flagSet("mauled", true),
                resourceAdjusted("rope", 0), entered("camp"), beatFired("toll"), entered("tollgate"),
                beatFired("storm"), entered("squall"),
            ),
            at("squall", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "leap", "3")),
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("miss"), flagSet("soaked", true),
            ),
            at("bank", "3"),
        ),
        Turn(
            listOf(
                flagSet("fought", true), encounterStarted("keeper"), encounterEnded("keeper", Encounter.Outcome.Defeat),
            ),
            StoryDecision.DeadEnd,
        ),
    ),
    "beaten by the mob, the rats, the ghost and the wolves" to listOf(
        Turn(
            listOf(
                encounterStarted("mob"), encounterEnded("mob", Encounter.Outcome.Defeat), flagSet("robbed", true),
                flagSet("shamed", true), entered("bank"), beatFired("storm"), entered("squall"), beatFired("toll"),
                entered("tollgate"),
            ),
            at("tollgate", "0"),
        ),
        Turn(listOf(entered("far")), at("far", "0", "hunt", "2", "rats", "4")),
        Turn(
            listOf(
                encounterStarted("rats"), encounterEnded("rats", Encounter.Outcome.Defeat),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(
            listOf(
                encounterStarted("ghost"), encounterEnded("ghost", Encounter.Outcome.Defeat),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(
            listOf(
                encounterStarted("wolves"), encounterEnded("wolves", Encounter.Outcome.Defeat), flagSet("mauled", true),
                resourceAdjusted("rope", 0), entered("camp"),
            ),
            at("camp", "0"),
        ),
    ),
    "fled" to listOf(
        Turn(
            listOf(
                encounterStarted("rats"), encounterEnded("rats", Encounter.Outcome.Flee), entered("far"),
                beatFired("luck"), entered("shrine"), beatFired("toll"), entered("tollgate"), beatFired("storm"),
                entered("squall"),
            ),
            at("squall", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "0", "leap", "pray", "3")),
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("hit"), entered("far"),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(
            listOf(
                encounterStarted("ghost"), encounterEnded("ghost", Encounter.Outcome.Flee), flagSet("fled", true),
                flagSet("haunted", true),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(
            listOf(
                encounterStarted("mob"), encounterEnded("mob", Encounter.Outcome.Flee), flagSet("ran", true),
                attitudeAdjusted("keeper", 1), entered("camp"),
            ),
            at("camp", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "0", "leap", "pray", "3")),
    ),
    "fled from the keeper" to listOf(
        Turn(
            listOf(
                flagSet("fought", true), encounterStarted("keeper"), encounterEnded("keeper", Encounter.Outcome.Flee),
                entered("bank"), beatFired("storm"), entered("squall"),
            ),
            at("squall", "0"),
        ),
        Turn(listOf(entered("bank")), at("bank", "0", "leap")),
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("miss"), flagSet("soaked", true),
            ),
            at("bank", "0"),
        ),
    ),
    "misses, then the late beat" to listOf(
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("miss"), flagSet("soaked", true),
                clockAdvanced("flood", 1),
            ),
            at("bank", "0", "3"),
        ),
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("miss"), flagSet("soaked", true),
                clockAdvanced("flood", 2),
            ),
            at("bank", "0", "3"),
        ),
        Turn(
            listOf(
                flagSet("fought", true), encounterStarted("keeper"),
                encounterEnded("keeper", Encounter.Outcome.Victory), attitudeAdjusted("keeper", -1),
                flagSet("won", true), resourceAdjusted("gold", 1), entered("camp"), beatFired("late"), entered("camp"),
                beatFired("storm"), entered("squall"),
            ),
            at("squall", "0"),
        ),
    ),
    "leaping across" to listOf(
        Turn(
            listOf(
                NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved("hit"), flagSet("dry", true),
                entered("far"),
            ),
            at("far", "0", "hunt", "2", "rats", "4"),
        ),
        Turn(listOf(entered("road")), StoryDecision.Ending),
    ),
    // </turns>
)

private val ASKED = mapOf(
    // <asked>
    "two beats on the way in, a won fight, a wade" to listOf(3, 2),
    "a won fight said to be won" to listOf(3, 1),
    "beaten" to listOf(3, 2),
    "beaten by the mob, the rats, the ghost and the wolves" to listOf(3, 1),
    "fled" to listOf(6, 3, 2),
    "fled from the keeper" to listOf(2),
    "misses, then the late beat" to listOf(3, 2),
    "leaping across" to emptyList(),
    // </asked>
)

private val STARTED = mapOf(
    // <started>
    "two beats on the way in, a won fight, a wade" to listOf("keeper" to Encounter.Options(true, true, false)),
    "a won fight said to be won" to listOf("mob" to Encounter.Options(true, false, true)),
    "beaten" to listOf(
        "wolves" to Encounter.Options(true, true, true), "keeper" to Encounter.Options(false, false, false),
    ),
    "beaten by the mob, the rats, the ghost and the wolves" to listOf(
        "mob" to Encounter.Options(true, false, true), "rats" to Encounter.Options(true, true, false),
        "ghost" to Encounter.Options(true, false, false), "wolves" to Encounter.Options(true, true, true),
    ),
    "fled" to listOf(
        "rats" to Encounter.Options(true, true, false), "ghost" to Encounter.Options(true, false, false),
        "mob" to Encounter.Options(true, false, true),
    ),
    "fled from the keeper" to listOf("keeper" to Encounter.Options(true, true, false)),
    "misses, then the late beat" to listOf("keeper" to Encounter.Options(true, true, false)),
    "leaping across" to emptyList(),
    // </started>
)

private val CHECKS = mapOf(
    // <checks>
    "two beats on the way in, a won fight, a wade" to listOf(D6Check(Risk.High)),
    "a won fight said to be won" to emptyList(),
    "beaten" to listOf(D6Check(Risk.Low)),
    "beaten by the mob, the rats, the ghost and the wolves" to emptyList(),
    "fled" to listOf(D6Check(Risk.High)),
    "fled from the keeper" to listOf(D6Check(Risk.Low)),
    "misses, then the late beat" to listOf(D6Check(Risk.High), D6Check(Risk.High)),
    "leaping across" to listOf(D6Check(Risk.Low)),
    // </checks>
)

// Every expected value is a "trails" row of oracle-story8.ts: what the run's loop does with the story of the ford of
// Ford.kt, from a decision through the frame it resumes into and every frame after, each event folded before the next
// frame runs, to the next decision. The rule system there is scripted as ScriptedRules is: every check comes out one
// way, with a GM opportunity and a point of luck lost, and every encounter is over as it starts. TypeScript says a
// fight was won by leaving the outcome out ("a won fight") or by naming it ("... said to be won"): here both are a
// victory.
class PlaythroughTest {
    // A beat fires once: with the toll and the storm passed, entering the squall rolls nothing. A won fight carries
    // on with what its choice planned and then the adventure's victory, whose goto replaces the choice's. A defeat
    // and a flight drop what the choice planned: the rats' "cleared" and the wolves' "hunted" are never set, and a
    // flight with nothing written for it enters the same scene again, where the director has another turn. The
    // late beat cuts to the camp the story has just entered, and enters it again.
    @Test
    fun aStoryPlaysOutThroughChecksEncountersAndBeats() {
        // Given
        val expected = TURNS

        // When
        val actual = TRAILS.mapValues { (_, trail) -> played(trail).turns }

        // Then
        assertEquals(expected, actual)
    }

    // "the die was asked" of each trail: only the director rolls, once for each turn in which a beat can fire,
    // below the weight of those that can, in the order the story comes to them.
    @Test
    fun theDieIsRolledOnlyForTheDirectorInTheOrderTheStoryComesToIt() {
        // Given
        val expected = ASKED

        // When
        val actual = TRAILS.mapValues { (_, trail) -> played(trail).asked }

        // Then
        assertEquals(expected, actual)
    }

    // "options" and "checks" of each trail: what the rule system was told of each encounter, where the story then
    // stood (the keeper's own choice is closed by the time the fight starts), and each check it was handed.
    @Test
    fun theRuleSystemIsHandedEachEncounterAndEachCheckAsTheStoryComesToIt() {
        // Given
        val expectedStarted = STARTED
        val expectedChecks = CHECKS

        // When
        val actualStarted = TRAILS.mapValues { (_, trail) -> played(trail).started }
        val actualChecks = TRAILS.mapValues { (_, trail) -> played(trail).checks }

        // Then
        assertEquals(expectedStarted, actualStarted)
        assertEquals(expectedChecks, actualChecks)
    }
}
