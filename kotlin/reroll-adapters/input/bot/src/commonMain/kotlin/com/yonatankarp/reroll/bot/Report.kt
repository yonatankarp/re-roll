package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/** What the bot found playing the [runs] of an adventure whose scenes are [scenes], in the order played. */
class Report internal constructor(val runs: List<BotRun>, private val scenes: List<Scene.Id>) {
    private val played: List<Outcome.Played> = runs.mapNotNull { run ->
        when (val outcome = run.outcome) {
            is Outcome.Played -> outcome
            is Outcome.Broke -> null
        }
    }

    /** The runs that failed, in the order played. */
    val failures: List<BotRun> get() = runs.filter { it.outcome.failed }

    /**
     * How many runs stopped in each scene, none for those that stopped before the story came to one, in the order a run
     * first stopped there. A run that broke stopped nowhere.
     */
    val endings: Map<Scene.Id?, Int> get() = played.groupingBy { it.scene }.eachCount()

    /** How many runs ended in the party's defeat. */
    val defeats: Int get() = played.count { it is Outcome.Ended && it.reason == EndReason.Defeat }

    /**
     * How many runs ended in the party's defeat in each scene, none for those defeated before the story came to one, in
     * the order a run was first defeated there. Like [defeats], a defeat counts whether or not it played the same again.
     */
    val defeatsByScene: Map<Scene.Id?, Int>
        get() = played.filter { it is Outcome.Ended && it.reason == EndReason.Defeat }.groupingBy { it.scene }.eachCount()

    /** The scenes no run entered, in the order the adventure lists them. A run that broke counts for none. */
    val unvisited: List<Scene.Id>
        get() {
            val visited = played.flatMap { it.visited }.toSet()
            return scenes.filterNot { it in visited }
        }
}
