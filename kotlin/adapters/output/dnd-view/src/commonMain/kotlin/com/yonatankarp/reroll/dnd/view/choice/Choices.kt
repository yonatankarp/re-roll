package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A decision's options as the player sees them: a full turn in a fight grouped under headings, each option with its
 * small print, anything else one plain list, each option in the words of what it does and naming who and what it is
 * about.
 */
internal class Choices(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> = when (pending) {
        is Pending.OfStory -> plain(pending.decision.options.map { it.id to it.label })
        is Pending.OfSystem -> ofSystem(pending.decision, state)
    }

    private fun ofSystem(decision: Decision<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> {
        val worded = worded(decision.resume, state)
        val options = decision.options.map { it.id to worded.getValue(it.id) }
        return when (val resume = decision.resume) {
            is TurnOf -> grouped(resume, options, state) ?: plain(options)
            is ChooseCharacter, is GearChoice, is LevelChoice, is MakeHero, is MissedAttack, is InitiativeSwap, is MoveTo,
            is PickTargets, is ShopChoice, is ShortRestChoice, is AimArea,
            -> plain(options)
        }
    }

    /** The words for each option [resume] offers, by the option's id, worded from what it holds. */
    private fun worded(resume: DndResume, state: DndState): Map<Option.Id, String> {
        val asked = AskedWords(names, state)
        return when (resume) {
            is TurnOf -> TurnWords(names, resume.actor, state).let { words ->
                resume.choices.associate { it.option.id to words.of(it) }
            }
            is ChooseCharacter -> asked.of(resume)
            is GearChoice -> asked.of(resume)
            is LevelChoice -> asked.of(resume)
            is MakeHero -> asked.of(resume)
            is MissedAttack -> asked.of(resume)
            is InitiativeSwap -> asked.of(resume)
            is MoveTo -> asked.of(resume)
            is PickTargets -> asked.of(resume)
            is ShopChoice -> asked.of(resume)
            is ShortRestChoice -> asked.of(resume)
            is AimArea -> asked.of(resume)
        }
    }

    /**
     * A turn in a fight under its headings, in the order drawn; null, for one plain list, outside a fight, for a
     * creature that is neither a monster nor a character, or for a turn that offers none of the creature's actions.
     */
    private fun grouped(turn: TurnOf, options: List<Pair<Option.Id, String>>, state: DndState): List<ChoiceGroup>? {
        val actor = state.actors[turn.actor]
        if (state.combat == null || actor == null || (actor.build == null && actor.monster == null)) return null
        if (turn.choices.none(Heading::isAction)) return null
        val levels = actor.spells(rulebook).associate { it.id to it.level }
        val headings = turn.choices.associate { it.option.id to Heading.of(it, levels::getValue) }
        val print = SmallPrint(rulebook, words, actor)
        val details = turn.choices.associate { it.option.id to print.of(it) }
        return options.groupBy { (id, _) -> headings.getValue(id) }.entries.sortedBy { it.key }.map { (heading, chosen) ->
            ChoiceGroup(heading.title, chosen.map { (id, label) -> ChoiceGroup.Choice(id, label, details.getValue(id)) })
        }
    }

    private fun plain(options: List<Pair<Option.Id, String>>): List<ChoiceGroup> =
        listOf(ChoiceGroup(null, options.map(::choice)))

    private fun choice(option: Pair<Option.Id, String>) = ChoiceGroup.Choice(option.first, option.second, null)
}
