// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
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
 * A session of a run through [lands] from [seed], standing at [at], having told [lines] with the last input: the
 * start of the run, or the way it took to get there. Its choices are its ways under their headings, each with its
 * small print, and its actions apart from them, in the view's words; its party is the lands' party, and its hero dies where the lands say.
 */
internal data class Visit(val lands: Lands, override val seed: Seed, val at: String, override val lines: List<Line>) : Session {
    override val adventure: PluginId get() = LANDS

    override val inputs: List<Input> get() = listOf(Input.Start(emptyMap()))

    override val pending: Decision<*, *>?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> Decision(
                "scene:$at", ActorId.PLAYER, ground.ruled, ground.offered.map { Option(Option.Id(it.id), it.ruled) }, visitedOn,
            )
            is Ground.End -> null
        }

    override val prompt: String?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> ground.prompt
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

    override val told: List<String> get() = lines.filter { it.kind == Line.Kind.Scene }.map { it.text }

    override val story: List<Line> get() = emptyList()

    override val leads: List<Lead> get() = emptyList()

    override val choices: List<ChoiceGroup>
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> ground.ways.groupBy { it.group }.map { (heading, ways) ->
                ChoiceGroup(heading, ways.map { ChoiceGroup.Choice(Option.Id(it.id), it.label, it.detail) })
            }
            is Ground.End -> emptyList()
        }

    override val actions: List<ChoiceGroup.Choice>
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> ground.actions.map { ChoiceGroup.Choice(Option.Id(it.id), it.label, it.detail) }
            is Ground.End -> emptyList()
        }

    override val party: List<Sheet> get() = lands.party

    override val card: Card?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> ground.card
            is Ground.End -> null
        }

    override val combat: Combat?
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> ground.fight
            is Ground.End -> null
        }

    override val shop: Shop? get() = null

    override val creation: Creation? get() = null

    override val rolls: List<List<Roll>> get() = emptyList()

    override val endsEarly: Set<Option.Id> get() = emptySet()

    override val ending: String? get() = null

    override val sceneTitle: String? get() = null

    override val picture: PicturePath? get() = null

    override val ambience: Ambience get() = Ambience.None

    override val reading: SoundPath? get() = null

    override val playerDied: Boolean
        get() = when (val ground = lands.at(at)) {
            is Ground.Crossing -> false
            is Ground.End -> ground.playerDied
        }

    override fun answer(option: Option.Id): Answered = when (val ground = lands.at(at)) {
        is Ground.Crossing -> ground.offered.firstOrNull { it.id == option.value }
            ?.let { Answered.Next(copy(at = it.to, lines = it.telling)) }
            ?: Answered.Refused(Step.Refused.NotOffered(option))
        is Ground.End -> Answered.Refused(Step.Refused.NothingWaiting)
    }

    // It has no rule system, so no tactics to suggest.
    override fun suggested(dice: Dice): Option.Id? = null

    override fun replayed(): Replayed = error("The black box replays nothing")

    override fun saved(): SavedText = error("A visit is kept as it is")
}

/** A run through these lands from [seed], at its start, telling of where it starts. */
internal fun Lands.visitFrom(seed: Seed): Visit = Visit(this, seed, start, listOf(scene(at(start).text)))
