package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private typealias Result = SystemResult<DndEvent, DndFrame, ChooseCharacter>

/**
 * The D&D 5.5e rules, built for one run from that run's [rulebook]. So far a run is the player choosing a character and
 * that character making the scenes' checks; there are no encounters yet.
 */
class DndSystem(private val rulebook: Rulebook) :
    GameSystem<DndState, DndCheck, Nothing, DndFrame, DndEffect, DndPredicate, DndEvent, ChooseCharacter>(DEFINITION) {
    /**
     * The party as it sets out: the player with no character yet, at 1 Hit Point, at the difficulty chosen.
     *
     * Throws for a party with a companion. Companions are built with a class of their own only once characters can be
     * made; until then such a party is a run these rules can't start, never one started without them, and the kernel
     * has no typed way yet for a system to refuse a run.
     */
    override fun createRun(setup: RunSetup): DndState {
        require(setup.party.none { it.role == RunSetup.Member.Role.Companion }) {
            "These rules can't build a companion yet"
        }
        val chosen = DIFFICULTY.resolve(setup.settings[DIFFICULTY.id])
        val difficulty = Difficulty.entries.first { DIFFICULTY_OPTIONS.getValue(it).id == chosen }
        return DndState(setup.party.map { freshPlayer(it.id) }, difficulty = difficulty)
    }

    /** A check of a scene is made by the player's character, which must have been chosen. */
    override fun decideCheck(
        asked: DndCheck,
        state: DndState,
        dice: Dice,
    ): CheckResult<DndEvent, DndFrame, ChooseCharacter> {
        val player = checkNotNull(state.actors[ActorId.PLAYER]) { "There is no player in the run" }
        val build = checkNotNull(player.build) { "The player has no character yet" }
        val rolled = player.rollCheck(build, player.armourWorn(rulebook), asked, dice)
        if (rolled.success) return CheckResult(SUCCESS, listOf(Occurrence.Own(rolled)))
        return CheckResult(FAILURE, listOf(Occurrence.Own(rolled), Occurrence.Told(NarrativeEvent.GmOpportunity)))
    }

    override fun startEncounter(encounter: Nothing, options: Encounter.Options, state: DndState, dice: Dice): Result =
        encounter

    override fun runFrame(frame: DndFrame, state: DndState, dice: Dice): Result = when (frame) {
        is DndFrame.CharacterChosen -> {
            val pregen = frame.pregen
            val chosen = DndEvent.CharacterChosen(ActorId.PLAYER, pregen.build, pregen.equipment, pregen.build.maxHp)
            SystemResult(events = listOf(Occurrence.Own(chosen)))
        }
    }

    override fun applyEffect(effect: DndEffect, state: DndState, dice: Dice): Result = when (effect) {
        DndEffect.GrantInspiration ->
            SystemResult(events = listOf(Occurrence.Own(DndEvent.InspirationGranted(ActorId.PLAYER))))
    }

    override fun holds(predicate: DndPredicate, state: DndState): Boolean = when (predicate) {
        DndPredicate.HasInspiration -> state.actors[ActorId.PLAYER]?.heroicInspiration ?: false
    }

    override fun applyEvent(state: DndState, event: DndEvent): DndState = state.apply(event)

    /** Only the player chooses a character, so no choice here is ever the policy's to answer. */
    override fun decidePolicy(decision: Decision<DndFrame, ChooseCharacter>, state: DndState, dice: Dice): Option.Id =
        error("The player chooses their own character")

    /** Until the player has a character, choosing one is all there is to do. */
    override fun nextDecision(state: DndState): Decision<DndFrame, ChooseCharacter>? {
        val player = state.actors[ActorId.PLAYER] ?: return null
        if (player.build != null) return null
        val choice = ChooseCharacter(rulebook.pregens)
        return Decision(CHOOSE_CHARACTER, ActorId.PLAYER, "Choose your character.", choice.options, choice)
    }

    private companion object {
        val SUCCESS = Outcomes.Key("success")
        val FAILURE = Outcomes.Key("failure")

        val DIFFICULTY_OPTIONS = mapOf(
            Difficulty.Story to Option(Option.Id("story"), "Story"),
            Difficulty.Normal to Option(Option.Id("normal"), "Normal"),
            Difficulty.Hard to Option(Option.Id("hard"), "Hard"),
        )

        val DIFFICULTY = SystemSetting(
            SystemSetting.Id("difficulty"),
            "Difficulty",
            Difficulty.entries.map { DIFFICULTY_OPTIONS.getValue(it) },
            DIFFICULTY_OPTIONS.getValue(Difficulty.Normal).id,
        )

        val DEFINITION = SystemDefinition(
            id = PluginId.of("dnd5.5e"),
            version = Version.of("1.0.0"),
            sdk = CaretRange.of("^1"),
            outcomes = Outcomes(listOf(SUCCESS, FAILURE)),
            // Nothing reads the content kinds yet: the content adapter that will is still to come.
            contentKinds = emptyMap(),
            settings = listOf(DIFFICULTY),
        )

        const val CHOOSE_CHARACTER = "dnd5.5e:chooseCharacter"
    }
}

/** A party member as the run starts: no character, 1 Hit Point, a whole turn, and nothing carried. */
private fun freshPlayer(id: ActorId) = Actor(
    id = id,
    side = Actor.Side.Party,
    hp = 1,
    tempHp = 0,
    deathSaves = Actor.DeathSaves.None,
    effects = emptyList(),
    exhaustion = Actor.Exhaustion.of(0),
    budget = Actor.Budget(action = true, bonusAction = true, reaction = true),
    usedThisTurn = emptyList(),
    spent = Actor.Spent.Nothing,
    inventory = Actor.Inventory(emptyList(), emptyList()),
    build = null,
    heroicInspiration = false,
)
