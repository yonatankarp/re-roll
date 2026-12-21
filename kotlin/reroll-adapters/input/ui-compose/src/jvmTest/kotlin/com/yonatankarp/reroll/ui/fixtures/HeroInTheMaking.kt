// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.turn.Step

/** What the scene says while the player picks a way in. */
const val CHOOSE_YOUR_CHARACTER = "Choose your character."

/** What the scene says while the player builds a hero step by step. */
const val MAKE_YOUR_HERO = "Make your hero."

/** The way in that builds a hero step by step. */
val BUILD = Option.Id("build")

/** The way on from a step of building a hero. */
val NEXT = Option.Id("next")

/** Taking the hero as it stands, which every step of building one lists among the decision's options. */
val ACCEPT = Option.Id("accept")

/**
 * A session of making a hero on the old road, standing at the moment of the goblin ambush recorded as [at]: it shows
 * that moment's step of making, or [creation] in its place, the scene saying to choose a character while there are ways
 * in and to make one after; its choices are the recorded decision's options, as a session lists them, each under the
 * label of the step's own pick for it where there is one, though a step of making a hero is drawn in their place.
 * Answering an option [ways] names walks on to the moment it names, the walk along the road one way further; any other
 * is refused. The rest is the [walk]'s, which has no party unless one is given, as no recorded step of making has.
 */
data class HeroInTheMaking(
    val at: String,
    val ways: Map<Option.Id, String> = emptyMap(),
    override val creation: Creation = RecordedView.of(at).creation,
    private val walk: Walk = aWalkOnTheOldRoad(party = emptyList()),
) : Session by walk {
    override val scene: String get() = if (creation.doors.isEmpty()) MAKE_YOUR_HERO else CHOOSE_YOUR_CHARACTER

    override val lines: List<Line> get() = listOf(Line(Line.Kind.Scene, scene))

    override val choices: List<ChoiceGroup>
        get() = listOf(
            ChoiceGroup(null, RecordedView.of(at).decision.options.map { option -> ChoiceGroup.Choice(option, labelOf(option), null) }),
        )

    private fun labelOf(option: Option.Id): String = creation.choices.find { it.option == option }?.label ?: option.value

    override fun answer(option: Option.Id): Answered =
        ways[option]?.let { Answered.Next(HeroInTheMaking(it, ways, walk = walk.walkedTo("road"))) }
            ?: Answered.Refused(Step.Refused.Unplayable("Not a way on from $at"))
}

/**
 * Runs begun making a hero at the moment recorded as [at], or with [creation] in its place, each walking on by [ways],
 * with no party beside it unless [party] is given, as no recorded step of making one has.
 */
fun makingAHero(
    at: String,
    ways: Map<Option.Id, String> = emptyMap(),
    creation: Creation = RecordedView.of(at).creation,
    party: List<Sheet> = emptyList(),
): StartRun =
    object : StartRun {
        override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>) =
            Started.Playing(HeroInTheMaking(at, ways, creation, aWalkOnTheOldRoad(party = party)))
    }

/** The way of setting the scores by spending points. */
val POINT_BUY = Option.Id("method:pointBuy")

/**
 * The abilities step with the scores set by spending points and every point spent, built by hand from the recorded step
 * with the standard array, since no recording reached it: point buy chosen, its steppers titled for it, and no score
 * raised further.
 */
fun thePointBuySpent(): Creation {
    val standard = RecordedView.of("creation-abilities").creation
    val groups = standard.groups.mapIndexed { place, group ->
        val choices = if (place == 0) group.choices.map { it.copy(selected = it.option == POINT_BUY) } else group.choices
        Creation.Group(group.title, group.note, group.layout, choices, group.folded)
    }
    val steppers = Creation.Steppers(
        "Point buy", "0 of 27 points left. Scores run from 8 to 15.",
        requireNotNull(standard.steppers).rows.map { it.copy(plus = null) },
    )
    return Creation(
        standard.steps, standard.heading, standard.intro, standard.choices, standard.summary, standard.doors, groups, steppers,
        standard.hero, standard.review, standard.next,
    )
}

/** The name the hero goes by while its name is asked, as the goblin ambush's elf wizard was named. */
const val EDRIC = "Edric Quill"

/**
 * The step that asks the hero's name, the recorded one with the field D&D draws there since: the hero going by
 * [EDRIC], a name typed after `name:` and no longer than 40 characters.
 */
fun theNameAsked(): Creation = with(RecordedView.of("creation-name").creation) {
    Creation(steps, heading, intro, choices, summary, doors, groups, steppers, hero, review, next, Creation.Name(EDRIC, "name:", TextAnswer("Name", 40)))
}
