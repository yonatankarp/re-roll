package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/**
 * A run being played, as whoever plays it sees it: where the story stands, what was told on the way there, and the
 * decision it waits on. Answering gives the next session and leaves this one as it is. Two sessions of the same
 * table that stand in the same place, got there the same way, are equal.
 */
interface Session {
    /** The adventure the run is of. */
    val adventure: PluginId

    /** What the run was started from. */
    val seed: Seed

    /** What the player put in, in order: the start, then each answer. */
    val inputs: List<Input>

    /** The decision the run waits on, the player's to answer; none once the story has ended. */
    val pending: Decision<*, *>?

    /** How the story ended, or none while it goes on. */
    val ended: EndReason?

    /** What the scene the story stands in reads as now, or none before it has come to one. */
    val scene: String?

    /** The scene the story stands in, or none before it has come to one. */
    val standsIn: Scene.Id?

    /** Every scene the run has entered, once each. */
    val visited: Set<Scene.Id>

    /** Every scene of the adventure, in the order the adventure lists them. */
    val scenes: List<Scene.Id>

    /** The text of each scene the last input led into, in order, as each read the moment it was entered. */
    val told: List<String>

    /** The decision waiting answered with [option]: the session it carries the run on to, or why it was refused. */
    fun answer(option: Option.Id): Answered

    /** The session its seed and inputs play to when played again from the start, or the answer refused on the way. */
    fun replayed(): Replayed

    /** The run as it stands, written to be taken up again: what happened in it, so it is never rolled again. */
    fun saved(): SavedText
}
