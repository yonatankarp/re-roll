package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DIFFICULTY
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.REARGUARD_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.optionFor
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.dnd.system.setup
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

// The shipped goblin-ambush fights played from the choice of a pregen to their end by a fixed script, as the rules
// have always played them: each creature attacks the first foe its turn offers with a weapon, a stat block's action,
// a bare hand or a spell, and otherwise rolls its Death Saving Throw, ends its turn, declines or takes the first
// option. Everything the view shows on the way is kept: the line for each thing that happened, each decision's choices
// and the party's sheets before the choice, after it and at the end.

/** A shipped fight to play: where, with which pregen, at what difficulty, and on which seed. */
enum class ShownFight(val encounter: String, val pregen: String, val difficulty: String, val seed: String) {
    RoadsideAsTheCleric("roadside", "cleric", "normal", "replay-0"),
    RearguardAsTheCleric("rearguard", "cleric", "normal", "replay-1"),
    RoadsideAsTheFighterOnStory("roadside", "fighter", "story", "replay-2"),
    RearguardAsTheFighterOnHard("rearguard", "fighter", "hard", "replay-3"),
}

/** What the view showed of a fight played: each line told, each decision's choices, and the sheets as kept. */
class Shown(val lines: List<String>, val asked: List<Asked>, val sheets: List<List<Sheet>>, val diedAtTheEnd: Boolean)

/** A decision asked on the way: its id, the options it offered, and the choices the view drew of them. */
class Asked(val decision: String, val options: List<Option.Id>, val choices: List<ChoiceGroup>)

private val FIGHTS = mapOf("roadside" to ROADSIDE_FIGHT, "rearguard" to REARGUARD_FIGHT)
private val PREGENS = mapOf("cleric" to SRD_CLERIC, "fighter" to SRD_FIGHTER)

/** [fight] played by the script, with [view] showing each step. */
fun shown(fight: ShownFight, view: DndView = DndView(SRD_RULEBOOK, ShippedWords)): Shown {
    val lines = mutableListOf<String>()
    val asked = mutableListOf<Asked>()
    val sheets = mutableListOf<List<Sheet>>()
    var state = THE_RULES.createRun(setup(mapOf(DIFFICULTY to Option.Id(fight.difficulty))))
    fun tell(events: List<Occurrence<DndEvent>>) = events.forEach { occurrence ->
        view.line(occurrence, state)?.let { lines += it }
        state = state.after(listOf(occurrence))
    }
    fun answer(decision: Decision<DndFrame, DndResume>): DndFrame {
        asked += Asked(decision.id, decision.options.map { it.id }, view.choices(Pending.OfSystem(decision), state))
        return decision.answered(state.scripted(decision))
    }
    sheets += view.party(state)
    val choose = requireNotNull(THE_RULES.nextDecision(state))
    asked += Asked(choose.id, choose.options.map { it.id }, view.choices(Pending.OfSystem(choose), state))
    tell(THE_RULES.runFrame(choose.answered(optionFor(PREGENS.getValue(fight.pregen))), state, seeded("x")).events)
    sheets += view.party(state)
    tell(THE_RULES.startEncounter(FIGHTS.getValue(fight.encounter), NO_WAY_OUT, state, seeded("start-0")).events)
    val dice = seeded(fight.seed)
    val frames = ArrayDeque<DndFrame>()
    repeat(MOST_STEPS) {
        if (frames.isEmpty()) frames.addFirst(answer(THE_RULES.nextDecision(state) ?: return@repeat))
        val result = THE_RULES.runFrame(frames.removeFirst(), state, dice)
        tell(result.events)
        if (Occurrence.Told(NarrativeEvent.PartyDefeated) in result.events) {
            return Shown(lines, asked, sheets + listOf(view.party(state)), view.playerDied(state))
        }
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> frames.addFirst(answer(next.decision))
            }
        }
        if (state.combat == null && frames.isEmpty()) {
            return Shown(lines, asked, sheets + listOf(view.party(state)), view.playerDied(state))
        }
    }
    error("$fight did not end")
}

/** The script's answer: the first attack at a foe on offer, else a Death Saving Throw, a pass, a decline or the first. */
private fun DndState.scripted(decision: Decision<DndFrame, DndResume>): Option.Id {
    val side = actors[decision.actor]?.side
    val ids = decision.options.map { it.id }
    val attack = ids.firstOrNull { id ->
        val (action, target) = id.value.split('|').let { it.first() to it.getOrNull(1) }
        ATTACKS.containsMatchIn(action) && target != null && actors[ActorId(target)]?.let { it.side != side } == true
    }
    return attack ?: ids.firstOrNull { it.value == "deathSave" } ?: ids.firstOrNull { it.value == "pass" }
        ?: ids.firstOrNull { it.value == "decline" } ?: ids.first()
}

private val ATTACKS = Regex("^(weapon:|monster:|unarmed-strike|spell:)")

private const val MOST_STEPS = 400
