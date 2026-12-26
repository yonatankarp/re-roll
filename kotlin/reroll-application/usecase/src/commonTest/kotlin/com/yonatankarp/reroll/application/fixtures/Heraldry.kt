package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

internal val MERCY = SystemSetting.Id("mercy")

/** The mercy the heralds show: lenient, which lets a knight take back a choice, or strict, unless chosen. */
private val THE_MERCY = SystemSetting(
    MERCY, "Mercy",
    listOf(Option(Option.Id("lenient"), "Lenient"), Option(Option.Id("strict"), "Strict")),
    Option.Id("strict"),
    forgiving = setOf(Option.Id("lenient")),
)

/** How grand the heralds' pageant is, plain unless chosen: no pageant lets a knight take back a choice. */
private val THE_PAGEANT = SystemSetting(
    SystemSetting.Id("pageant"), "Pageant",
    listOf(Option(Option.Id("grand"), "Grand"), Option(Option.Id("plain"), "Plain")),
    Option.Id("plain"),
)

/**
 * What a knight is asked before the lists, in order: an oath, sworn once and for all, then a crest and a motto, steps
 * of making the knight's arms that can be gone back over.
 */
internal enum class Bearing(val prompt: String, val revisable: Boolean, vararg offered: String) {
    Oath("Swear your oath.", false, "fealty", "vengeance"),
    Crest("Choose your crest.", true, "lion", "stag"),
    Motto("Choose your motto.", true, "valour", "wit"),
    ;

    val options: List<Option> = offered.map { Option(Option.Id(it), it.replaceFirstChar(Char::uppercase)) }
}

/** The knight's arms: what each bearing was answered with, and the die the herald rolled for it, in turn. */
internal data class Arms(val borne: List<Borne>) : SystemState

/** The knight takes up [option] as their [bearing]. */
internal data class Bear(val bearing: Bearing, val option: Option.Id) : SystemFrame

/** The knight took up [option] as their [bearing], and the herald rolled [roll] for it. */
internal data class Borne(val bearing: Bearing, val option: Option.Id, val roll: Int) : SystemEvent

/** Asked for a [bearing]. */
internal data class Asked(val bearing: Bearing) : Resume<Bear> {
    override fun answered(answer: Option.Id): Bear = Bear(bearing, answer)
}

/**
 * Heraldry: before anything else the knight answers each bearing in turn, the herald rolling a d6 for each; then the
 * story goes on. Its one setting is the heralds' mercy.
 */
internal object Heraldry : GameSystem<Arms, Nothing, Nothing, Bear, Nothing, Nothing, Borne, Asked>(
    SystemDefinition(
        PluginId.of("heraldry"), Version.of("1.0.0"), CaretRange.of("^1"),
        Outcomes(listOf(Outcomes.Key("hailed")), emptyMap()), emptyMap(), listOf(THE_MERCY, THE_PAGEANT),
    ),
) {
    override fun createRun(setup: RunSetup) = Arms(emptyList())

    override fun nextDecision(state: Arms): Decision<Bear, Asked>? = Bearing.entries.getOrNull(state.borne.size)?.let { bearing ->
        Decision(bearing.name.lowercase(), ActorId.PLAYER, bearing.prompt, bearing.options, Asked(bearing), bearing.revisable)
    }

    override fun runFrame(frame: Bear, state: Arms, dice: Dice): SystemResult<Borne, Bear, Asked> =
        SystemResult(listOf(Occurrence.Own(Borne(frame.bearing, frame.option, dice.roll(6)))))

    override fun applyEvent(state: Arms, event: Borne): Arms = Arms(state.borne + event)

    override fun decidePolicy(decision: Decision<Bear, Asked>, state: Arms, dice: Dice) = decision.options.first().id

    // Nothing reaches any of these: none of what each is handed can be made.
    override fun holds(predicate: Nothing, state: Arms) = predicate

    override fun decideCheck(asked: Nothing, state: Arms, dice: Dice) = asked

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: Arms, dice: Dice) = encounter

    override fun applyEffect(effect: Nothing, state: Arms, dice: Dice) = effect
}
