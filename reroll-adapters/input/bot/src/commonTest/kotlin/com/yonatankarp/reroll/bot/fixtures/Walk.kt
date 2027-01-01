// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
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
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/** The start a walk begins with: no setting chosen. */
internal val START: Input = Input.Start(emptyMap())

// A walk answers through itself, so nothing ever resumes a decision of its own.
private val walkedOn = Resume<Frame> { error("A walk answers its decisions itself") }

/**
 * A session of a run along [trail] from [seed]: [inputs] put in so far, standing at [at], having entered [been] in
 * that order. Two walks that stand in the same place, got there the same way, are equal, and so are their saves.
 */
internal data class Walk(
    val trail: Trail,
    override val seed: Seed,
    override val inputs: List<Input>,
    val at: String,
    val been: List<String>,
) : Session {
    override val adventure: PluginId get() = PluginId.of("trail")

    override val pending: Decision<*, *>?
        get() = when (val place = trail.at(at)) {
            is Place.Fork -> Decision("scene:$at", ActorId.PLAYER, at, place.ways.map { Option(Option.Id(it.first), it.first) }, walkedOn)
            is Place.End -> null
        }

    override val ended: EndReason?
        get() = when (val place = trail.at(at)) {
            is Place.Fork -> null
            is Place.End -> place.reason
        }

    override val scene: String get() = at

    override val told: List<String> get() = listOf(at)

    // The bot reads only the decision and where the walk stands, never what is drawn around them.
    override val lines: List<Line> get() = emptyList()

    override val story: List<Line> get() = emptyList()

    override val leads: List<Lead> get() = emptyList()

    override val choices: List<ChoiceGroup> get() = emptyList()

    override val rests: List<ChoiceGroup.Choice>
        get() = when (val place = trail.at(at)) {
            is Place.Fork -> place.ways.filter { it.first in place.rests }.map { ChoiceGroup.Choice(Option.Id(it.first), it.first, null) }
            is Place.End -> emptyList()
        }

    override val actions: List<ChoiceGroup.Choice>
        get() = when (val place = trail.at(at)) {
            is Place.Fork -> place.actions.map { ChoiceGroup.Choice(Option.Id(it), it, null) }
            is Place.End -> emptyList()
        }

    override val party: List<Sheet> get() = emptyList()

    override val card: Card? get() = null

    override val shop: Shop? get() = null

    override val creation: Creation? get() = null

    override val rolls: List<List<Roll>> get() = emptyList()

    override val playerDied: Boolean get() = false

    override val endsEarly: Set<Option.Id> get() = emptySet()

    override val ending: String? get() = null

    override val sceneTitle: String? get() = null

    override val picture: PicturePath? get() = null

    override val ambience: Ambience get() = Ambience.None

    override val reading: SoundPath? get() = null

    override val standsIn: Scene.Id? get() = sceneOrNone(at)

    override val visited: Set<Scene.Id> get() = been.mapNotNull(::sceneOrNone).toSet()

    override val scenes: List<Scene.Id> get() = trail.places.mapNotNull { sceneOrNone(it.first) }

    override fun answer(option: Option.Id): Answered = when (val place = trail.at(at)) {
        is Place.Fork -> place.ways.firstOrNull { it.first == option.value }
            ?.let { (_, next) -> Answered.Next(copy(inputs = inputs + Input.Answer("scene:$at", option), at = next, been = been + next)) }
            ?: Answered.Refused(Step.Refused.NotOffered(option))
        is Place.End -> Answered.Refused(Step.Refused.NothingWaiting)
    }

    // It has no rule system, so no tactics to suggest.
    override fun suggested(dice: Dice): Option.Id? = null

    // A walk has no chance in it, so played again it is the same run.
    override fun replayed(): Replayed = Replayed.Again(this, same = true)

    override fun saved(): SavedText = error("A walk is never kept")
}

/** A walk along [trail] from [seed], at its start, begun with the options chosen for [settings]. */
internal fun Trail.walkedFrom(seed: String, settings: Map<SystemSetting.Id, Option.Id> = emptyMap()): Walk =
    Walk(this, Seed(seed), listOf(Input.Start(settings)), start, listOf(start))
