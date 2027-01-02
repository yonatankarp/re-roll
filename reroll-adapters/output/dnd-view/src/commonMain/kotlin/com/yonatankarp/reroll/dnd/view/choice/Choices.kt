package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastBetweenFights
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.Odds
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.castsBetweenFights
import com.yonatankarp.reroll.dnd.system.oddsOf
import com.yonatankarp.reroll.dnd.system.restsBetweenChoices
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.coins
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A decision's options as the player sees them: a full turn in a fight grouped under headings, each option with its
 * small print and, on the party's turn, the odds of it going their way, a scene's rests with what each does in small print, anything else one plain list, each option in the words of what it does and naming who and what it is
 * about.
 */
internal class Choices(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> = when (pending) {
        is Pending.OfStory -> {
            val details = state.restsBetweenChoices().associate { it.offered.id to it.detail }
            val casts = state.castsBetweenFights(rulebook).associate { it.option.id to castWords(it, state) }
            listOf(
                ChoiceGroup(
                    null,
                    pending.decision.options.map {
                        ChoiceGroup.Choice(it.id, casts[it.id] ?: it.label, details[it.id]?.takeIf { _ -> it.id in pending.rests })
                    },
                ),
            )
        }
        is Pending.OfSystem -> ofSystem(pending.decision, state)
    }

    /** A cast between fights in words: "Cast Cure Wounds", or by a companion "Bram: cast Mage Armor as a ritual". */
    private fun castWords(cast: CastBetweenFights, state: DndState): String {
        val spell = names.nameOf(cast.spell.id.content) + if (cast.ritual) " as a ritual" else ""
        return if (cast.caster == ActorId.PLAYER) "Cast $spell" else "${names.of(cast.caster, state)}: cast $spell"
    }

    private fun ofSystem(decision: Decision<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> {
        val worded = worded(decision.resume, decision.options, state)
        val options = decision.options.map { it.id to worded.getValue(it.id) }
        return when (val resume = decision.resume) {
            is TurnOf -> grouped(resume, options, state) ?: plain(options)
            is ShopChoice -> shop(resume, worded)
            is LevelChoice -> listOf(
                ChoiceGroup(
                    null,
                    resume.offered.map { (pick, option) ->
                        ChoiceGroup.Choice(option.id, worded.getValue(option.id), pick.smallPrint)
                    },
                ),
            )
            is ReactionOffer -> reaction(resume, options, state)
            is ChooseCharacter, is GearChoice, is MakeHero, is MissedAttack, is InitiativeSwap, is CastOn, is MoveTo, is PickTargets,
            is ShortRestChoice, is AimArea, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is ChooseGuidedSkill, is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is LuckOffer, is HitOffer, is PrepareChoice, is HitPointsChoice,
            -> plain(options)
        }
    }

    /**
     * A Reaction's options in one list, under the name of the one an attack hits ("Goblin Warrior 1 is hit") where that
     * is not the hero, whose own needs no name.
     */
    private fun reaction(offer: ReactionOffer, options: List<Pair<Option.Id, String>>, state: DndState): List<ChoiceGroup> {
        val hit = when (val trigger = offer.trigger) {
            is Trigger.Hit -> trigger.hit.target.takeIf { it != ActorId.PLAYER }
            is Trigger.Damaged, is Trigger.Targeted, is Trigger.DamageRolled -> null
        } ?: return plain(options)
        return listOf(ChoiceGroup("${names.of(hit, state)} is hit", options.map(::choice)))
    }

    /**
     * The words for each option [resume] offers, by the option's id, worded from what it holds, or for a choice of
     * prepared spells, from the [options] themselves.
     */
    private fun worded(resume: DndResume, options: List<Option>, state: DndState): Map<Option.Id, String> {
        val asked = AskedWords(rulebook, names, state)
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
            is CastOn -> asked.of(resume)
            is MoveTo -> asked.of(resume)
            is PickTargets -> asked.of(resume)
            is ShopChoice -> asked.of(resume)
            is ShortRestChoice -> asked.of(resume)
            is AimArea -> asked.of(resume)
            is ChooseCommand -> asked.of(resume)
            is ChooseCondition -> asked.of(resume)
            is ChooseForm -> asked.of(resume)
            is ChooseHindrance -> asked.of(resume)
            is ChooseGuidedSkill -> asked.of(resume)
            is ChooseOrbType -> asked.of(resume)
            is ChooseLeap -> asked.of(resume)
            is PrepareChoice -> asked.of(resume, options)
            // The system words both ways itself, the fixed value counted in.
            is HitPointsChoice -> options.associate { it.id to it.label }
            is ReactionOffer -> asked.of(resume)
            is LuckOffer -> asked.of(resume)
            is HitOffer -> asked.of(resume)
            is ChooseRetarget -> asked.of(resume)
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
        val print = SmallPrint(rulebook, words, actor, state.combat)
        val figures = FightFigures(rulebook, actor, names, state)
        val aims = TurnWords(names, turn.actor, state)
        val columns = turn.choices.associate { it.option.id to figures.of(it) }
        // A row's aim tells it from the others of the turn with the same name, in the words its label gives it.
        val alike = columns.values.filterNotNull().groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
        val shown = turn.choices.associate { choice ->
            val routine = (choice as? TurnChoice.Use)?.let(figures::routine)
            val figured = columns.getValue(choice.option.id)?.let { if (it.name in alike) it.copy(aim = aims.aimOf(choice)) else it }
            choice.option.id to ChoiceGroup.Choice(
                choice.option.id, "", listOfNotNull(routine, print.of(choice)).joinToString("\n\n").ifEmpty { null }, figured,
                state.oddsOf(actor, choice, rulebook)?.band,
            )
        }
        val spellLevels = turn.choices.associate { it.option.id to Heading.spellOf(it)?.let(levels::getValue) }
        return options.groupBy { (id, _) -> headings.getValue(id) }.entries.sortedBy { it.key }.map { (heading, chosen) ->
            val note = chosen.mapNotNull { (id, _) -> spellLevels.getValue(id) }.filterNot { it.isCantrip }.minOrNull()?.let { slotsLeft(actor, it) }
            ChoiceGroup(heading.title, chosen.map { (id, label) -> shown.getValue(id).copy(label = label) }, note)
        }
    }

    /** The slots [actor] has left at the lowest level a spell of [level] can be cast with, "2 slots"; null with none left. */
    private fun slotsLeft(actor: Actor, level: Spell.Level): String? {
        val slots = actor.build?.spellSlots ?: return null
        val lowest = slots.levelsLeft { actor.spent[Actor.Resource.SpellSlot(it.value)] }.firstOrNull { it >= level } ?: return null
        val left = slots.counts[lowest.value - 1] - actor.spent[Actor.Resource.SpellSlot(lowest.value)]
        return if (left == 1) "1 slot" else "$left slots"
    }

    /**
     * A stall's wares as it lays them out: what the party can buy, then what it can sell, each under its heading with its
     * price in small print, and leaving last.
     */
    private fun shop(resume: ShopChoice, worded: Map<Option.Id, String>): List<ChoiceGroup> {
        val buys = mutableListOf<ChoiceGroup.Choice>()
        val sells = mutableListOf<ChoiceGroup.Choice>()
        val leave = mutableListOf<Pair<Option.Id, String>>()
        for ((trade, option) in resume.offered) {
            val words = worded.getValue(option.id)
            when (trade) {
                ShopChoice.Trade.Leave -> leave += option.id to words
                is ShopChoice.Trade.Buy -> buys += ChoiceGroup.Choice(option.id, words, coins(trade.offer.price))
                is ShopChoice.Trade.Sell -> sells += ChoiceGroup.Choice(option.id, words, coins(trade.offer.price))
            }
        }
        return listOfNotNull(
            ChoiceGroup(BUY, buys).takeIf { buys.isNotEmpty() },
            ChoiceGroup(SELL, sells).takeIf { sells.isNotEmpty() },
        ) + plain(leave)
    }

    private fun plain(options: List<Pair<Option.Id, String>>): List<ChoiceGroup> =
        listOf(ChoiceGroup(null, options.map(::choice)))

    private fun choice(option: Pair<Option.Id, String>) = ChoiceGroup.Choice(option.first, option.second, null)

    private companion object {
        const val BUY = "Buy"
        const val SELL = "Sell"
    }
}

/** The odds as the player is told them. */
private val Odds.band: ChoiceGroup.Choice.Band
    get() = when (this) {
        Odds.Likely -> ChoiceGroup.Choice.Band.Likely
        Odds.EvenOdds -> ChoiceGroup.Choice.Band.EvenOdds
        Odds.LongShot -> ChoiceGroup.Choice.Band.LongShot
    }

/** What a level's pick says in small print: the ability a skill's checks use; none for any other pick. */
private val Pick.smallPrint: String?
    get() = when (this) {
        is Pick.Proficiency -> skill.ability.words
        is Pick.Expertise -> skill.ability.words
        is Pick.Subclass, is Pick.LearnedSpell, is Pick.Mastery, is Pick.FightingStyle, is Pick.Variant,
        is Pick.Invocation, is Pick.GeneralFeat, is Pick.Increase,
        -> null
    }
