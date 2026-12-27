package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.story.scene.Rules

/**
 * A rule system that rolls nothing: every check comes out as [check], which need not be an outcome any system
 * declares, with a GM opportunity and a point of luck lost, and every encounter is over as soon as it starts, ended
 * as [fight], the player's luck changed by [blow] in between when there is one. Either asks for [next], frames and
 * decisions of the d6 system's own. Luck is the d6 system's, as [luck] has it. It remembers each check and each
 * encounter it was handed.
 */
internal class ScriptedRules(
    private val check: String,
    private val fight: Encounter.Outcome = Encounter.Outcome.Victory,
    private val next: List<Next<D6Frame, ChooseCost>> = emptyList(),
    luck: Int? = null,
    private val blow: Int? = null,
) : Rules<GainLuck, HasLuck, D6Check, D6Encounter, D6Made> {
    private val d6 = d6Rules(luck)
    private val resolved = mutableListOf<D6Check>()
    private val begun = mutableListOf<Pair<String, Encounter.Options>>()
    val checks: List<D6Check> get() = resolved
    val started: List<Pair<String, Encounter.Options>> get() = begun

    override fun holds(predicate: HasLuck): Boolean = d6.holds(predicate)

    override fun apply(effect: GainLuck): D6Made = d6.apply(effect)

    override fun resolve(check: D6Check, dice: Dice): Rules.Resolved<D6Made> {
        resolved += check
        return Rules.Resolved(Outcomes.Key(this.check), SystemResult(CHECK_EVENTS, next))
    }

    override fun start(encounter: D6Encounter, options: Encounter.Options): D6Made {
        begun += encounter.id.value to options
        return SystemResult(
            listOfNotNull(
                Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id)),
                blow?.let { Occurrence.Own(LuckChanged(ActorId.PLAYER, it)) },
                Occurrence.Told(NarrativeEvent.EncounterEnded(encounter.id, fight)),
            ),
            next,
        )
    }

    companion object {
        /** What every check here gives beside its outcome, in this order. */
        val CHECK_EVENTS: List<Occurrence<LuckChanged>> =
            listOf(Occurrence.Told(NarrativeEvent.GmOpportunity), Occurrence.Own(LuckChanged(ActorId.PLAYER, -1)))
    }
}
