package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

// A visit answers through itself, so nothing ever resumes a decision of its own.
private val visitedOn = Resume<Frame> { error("A visit answers its decisions itself") }

/** The adventure every visit is of. */
internal val LANDS: PluginId = PluginId.of("lands")

/**
 * A session of a run through [lands] from [seed], standing at [at], having told [told] with the last input: the start
 * of the run, or the way it took to get there.
 */
internal data class Visit(val lands: Lands, override val seed: Seed, val at: String, override val told: List<String>) : Session {
    override val adventure: PluginId get() = LANDS

    override val inputs: List<Input> get() = listOf(Input.Start(emptyMap()))

    override val pending: Decision<*, *>?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> Decision(
                "scene:$at", ActorId.PLAYER, ground.prompt, ground.ways.map { Option(Option.Id(it.id), it.label) }, visitedOn,
            )
            is Ground.End -> null
        }

    override val ended: EndReason?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> null
            is Ground.End -> ground.reason
        }

    override val scene: String get() = lands.at(at).text

    override val standsIn: Scene.Id? get() = null

    override val visited: Set<Scene.Id> get() = emptySet()

    override val scenes: List<Scene.Id> get() = emptyList()

    override val lines: List<Line> get() = told.map { Line(Line.Kind.Scene, it) }

    override val choices: List<ChoiceGroup> get() = emptyList()

    override val party: List<Sheet> get() = emptyList()

    override val playerDied: Boolean get() = false

    override fun answer(option: Option.Id): Answered = when (val ground = lands.at(at)) {
        is Ground.Crossing -> ground.ways.firstOrNull { it.id == option.value }
            ?.let { Answered.Next(copy(at = it.to, told = it.telling)) }
            ?: Answered.Refused(Step.Refused.NotOffered(option))
        is Ground.End -> Answered.Refused(Step.Refused.NothingWaiting)
    }

    override fun replayed(): Replayed = error("The black box replays nothing")

    override fun saved(): SavedText = error("A visit is kept as it is")
}

/** A run through these lands from [seed], at its start, telling of where it starts. */
internal fun Lands.visitFrom(seed: Seed): Visit = Visit(this, seed, start, listOf(at(start).text))
