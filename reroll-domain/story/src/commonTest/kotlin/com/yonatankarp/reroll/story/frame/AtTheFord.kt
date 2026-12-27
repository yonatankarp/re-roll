package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.sceneId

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

/** What [scene] offers while these of its choices are [open]. */
internal fun at(scene: String, vararg open: String): Offered {
    val (text, labels) = PLACES.getValue(scene)
    return Offered("scene:$scene", ActorId.PLAYER, text, open.map { it to labels.getValue(it) })
}

/**
 * One trail through the ford: where it starts, the player's luck, how every check comes out and every fight
 * ends, what the die answers each time it is rolled, and the answers given. A trail that starts nowhere first
 * enters the adventure's start scene, as a run does.
 */
internal class Trail(
    val from: String,
    val luck: Int? = null,
    val checksComeOut: String,
    val fightsEnd: Encounter.Outcome,
    val dice: List<Int> = emptyList(),
    val answers: List<String>,
)

/**
 * A trail played: each turn, each count the die was asked to roll below, each encounter the rule system was handed
 * with what it was told of it, and each check it was handed, all in the order the story came to them.
 */
internal data class Played(
    val turns: List<Turn>,
    val rolledBelow: List<Int>,
    val started: List<Pair<String, Encounter.Options>>,
    val checks: List<D6Check>,
)

/**
 * The trail played as a run's loop will play it: from each decision through the frame it resumes into and every
 * frame after, each event folded before the next frame runs, to the next decision. Every check comes out one way,
 * with a GM opportunity and a point of luck lost, and every encounter is over as it starts.
 */
internal fun played(trail: Trail): Played {
    val rules = ScriptedRules(trail.checksComeOut, trail.fightsEnd, luck = trail.luck)
    val dice = LoadedDice(*trail.dice.toIntArray())
    val playthrough = Playthrough(ford(), fordStories().getValue(trail.from), rules, dice)
    val arrival =
        if (trail.from == "nowhere") listOf(playthrough.turn(StoryFrame.EnterScene(sceneId("bank")))) else emptyList()
    return Played(arrival + trail.answers.map(playthrough::answer), dice.asked, rules.started, rules.checks)
}
