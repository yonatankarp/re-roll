// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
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

/**
 * A session of a walk along [stops] from [seed], standing at [at], with the party's [sheets] beside it, each one's hit
 * points as the fight going on has them where it has that member, as a session shows both of one state, having told [past] at the
 * stops before and taken [taken] ways, the last from [before], which it goes back to where it is [forgiving], showing the [card], [shop] or [creation] given, none unless said, and the [rolls]
 * given, none unless said, and what its ending counts ([tally]), nothing unless said, the [fight] going on wherever its
 * stop draws none of its own: it shows the stop's scene, lines, choices, rests, leads and ending, its story the past
 * and the stop's lines, and answering a choice walks on to where the stop's way leads, or is refused in the stop's
 * words. Its inputs are one for its start and one for each way taken, the last the answer named where a test names
 * one ([answered]), the others' kinds never read. The decision it waits on asks what its stop asks and offers its
 * choices, and the [credits] its content asks to be given are none unless said, nor is it [unforgiving] unless said. What the screen never reads, such as
 * the scenes visited, it holds nothing of.
 */
data class Walk(
    val stops: Map<String, Stop>,
    override val seed: Seed,
    val at: String,
    val sheets: List<Sheet> = listOf(ASH, WREN),
    val past: List<Line> = emptyList(),
    val taken: Int = 0,
    override val card: Card? = null,
    override val shop: Shop? = null,
    override val creation: Creation? = null,
    override val rolls: List<List<Roll>> = emptyList(),
    override val tally: List<String> = emptyList(),
    val fight: Combat? = null,
    val forgiving: Boolean = false,
    val before: Walk? = null,
    val answered: Option.Id? = null,
    override val credits: List<String> = emptyList(),
    override val unforgiving: Boolean = false,
) : Session {
    private val stop: Stop get() = stops.getValue(at)

    override val adventure: PluginId get() = PluginId.of(THE_OLD_ROAD)

    override val inputs: List<Input>
        get() = List(taken + 1) { Input.Start(emptyMap()) }.dropLast(if (answered == null) 0 else 1) +
            listOfNotNull(answered?.let { Input.Answer(THE_WAY, it) })

    // Asking of the stop's choices in the rules' own terms, none where it offers none or the story is over.
    override val pending: Decision<*, *>?
        get() = stop.choices.flatMap { it.choices }.map { Option(it.option, it.label) }.takeIf { stop.ended == null && it.isNotEmpty() }
            ?.let { Decision("walk:$at", ActorId.PLAYER, "walk:$at asks", it, walkedOn) }

    // What the stop asks of its choices in the words drawn for it, the scene's own where it asks nothing of its own.
    override val prompt: String? get() = pending?.let { stop.prompt ?: stop.scene }

    override val ended: EndReason? get() = stop.ended

    override val scene: String get() = stop.scene

    override val standsIn: Scene.Id? get() = stop.standsIn

    override val visited: Set<Scene.Id> get() = emptySet()

    override val scenes: List<Scene.Id> get() = emptyList()

    override val told: List<String> get() = stop.lines.filter { it.kind == Line.Kind.Scene }.map { it.text }

    override val lines: List<Line> get() = stop.lines

    override val story: List<Line> get() = past + stop.lines

    override val leads: List<Lead> get() = stop.leads

    override val choices: List<ChoiceGroup> get() = stop.choices

    override val rests: List<ChoiceGroup.Choice> get() = stop.rests

    override val undoable: Boolean get() = forgiving && before != null

    override fun undone(): Undone = when {
        before == null -> Undone.Refused(Undone.Reason.NothingToUndo)
        !forgiving -> Undone.Refused(Undone.Reason.NotAllowed)
        else -> Undone.Back(before)
    }

    override val combat: Combat? get() = stop.combat ?: fight

    // The sheets and the fight are often recorded at different moments, so the fight's hit points win.
    override val party: List<Sheet> get() = sheets.map { it.hurtAsIn(combat) }

    override val cues: List<Cue> get() = stop.cues

    override val playerDied: Boolean get() = stop.playerDied

    override val endsEarly: Set<Option.Id> get() = stop.endsEarly

    override val ending: String? get() = stop.ending

    override val picture: PicturePath? get() = stop.picture

    override val sceneTitle: String? get() = stop.title

    override val ambience: Ambience get() = stop.ambience

    override val reading: SoundPath? get() = stop.reading

    override fun answer(option: Option.Id): Answered =
        stop.ways[option]?.let { Answered.Next(walkedTo(it)) }
            ?: Answered.Refused(Step.Refused.Unplayable(stop.refusals.getValue(option)))

    // It has no rule system, so no tactics to suggest.
    override fun suggested(dice: Dice): Option.Id? = null

    /** This walk gone on to [stop], what it told so far its past, one more way taken, and the rolls the way there made. */
    fun walkedTo(stop: String): Walk =
        copy(at = stop, past = story, taken = taken + 1, before = this, answered = null, rolls = rolls + listOf(stops.getValue(stop).rolled))

    override fun replayed(): Replayed = error("A walk is never played again")

    override fun saved(): SavedText = error("A walk is never kept")
}

/**
 * This sheet with its Hit Points as [fight]'s turn order tells them of the same member, as it stands where it tells none;
 * a sheet whose member the fight names otherwise fails, as a fixture pairing two runs' parties.
 */
private fun Sheet.hurtAsIn(fight: Combat?): Sheet {
    val fighter = fight?.fighters?.firstOrNull { it.id == actor } ?: return this
    check(fighter.name == title) { "The sheet of $title stands for ${fighter.name} in the fight" }
    val (now, max) = fighter.details.firstNotNullOfOrNull(HP_OF::matchEntire)?.destructured ?: return this
    return Sheet(actor, title, subtitle, summary.map { if (it.label == "HP") it.copy(value = "$now/$max") else it }, tags, sections, nextFight)
}

/** How the turn order tells an ally's hit points, such as "HP 7 of 8". */
private val HP_OF = Regex("HP (\\d+) of (\\d+)")

/** The decision every answer along a walk is given to, which nothing reads. */
private const val THE_WAY = "the way"

/** A walk along the old road from [seed], standing at [at], the road itself unless said, which takes a choice back where [forgiving]. */
fun aWalkOnTheOldRoad(seed: String = "1", at: String = "road", party: List<Sheet> = listOf(ASH, WREN), forgiving: Boolean = false): Walk =
    Walk(THE_ROAD_STOPS, Seed(seed), at, party, forgiving = forgiving)

/** A walk on the old road from [seed] that has taken the hill path from the road into the fight. */
fun aWalkIntoTheFight(seed: String = "1"): Walk =
    aWalkOnTheOldRoad(seed).walkedTo("fight")

private val walkedOn = Resume<Frame> { error("A walk answers its decisions itself") }
